package com.indieapps.boliviadolar.calculadora.data

/**
 * Configuración de un país/región soportado por la app (multi-moneda).
 *
 * Cada región define su moneda local (código ISO-4217 y símbolo) y la fuente
 * del dólar OFICIAL:
 *  - Bolivia: escaneo del BCB (bcb.gob.bo), que publica el tipo de cambio
 *    oficial con fecha de vigencia.
 *  - Demás países: tipo de cambio de referencia oficial vía open.er-api.com
 *    (gratis, sin API key).
 *
 * El dólar PARALELO siempre proviene del mercado P2P de Binance (USDT por la
 * moneda local), disponible para todas las fiats del catálogo.
 */
data class RegionConfig(
    /** Código corto del país (persistido en DataStore). */
    val code: String,
    /** Nombre del país para títulos y textos. */
    val countryName: String,
    /** Código ISO-4217 de la moneda local (también es la fiat de Binance P2P). */
    val currencyCode: String,
    /** Símbolo con el que se prefijan los montos en la UI. */
    val currencySymbol: String,
    /** Etiqueta de la fuente del dólar oficial ("BCB", "Oficial", …). */
    val officialSourceLabel: String,
    /** True cuando el oficial se escanea del BCB (solo Bolivia). */
    val usesBcbScrape: Boolean = false,
) {
    /** Título de la app dentro de la región seleccionada. */
    val appTitle: String get() = "Dólar Paralelo $countryName"

    companion object {
        val BOLIVIA = RegionConfig(
            code = "BO",
            countryName = "Bolivia",
            currencyCode = "BOB",
            currencySymbol = "Bs",
            officialSourceLabel = "BCB",
            usesBcbScrape = true,
        )
        val PERU = RegionConfig(
            code = "PE",
            countryName = "Perú",
            currencyCode = "PEN",
            currencySymbol = "S/",
            officialSourceLabel = "Oficial",
        )
        val ARGENTINA = RegionConfig(
            code = "AR",
            countryName = "Argentina",
            currencyCode = "ARS",
            currencySymbol = "$",
            officialSourceLabel = "Oficial",
        )
        val COLOMBIA = RegionConfig(
            code = "CO",
            countryName = "Colombia",
            currencyCode = "COP",
            currencySymbol = "$",
            officialSourceLabel = "Oficial",
        )
        val MEXICO = RegionConfig(
            code = "MX",
            countryName = "México",
            currencyCode = "MXN",
            currencySymbol = "$",
            officialSourceLabel = "Oficial",
        )
        val BRASIL = RegionConfig(
            code = "BR",
            countryName = "Brasil",
            currencyCode = "BRL",
            currencySymbol = "R$",
            officialSourceLabel = "Oficial",
        )

        /** Catálogo completo ordenado; Bolivia primero por ser el origen de la app. */
        val ALL: List<RegionConfig> = listOf(BOLIVIA, PERU, ARGENTINA, COLOMBIA, MEXICO, BRASIL)

        /** Región por defecto (primera ejecución o código desconocido). */
        val DEFAULT: RegionConfig = BOLIVIA

        fun fromCode(code: String?): RegionConfig =
            ALL.firstOrNull { it.code == code } ?: DEFAULT
    }
}
