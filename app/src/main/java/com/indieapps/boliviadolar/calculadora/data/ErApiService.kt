package com.indieapps.boliviadolar.calculadora.data

import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

/**
 * Tipo de cambio oficial de referencia para los países fuera de Bolivia,
 * vía open.er-api.com (gratuito, sin API key, actualización diaria).
 *
 *   GET https://open.er-api.com/v6/latest/USD → { "rates": { "PEN": 3.74, … } }
 *
 * Bolivia sigue leyendo su oficial directamente del BCB ([BcbApiService]);
 * este servicio cubre Perú, Argentina, Colombia, México y Brasil.
 */
class ErApiService(
    private val client: OkHttpClient = defaultClient(),
) {

    /** Oficial de referencia para la moneda local (unidades locales por 1 USD). */
    data class OfficialRate(
        val localPerUsd: Double,
        /** Fecha del dato (yyyy-MM-dd) según la API. */
        val date: String,
    )

    /** Descarga la lista de tasas y extrae la moneda pedida; null si falla. */
    suspend fun fetchOfficialRate(currencyCode: String): OfficialRate? = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("$BASE_URL?base=USD")
                .header("User-Agent", USER_AGENT)
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val body = response.body?.string() ?: return@runCatching null
                parseOfficialRate(body, currencyCode)
            }
        }.getOrNull()
    }

    companion object {
        const val BASE_URL = "https://open.er-api.com/v6/latest/USD"
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 DolarParalelo/1.0"

        /** Modelos mínimos de la respuesta JSON. */
        data class ErResponse(
            val result: String? = null,
            val time_last_update_unix: Long? = null,
            val rates: Map<String, Double>? = null,
        )

        /** Extrae la tasa de la moneda pedida (separado para testear sin red). */
        fun parseOfficialRate(json: String, currencyCode: String): OfficialRate? {
            val parsed = runCatching { Gson().fromJson(json, ErResponse::class.java) }
                .getOrNull() ?: return null
            if (parsed.result != "success") return null
            val rate = parsed.rates?.get(currencyCode) ?: return null
            if (rate <= 0.0) return null
            val date = parsed.time_last_update_unix?.let { unix ->
                Instant.ofEpochSecond(unix)
                    .atZone(ZoneId.of("UTC"))
                    .format(DateTimeFormatter.ISO_LOCAL_DATE)
            }.orEmpty()
            return OfficialRate(localPerUsd = rate, date = date)
        }

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }
}
