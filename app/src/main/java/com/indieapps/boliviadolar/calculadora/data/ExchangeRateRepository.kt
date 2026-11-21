package com.indieapps.boliviadolar.calculadora.data

import android.content.Context
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/**
 * Repositorio único de tasas de cambio (Single Source of Truth) con fuentes REALES,
 * parametrizado por la región (país/moneda) seleccionada:
 *
 *  1) **Dólar oficial**: en Bolivia, escaneo de la portada de bcb.gob.bo (el BCB
 *     lo publica con fecha de vigencia); en los demás países, tipo de cambio de
 *     referencia vía open.er-api.com.
 *  2) **Dólar paralelo/P2P (Binance)**: promedio de las mejores ofertas del
 *     mercado USDT/{moneda local} (compra y venta).
 *
 * Degradación en cascada por fuente: si una falla se conserva el último valor
 * conocido de la MISMA moneda (caché DataStore) o el respaldo de referencia.
 * Nunca lanza excepciones.
 */
class ExchangeRateRepository(
    private val bcbApi: BcbApiService,
    private val p2pApi: BinanceP2pApiService,
    private val preferences: ExchangeRatePreferences,
    private val erApi: ErApiService = ErApiService(),
) {

    val cachedRates: Flow<RateModel?> = preferences.cachedRates
    val history: Flow<List<ExchangeHistoryEntity>> = preferences.history
    val defaultFeePercent: Flow<Double> = preferences.defaultFeePercent
    val defaultMarginPercent: Flow<Double> = preferences.defaultMarginPercent

    /** Región (país/moneda) vigente, persistida entre sesiones. */
    val selectedRegion: Flow<RegionConfig> = preferences.selectedRegion

    /** Cambia la región seleccionada y la persiste. */
    suspend fun selectRegion(region: RegionConfig) = preferences.saveSelectedRegion(region)

    /**
     * Refresca TODAS las fuentes de la región en paralelo (oficial + paralelo
     * Binance) y devuelve el modelo vigente. Cada fuente degrada de forma
     * independiente: red → caché de la misma moneda → valor de referencia.
     */
    suspend fun refreshRates(region: RegionConfig): RateModel = coroutineScope {
        val previous = previousModelFor(region)

        // Consulta concurrente de ambas fuentes reales.
        val officialDeferred = async { fetchOfficial(region) }
        val parallelDeferred = async { p2pApi.fetchParallelRates(region.currencyCode) }
        val official = officialDeferred.await()
        val parallel = parallelDeferred.await()

        val model = previous.copy(
            officialBuy = official?.rate ?: previous.officialBuy,
            officialSell = official?.rate ?: previous.officialSell,
            officialDate = official?.date ?: previous.officialDate,
            parallelBuy = parallel?.parallelBuy ?: previous.parallelBuy,
            parallelSell = parallel?.parallelSell ?: previous.parallelSell,
            usdtP2p = parallel?.usdtP2p ?: previous.usdtP2p,
            lastUpdated = RateModel.nowTimestamp(),
            currencyCode = region.currencyCode,
        )
        persist(model)
        model
    }

    /**
     * Refresca ÚNICAMENTE el dólar oficial de la región (botón dedicado).
     * Conserva la tasa paralela vigente. Devuelve el modelo actualizado.
     */
    suspend fun refreshOfficialRate(region: RegionConfig): RateModel {
        val previous = previousModelFor(region)
        val official = fetchOfficial(region)
        val model = previous.copy(
            officialBuy = official?.rate ?: previous.officialBuy,
            officialSell = official?.rate ?: previous.officialSell,
            officialDate = official?.date ?: previous.officialDate,
            lastUpdated = RateModel.nowTimestamp(),
            currencyCode = region.currencyCode,
        )
        persist(model)
        return model
    }

    /** Dólar oficial según la región: escaneo BCB (Bolivia) o er-api (resto). */
    private suspend fun fetchOfficial(region: RegionConfig): OfficialRate? =
        if (region.usesBcbScrape) {
            bcbApi.fetchOfficialRate()?.let { OfficialRate(it.bolivianosPerUsd, it.date) }
        } else {
            erApi.fetchOfficialRate(region.currencyCode)?.let { OfficialRate(it.localPerUsd, it.date) }
        }

    /** Último valor válido para la región: caché de la misma moneda o respaldo. */
    private suspend fun previousModelFor(region: RegionConfig): RateModel {
        val cached = cachedRates.first()
        return cached?.takeIf { it.currencyCode == region.currencyCode }
            ?: RateModel.fallbackFor(region)
    }

    private data class OfficialRate(val rate: Double, val date: String)

    private suspend fun persist(model: RateModel) {
        if (!model.hasData) return
        preferences.saveCachedRates(model)
        preferences.appendHistory(ExchangeHistoryEntity.from(model))
    }

    /** Guarda los valores por defecto de comisión y margen elegidos por el usuario. */
    suspend fun saveCustomDefaults(feePercent: Double, marginPercent: Double) =
        preferences.saveCustomDefaults(feePercent, marginPercent)
}

/**
 * Contenedor manual de dependencias (la especificación no incluye Hilt/Koin):
 * se inicializa una sola vez desde la clase Application con el ApplicationContext.
 */
object Graph {

    @Volatile
    lateinit var repository: ExchangeRateRepository
        private set

    /** True una vez inicializado (lo usa el Worker para reintentar si llega antes). */
    val isReady: Boolean
        get() = this::repository.isInitialized

    fun initialize(context: Context) {
        if (this::repository.isInitialized) return
        synchronized(this) {
            if (this::repository.isInitialized) return
            repository = ExchangeRateRepository(
                bcbApi = BcbApiService(),
                p2pApi = BinanceP2pApiService(),
                preferences = ExchangeRatePreferences(context.applicationContext),
                erApi = ErApiService(),
            )
        }
    }
}
