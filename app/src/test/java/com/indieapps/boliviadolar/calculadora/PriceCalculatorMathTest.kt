package com.indieapps.boliviadolar.calculadora

import com.indieapps.boliviadolar.calculadora.viewmodel.calculateSuggestedPrice
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * Tests de la fórmula de la Calculadora de Reposición:
 * Precio = ((Costo × Tasa) × (1 + Comisión%)) ÷ (1 − Margen%)
 */
class PriceCalculatorMathTest {

    private fun assertEqualsDelta(expected: Double, actual: Double) {
        assertTrue(
            "esperaba $expected pero fue $actual",
            abs(expected - actual) < 1e-9,
        )
    }

    @Test
    fun `caso base sin comision ni margen devuelve el costo convertido`() {
        val price = calculateSuggestedPrice(costUsd = 100.0, rate = 11.94, feePercent = 0.0, marginPercent = 0.0)
        assertEqualsDelta(1194.0, price!!)
    }

    @Test
    fun `con comision y margen aplica la formula completa`() {
        // ((100 × 11.94) × 1.015) / 0.75 = 1615.88
        val price = calculateSuggestedPrice(costUsd = 100.0, rate = 11.94, feePercent = 1.5, marginPercent = 25.0)
        assertEqualsDelta(1615.88, price!!)
    }

    @Test
    fun `costo cero es valido y da precio cero`() {
        val price = calculateSuggestedPrice(costUsd = 0.0, rate = 3.75, feePercent = 1.0, marginPercent = 10.0)
        assertEqualsDelta(0.0, price!!)
    }

    @Test
    fun `margen de 100 o mas es invalido`() {
        assertNull(calculateSuggestedPrice(100.0, 11.94, 1.5, 100.0))
        assertNull(calculateSuggestedPrice(100.0, 11.94, 1.5, 150.0))
    }

    @Test
    fun `margen negativo es invalido`() {
        assertNull(calculateSuggestedPrice(100.0, 11.94, 1.5, -5.0))
    }

    @Test
    fun `tasa cero o negativa es invalida`() {
        assertNull(calculateSuggestedPrice(100.0, 0.0, 1.5, 25.0))
        assertNull(calculateSuggestedPrice(100.0, -11.94, 1.5, 25.0))
    }

    @Test
    fun `comision negativa es invalida`() {
        assertNull(calculateSuggestedPrice(100.0, 11.94, -1.0, 25.0))
    }

    @Test
    fun `la utilidad neta respeta el margen sobre el precio`() {
        val cost = 50.0
        val rate = 3.75
        val margin = 20.0
        val price = calculateSuggestedPrice(cost, rate, 0.0, margin)!!
        assertEqualsDelta(price * margin / 100.0, price - cost * rate)
    }
}
