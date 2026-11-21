package com.indieapps.boliviadolar.calculadora

import com.indieapps.boliviadolar.calculadora.data.BcbApiService
import com.indieapps.boliviadolar.calculadora.data.BinanceP2pApiService
import com.indieapps.boliviadolar.calculadora.data.ErApiService
import com.indieapps.boliviadolar.calculadora.data.RateModel
import com.indieapps.boliviadolar.calculadora.data.RegionConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests sin red de los parsers de las fuentes y del catálogo de regiones. */
class ApiParsersAndRegionsTest {

    // ===== BCB (dólar oficial Bolivia) =====

    @Test
    fun `parser BCB extrae tasa y fecha de vigencia`() {
        val html = """
            <span class="bcb-tco-num">11,75</span>
            <time datetime="2026-11-20">VIERNES 20 DE NOVIEMBRE, 2026</time>
        """.trimIndent()
        val rate = BcbApiService.parseOfficialRate(html)
        assertNotNull(rate)
        assertEquals(11.75, rate!!.bolivianosPerUsd, 1e-9)
        assertEquals("2026-11-20", rate.date)
    }

    @Test
    fun `parser BCB devuelve null si el HTML no contiene la tasa`() {
        assertNull(BcbApiService.parseOfficialRate("<html><body>mantenimiento</body></html>"))
    }

    // ===== Binance P2P (paralelo por moneda) =====

    @Test
    fun `parser Binance extrae los precios de los anuncios`() {
        val json = """
            {"success":true,"data":[
              {"adv":{"price":"3.490"}},
              {"adv":{"price":"3.500"}},
              {"adv":{"price":"3,480"}}
            ]}
        """.trimIndent()
        val prices = BinanceP2pApiService.parseAdPrices(json)
        assertEquals(listOf(3.49, 3.5, 3.48), prices)
    }

    @Test
    fun `parser Binance devuelve null cuando la respuesta indica error`() {
        assertNull(BinanceP2pApiService.parseAdPrices("""{"success":false,"data":[]}"""))
    }

    // ===== er-api (oficial de referencia, países fuera de Bolivia) =====

    @Test
    fun `parser er-api extrae la tasa de la moneda pedida`() {
        val json = """
            {"result":"success","time_last_update_unix":1795132952,
             "rates":{"USD":1,"PEN":3.742,"ARS":1562.99}}
        """.trimIndent()
        val rate = ErApiService.parseOfficialRate(json, "PEN")
        assertNotNull(rate)
        assertEquals(3.742, rate!!.localPerUsd, 1e-9)
        assertEquals("2026-11-20", rate.date) // 1795132952 → 20-nov-2026 UTC
    }

    @Test
    fun `parser er-api devuelve null si la moneda no viene en la respuesta`() {
        val json = """{"result":"success","rates":{"USD":1,"PEN":3.742}}"""
        assertNull(ErApiService.parseOfficialRate(json, "BOB"))
    }

    // ===== Catálogo de regiones (multi-moneda) =====

    @Test
    fun `el catalogo tiene codigos unicos y monedas ISO distintas`() {
        val codes = RegionConfig.ALL.map { it.code }
        assertEquals(codes.size, codes.distinct().size)
        val currencies = RegionConfig.ALL.map { it.currencyCode }
        assertEquals(currencies.size, currencies.distinct().size)
    }

    @Test
    fun `bolivia es la region por defecto y usa el escaneo del BCB`() {
        assertEquals("BO", RegionConfig.DEFAULT.code)
        assertTrue(RegionConfig.BOLIVIA.usesBcbScrape)
        assertFalse(RegionConfig.PERU.usesBcbScrape)
    }

    @Test
    fun `fromCode resuelve regiones conocidas y cae en Bolivia ante codigos rarios`() {
        assertEquals("PE", RegionConfig.fromCode("PE").code)
        assertEquals("AR", RegionConfig.fromCode("AR").code)
        assertEquals("BO", RegionConfig.fromCode(null).code)
        assertEquals("BO", RegionConfig.fromCode("ZZ").code)
    }

    // ===== RateModel multi-moneda =====

    @Test
    fun `el respaldo de Bolivia conserva la ultima referencia conocida`() {
        val fallback = RateModel.fallbackFor(RegionConfig.BOLIVIA)
        assertTrue(fallback.hasData)
        assertEquals("BOB", fallback.currencyCode)
    }

    @Test
    fun `el respaldo de otras regiones arranca vacio hasta el primer refresco`() {
        val fallback = RateModel.fallbackFor(RegionConfig.PERU)
        assertFalse(fallback.hasData)
        assertEquals("PEN", fallback.currencyCode)
    }
}
