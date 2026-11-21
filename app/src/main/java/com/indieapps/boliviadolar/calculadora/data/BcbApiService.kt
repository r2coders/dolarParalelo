package com.indieapps.boliviadolar.calculadora.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Escáner del sitio del Banco Central de Bolivia (bcb.gob.bo).
 *
 * El BCB publica el tipo de cambio oficial vigente directamente en su portada
 * (sección "Tipo de cambio oficial"), renderizado en el HTML:
 *
 *   <span class="bcb-tco-num">11,75</span>
 *   <time datetime="2026-11-20">VIERNES 20 DE NOVIEMBRE, 2026</time>
 *
 * Como el dólar oficial ya no es un valor fijo sino dinámico (el BCB lo ajusta
 * periódicamente), este servicio se consulta en cada apertura, al hacer
 * pull-to-refresh y al pulsar el botón "Actualizar dólar oficial (BCB)".
 */
class BcbApiService(
    private val client: OkHttpClient = defaultClient(),
) {

    /** Tipo de cambio oficial publicado por el BCB. */
    data class OfficialRate(
        /** Bolivianos por 1 USD (uso indistinto para compra/venta oficial). */
        val bolivianosPerUsd: Double,
        /** Fecha de vigencia publicada por el BCB (yyyy-MM-dd). */
        val date: String,
    )

    /** Descarga y escanea la portada del BCB; null si la red o el parsing fallan. */
    suspend fun fetchOfficialRate(): OfficialRate? = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(BASE_URL)
                .header("User-Agent", USER_AGENT)
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@runCatching null
                val html = response.body?.string() ?: return@runCatching null
                parseOfficialRate(html)
            }
        }.getOrNull()
    }

    companion object {
        const val BASE_URL = "https://www.bcb.gob.bo/"
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 DolarParaleloBolivia/1.0"

        /** Cifra del KPI "Tipo de cambio oficial" de la portada. */
        private val RATE_PATTERN = Regex("""class="bcb-tco-num">\s*([0-9]+[.,]\d{1,4})\s*<""")

        /** Fecha de vigencia que acompaña al KPI. */
        private val DATE_PATTERN = Regex("""<time[^>]*datetime="(\d{4}-\d{2}-\d{2})"""")

        /** Parsea el HTML del BCB (separado para testear sin red). */
        fun parseOfficialRate(html: String): OfficialRate? {
            val value = RATE_PATTERN.find(html)?.groupValues?.get(1)
                ?.replace(',', '.')
                ?.toDoubleOrNull()
                ?: return null
            val date = DATE_PATTERN.find(html)?.groupValues?.get(1).orEmpty()
            return OfficialRate(bolivianosPerUsd = value, date = date)
        }

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }
}
