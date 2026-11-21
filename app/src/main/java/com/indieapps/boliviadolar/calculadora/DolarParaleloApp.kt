package com.indieapps.boliviadolar.calculadora

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.indieapps.boliviadolar.calculadora.data.Graph
import com.indieapps.boliviadolar.calculadora.data.RefreshRatesWorker
import java.util.concurrent.TimeUnit

/**
 * Punto de entrada de la aplicación:
 *  1. Inicializa el grafo de dependencias (fuentes por región + DataStore).
 *  2. Programa la revisión periódica (cada 12 h) de las cotizaciones reales
 *     de la región seleccionada, porque el dólar oficial ya no es estacionario
 *     sino dinámico.
 */
class DolarParaleloApp : Application() {

    override fun onCreate() {
        super.onCreate()
        Graph.initialize(this)
        schedulePeriodicRefresh()
    }

    private fun schedulePeriodicRefresh() {
        val request = PeriodicWorkRequestBuilder<RefreshRatesWorker>(12, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "refresh_exchange_rates"
    }
}
