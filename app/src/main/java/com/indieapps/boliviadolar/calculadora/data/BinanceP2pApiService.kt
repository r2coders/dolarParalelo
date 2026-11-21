package com.indieapps.boliviadolar.calculadora.data

import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * Cliente del mercado P2P de Binance (USDT por la moneda local de cada región).
 *
 * Usa el endpoint público del buscador de anuncios (sin autenticación):
 *   POST https://p2p.binance.com/bapi/c2c/v2/friendly/c2c/adv/search
 *
 * - tradeType=SELL → anunciantes que VENDEN USDT por la fiat local (lo que cuesta comprar dólares).
 * - tradeType=BUY  → anunciantes que COMPRAN USDT con la fiat local (lo que recibes al vender dólares).
 *
 * El promedio de las mejores ofertas alimenta la tasa paralela real de la app.
 * La fiat (BOB, PEN, ARS, COP, MXN, BRL…) se define en el catálogo de regiones.
 */
class BinanceP2pApiService(
    private val client: OkHttpClient = defaultClient(),
    private val gson: Gson = Gson(),
) {

    /** Tasas paralelas reales derivadas del libro P2P. */
    data class ParallelRates(
        /** Compra callejera: lo que paga el mercado por tus dólares. */
        val parallelBuy: Double,
        /** Venta callejera: lo que cuesta comprar dólares. */
        val parallelSell: Double,
        /** Tasa USDT P2P representativa (punto medio). */
        val usdtP2p: Double,
        /** Cantidad de anuncios considerados. */
        val sampleSize: Int,
    )

    /** Consulta ambos lados del mercado y promedia las mejores ofertas. */
    suspend fun fetchParallelRates(
        fiat: String,
        rows: Int = 10,
        topN: Int = 5,
    ): ParallelRates? = withContext(Dispatchers.IO) {
        runCatching {
            val buyers = fetchAdPrices(fiat, "BUY", rows) ?: return@runCatching null
            val sellers = fetchAdPrices(fiat, "SELL", rows) ?: return@runCatching null
            val buy = buyers.sorted().take(topN).average()
            val sell = sellers.sorted().take(topN).average()
            ParallelRates(
                parallelBuy = buy,
                parallelSell = sell,
                usdtP2p = (buy + sell) / 2.0,
                sampleSize = buyers.size + sellers.size,
            )
        }.getOrNull()
    }

    private fun fetchAdPrices(fiat: String, tradeType: String, rows: Int): List<Double>? {
        val payload = """
            {"page":1,"rows":$rows,"asset":"USDT","fiat":"$fiat","tradeType":"$tradeType","payTypes":[]}
        """.trimIndent()
        val request = Request.Builder()
            .url(ENDPOINT)
            .header("User-Agent", USER_AGENT)
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body?.string() ?: return null
            return parseAdPrices(body)
        }
    }

    companion object {
        const val ENDPOINT = "https://p2p.binance.com/bapi/c2c/v2/friendly/c2c/adv/search"
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 DolarParaleloBolivia/1.0"

        /** Modelos mínimos de la respuesta JSON (precios vienen como String). */
        data class AdvBody(val price: String? = null)

        data class AdvItem(val adv: AdvBody? = null)

        data class SearchResponse(val success: Boolean? = null, val data: List<AdvItem>? = null)

        /** Extrae los precios de una respuesta del buscador (separado para testear sin red). */
        fun parseAdPrices(json: String): List<Double>? {
            val parsed = runCatching { Gson().fromJson(json, SearchResponse::class.java) }
                .getOrNull() ?: return null
            if (parsed.success != true) return null
            return parsed.data.orEmpty()
                .mapNotNull { it.adv?.price?.replace(',', '.')?.toDoubleOrNull() }
                .ifEmpty { null }
        }

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }
}
