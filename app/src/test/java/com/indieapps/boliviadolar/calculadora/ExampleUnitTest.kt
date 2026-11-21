package com.indieapps.boliviadolar.calculadora

import com.indieapps.boliviadolar.calculadora.data.BcbApiService
import com.indieapps.boliviadolar.calculadora.data.BinanceP2pApiService
import com.indieapps.boliviadolar.calculadora.data.RateModel
import com.indieapps.boliviadolar.calculadora.viewmodel.calculateSuggestedPrice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pruebas unitarias de la lógica de negocio (brecha, fórmula de reposición)
 * y de los parsers de las fuentes reales (BCB y Binance P2P) sin red.
 */
class ExampleUnitTest {

    @Test
    fun addition_isCorrect() {
        assertEquals(4L, (2 + 2).toLong())
    }

    /** Brecha = ((paralela - oficial) / oficial) * 100 con valores reales nov-2026. */
    @Test
    fun gapPercent_matchesSpecificationFormula() {
        val rates = RateModel.DEFAULT // oficial 11.75, paralelo prom. ~11.944
        assertEquals(1.65, rates.gapPercent, 0.05)
    }

    /** Promedio ponderado: 60% USDT P2P + 40% calle. */
    @Test
    fun parallelAverage_isWeightedCorrectly() {
        // usdtP2p 11.94·0.6 + calle (11.95+11.94)/2=11.945·0.4 = 11.942
        val rates = RateModel.DEFAULT
        assertEquals(11.942, rates.parallelAverage, 0.001)
    }

    /** Precio_Final = ((Costo * Tasa) * (1 + Comisión/100)) / (1 - Margen/100). */
    @Test
    fun suggestedPrice_followsRepositionFormula() {
        // 100 * 11.94 * 1.015 = 1211.91 ; / (1 - 0.25) = 1615.88
        val price = calculateSuggestedPrice(
            costUsd = 100.0,
            rate = 11.94,
            feePercent = 1.5,
            marginPercent = 25.0,
        )
        assertEquals(1615.88, price!!, 0.02)
    }

    @Test
    fun suggestedPrice_rejectsInvalidInputs() {
        assertNull(calculateSuggestedPrice(100.0, 0.0, 1.5, 25.0))
        assertNull(calculateSuggestedPrice(100.0, 11.94, 1.5, 100.0))
        assertNull(calculateSuggestedPrice(100.0, 11.94, 1.5, -1.0))
        assertNull(calculateSuggestedPrice(-1.0, 11.94, 1.5, 25.0))
    }

    /** Escaneo del HTML real de la portada del BCB (capturado 20-nov-2026). */
    @Test
    fun bcbParser_extractsOfficialRateFromRealHtml() {
        val html = javaClass.getResource("/bcb_home_sample.html")?.readText()
            ?: BCB_SAMPLE_HTML
        val rate = BcbApiService.parseOfficialRate(html)
        assertNotNull("El parser debe encontrar el KPI del tipo de cambio", rate)
        assertEquals(11.75, rate!!.bolivianosPerUsd, 0.001)
        assertEquals("2026-11-20", rate.date)
    }

    @Test
    fun bcbParser_returnsNullOnUnrelatedHtml() {
        assertNull(BcbApiService.parseOfficialRate("<html><body>Hola</body></html>"))
    }

    /** Parseo de la respuesta real del buscador P2P de Binance (USDT/BOB). */
    @Test
    fun binanceParser_extractsPricesFromRealResponse() {
        val prices = BinanceP2pApiService.parseAdPrices(BINANCE_SAMPLE_JSON)
        assertNotNull(prices)
        assertEquals(3, prices!!.size)
        assertEquals(11.94, prices.sorted()[0], 0.001)
    }

    @Test
    fun binanceParser_returnsNullOnErrorPayload() {
        assertNull(BinanceP2pApiService.parseAdPrices("""{"success":false,"data":[]}"""))
    }

    private companion object {
        /** Fragmento mínimo del HTML de bcb.gob.bo con el KPI oficial. */
        private val BCB_SAMPLE_HTML = """
            <article class="bcb-kpi2-card is-tc-oficial">
              <p class="bcb-kpi2-name">Tipo de cambio oficial</p>
              <div class="bcb-kpi2-asof">
                <time datetime="2026-11-20">VIERNES 20 DE NOVIEMBRE, 2026</time>
              </div>
              <span class="bcb-tco-num">11,75</span>
            </article>
        """.trimIndent()

        /** Respuesta recortada del endpoint real (precios reales 20-nov-2026). */
        private val BINANCE_SAMPLE_JSON = """
            {"code":"000000","success":true,"data":[
              {"adv":{"price":"11.94"}},{"adv":{"price":"11.94"}},{"adv":{"price":"11.96"}}
            ]}
        """.trimIndent()
    }
}

