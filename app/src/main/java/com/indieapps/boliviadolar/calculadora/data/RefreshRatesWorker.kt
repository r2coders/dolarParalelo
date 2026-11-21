package com.indieapps.boliviadolar.calculadora.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.flow.first

/**
 * Tarea periódica que mantiene las cotizaciones frescas aunque el usuario
 * no abra la app: refresca las fuentes de la REGIÓN seleccionada cada 12
 * horas y persiste el resultado en DataStore (Single Source of Truth).
 *
 * Así, al abrir la app siempre hay datos reales recientes (o los trae al vuelo).
 */
class RefreshRatesWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        if (!Graph.isReady) return Result.retry()
        return runCatching {
            val region = Graph.repository.selectedRegion.first()
            Graph.repository.refreshRates(region)
        }.fold(
            onSuccess = { Result.success() },
            onFailure = { Result.retry() },
        )
    }
}
