package com.indieapps.boliviadolar.calculadora.data

import java.time.Instant

/**
 * Valores por defecto personalizables por el usuario
 * (comisión P2P y margen de ganancia sugerido).
 */
data class CustomRateDefaults(
    val defaultP2pFeePercentage: Double = DEFAULT_P2P_FEE,
    val defaultMarginPercentage: Double = DEFAULT_MARGIN,
) {
    companion object {
        const val DEFAULT_P2P_FEE = 1.5
        const val DEFAULT_MARGIN = 25.0
    }
}

/**
 * Modelo de dominio con las tasas de cambio y los cálculos derivados:
 * tasa paralela promedio ponderada y brecha cambiaria porcentual.
 *
 * Las tasas se expresan en unidades de la moneda local por 1 USD;
 * [currencyCode] identifica a qué región pertenecen (multi-moneda) para
 * no mezclar cachés de países distintos.
 *
 * El dólar oficial es DINÁMICO: en Bolivia viene del escaneo de bcb.gob.bo
 * ([officialDate] es la vigencia publicada por el BCB) y en los demás países
 * de la API de referencia oficial.
 */
data class RateModel(
    val officialBuy: Double,
    val officialSell: Double,
    val parallelBuy: Double,
    val parallelSell: Double,
    val usdtP2p: Double,
    val lastUpdated: String = "",
    /** Fecha de vigencia del tipo de cambio oficial (yyyy-MM-dd). */
    val officialDate: String? = null,
    /** Moneda local de estas tasas (ej. BOB, PEN, ARS). */
    val currencyCode: String = "BOB",
) {
    /** Promedio simple de la cotización informal callejera (compra/venta). */
    val streetMid: Double
        get() = (parallelBuy + parallelSell) / 2.0

    /**
     * Tasa paralela promedio ponderada: 60% USDT P2P + 40% calle.
     * Con datos reales de Binance P2P el peso P2P domina por volumen.
     */
    val parallelAverage: Double
        get() = usdtP2p * USDT_P2P_WEIGHT + streetMid * STREET_WEIGHT

    /** Brecha cambiaria porcentual: ((Tasa_Paralela - Tasa_Oficial) / Tasa_Oficial) * 100. */
    val gapPercent: Double
        get() = if (officialSell == 0.0) 0.0 else (parallelAverage - officialSell) / officialSell * 100.0

    /** True si el modelo contiene al menos una tasa utilizable. */
    val hasData: Boolean
        get() = officialSell > 0.0 || parallelAverage > 0.0

    companion object {
        const val USDT_P2P_WEIGHT = 0.60
        const val STREET_WEIGHT = 0.40

        /**
         * Última referencia conocida de Bolivia (nov-2026) usada SOLO si nunca
         * hay red: oficial 11,75 (BCB 20-nov-2026) y paralelo ~11,95 (Binance P2P).
         */
        val DEFAULT = RateModel(
            officialBuy = 11.75,
            officialSell = 11.75,
            parallelBuy = 11.95,
            parallelSell = 11.94,
            usdtP2p = 11.94,
            lastUpdated = "",
            officialDate = "2026-11-20",
            currencyCode = "BOB",
        )

        /**
         * Respaldo de una región sin caché ni red: Bolivia conserva su última
         * referencia conocida; el resto arranca vacío (la UI muestra "sin datos"
         * hasta que llegue la primera actualización).
         */
        fun fallbackFor(region: RegionConfig): RateModel =
            if (region.currencyCode == DEFAULT.currencyCode) {
                DEFAULT
            } else {
                RateModel(
                    officialBuy = 0.0,
                    officialSell = 0.0,
                    parallelBuy = 0.0,
                    parallelSell = 0.0,
                    usdtP2p = 0.0,
                    lastUpdated = "",
                    currencyCode = region.currencyCode,
                )
            }

        /** Marca de tiempo ISO-8601 del momento actual. */
        fun nowTimestamp(): String = Instant.now().toString()
    }
}
