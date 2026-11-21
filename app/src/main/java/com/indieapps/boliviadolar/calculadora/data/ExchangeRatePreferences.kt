package com.indieapps.boliviadolar.calculadora.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.exchangeDataStore: DataStore<Preferences> by preferencesDataStore(name = "exchange_rates")

/**
 * Fuente local de datos (DataStore Preferences): caché de la última cotización
 * vigente, histórico de brechas, valores por defecto de comisión/margen y la
 * región (país/moneda) seleccionada por el usuario.
 */
class ExchangeRatePreferences(private val context: Context) {

    private val gson = Gson()

    private object Keys {
        val CACHED_RATES = stringPreferencesKey("cached_rates_json")
        val HISTORY = stringPreferencesKey("history_json")
        val DEFAULT_P2P_FEE = doublePreferencesKey("default_p2p_fee_percentage")
        val DEFAULT_MARGIN = doublePreferencesKey("default_margin_percentage")
        val SELECTED_REGION = stringPreferencesKey("selected_region_code")
    }

    private val historyType = object : TypeToken<List<ExchangeHistoryEntity>>() {}.type

    /** Última cotización persistida, si existe. */
    val cachedRates: Flow<RateModel?> = context.exchangeDataStore.data.map { prefs ->
        prefs[Keys.CACHED_RATES]?.let { json ->
            runCatching { gson.fromJson(json, RateModel::class.java) }.getOrNull()
        }
    }

    /** Histórico de snapshots (más recientes primero, acotado a MAX_ENTRIES). */
    val history: Flow<List<ExchangeHistoryEntity>> = context.exchangeDataStore.data.map { prefs ->
        prefs[Keys.HISTORY]?.let { json ->
            runCatching { gson.fromJson<List<ExchangeHistoryEntity>>(json, historyType) }
                .getOrNull()
                .orEmpty()
        }.orEmpty()
    }

    /** Comisión P2P por defecto del usuario (en %). */
    val defaultFeePercent: Flow<Double> = context.exchangeDataStore.data.map { prefs ->
        prefs[Keys.DEFAULT_P2P_FEE] ?: CustomRateDefaults.DEFAULT_P2P_FEE
    }

    /** Margen de ganancia por defecto del usuario (en %). */
    val defaultMarginPercent: Flow<Double> = context.exchangeDataStore.data.map { prefs ->
        prefs[Keys.DEFAULT_MARGIN] ?: CustomRateDefaults.DEFAULT_MARGIN
    }

    /** Persiste la cotización más reciente como caché local. */
    suspend fun saveCachedRates(rate: RateModel) {
        context.exchangeDataStore.edit { prefs ->
            prefs[Keys.CACHED_RATES] = gson.toJson(rate)
        }
    }

    /** Agrega un snapshot al inicio del histórico y descarta los más antiguos. */
    suspend fun appendHistory(entry: ExchangeHistoryEntity) {
        context.exchangeDataStore.edit { prefs ->
            val current = prefs[Keys.HISTORY]?.let { json ->
                runCatching { gson.fromJson<List<ExchangeHistoryEntity>>(json, historyType) }
                    .getOrNull()
                    .orEmpty()
            }.orEmpty()
            prefs[Keys.HISTORY] = gson.toJson((listOf(entry) + current).take(ExchangeHistoryEntity.MAX_ENTRIES))
        }
    }

    /** Guarda las preferencias personalizadas de comisión y margen. */
    suspend fun saveCustomDefaults(feePercent: Double, marginPercent: Double) {
        context.exchangeDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_P2P_FEE] = feePercent
            prefs[Keys.DEFAULT_MARGIN] = marginPercent
        }
    }

    /** Región (país/moneda) seleccionada por el usuario. */
    val selectedRegion: Flow<RegionConfig> = context.exchangeDataStore.data.map { prefs ->
        RegionConfig.fromCode(prefs[Keys.SELECTED_REGION])
    }

    /** Persiste la región seleccionada (multi-moneda). */
    suspend fun saveSelectedRegion(region: RegionConfig) {
        context.exchangeDataStore.edit { prefs ->
            prefs[Keys.SELECTED_REGION] = region.code
        }
    }
}
