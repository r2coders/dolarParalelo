package com.indieapps.boliviadolar.calculadora.data

/**
 * Snapshot histórico de una cotización refrescada. Se persiste como lista JSON
 * dentro de DataStore para consultar la evolución de la brecha cambiaria
 * sin necesidad de una base de datos (Room no forma parte de las dependencias
 * especificadas).
 */
data class ExchangeHistoryEntity(
    val id: Long,
    val timestamp: Long,
    val officialSell: Double,
    val parallelAverage: Double,
    val usdtP2p: Double,
    val gapPercent: Double,
) {
    companion object {
        /** Máximo de snapshots conservados en el histórico local. */
        const val MAX_ENTRIES = 30

        fun from(rate: RateModel): ExchangeHistoryEntity {
            val now = System.currentTimeMillis()
            return ExchangeHistoryEntity(
                id = now,
                timestamp = now,
                officialSell = rate.officialSell,
                parallelAverage = rate.parallelAverage,
                usdtP2p = rate.usdtP2p,
                gapPercent = rate.gapPercent,
            )
        }
    }
}
