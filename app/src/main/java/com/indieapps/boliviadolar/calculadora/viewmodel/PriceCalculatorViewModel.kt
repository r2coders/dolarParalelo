package com.indieapps.boliviadolar.calculadora.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.indieapps.boliviadolar.calculadora.data.ExchangeRateRepository
import com.indieapps.boliviadolar.calculadora.data.Graph
import com.indieapps.boliviadolar.calculadora.data.RateModel
import com.indieapps.boliviadolar.calculadora.data.RegionConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

/** Formatea un número con 2 decimales y separador de miles. */
private fun Double.f2(): String = String.format(Locale.US, "%,.2f", this)

/**
 * Fórmula principal de la Calculadora de Reposición (especificación):
 * Precio_Final = ((Costo_USD * Tasa) * (1 + Comisión/100)) / (1 - Margen/100)
 *
 * @return el precio sugerido en la moneda local, o null si los parámetros son
 *         inválidos (tasa <= 0 o margen >= 100%).
 */
fun calculateSuggestedPrice(
    costUsd: Double,
    rate: Double,
    feePercent: Double,
    marginPercent: Double,
): Double? {
    if (costUsd < 0.0 || rate <= 0.0) return null
    if (feePercent < 0.0) return null
    if (marginPercent < 0.0 || marginPercent >= 100.0) return null
    val totalCost = costUsd * rate * (1.0 + feePercent / 100.0)
    return totalCost / (1.0 - marginPercent / 100.0)
}

/** Desglose del cálculo de la calculadora de precios (moneda de la región). */
data class PriceResult(
    val exchangeRate: Double,
    val feePercent: Double,
    val marginPercent: Double,
    /** Costo total en moneda local incluida la comisión: punto de equilibrio. */
    val breakEven: Double,
    /** Precio de venta sugerido en moneda local. */
    val suggestedPrice: Double,
    /** Utilidad neta en moneda local. */
    val netProfit: Double,
)

/** Estado inmutable de la pantalla de la calculadora. */
data class CalculatorUiState(
    val region: RegionConfig = RegionConfig.DEFAULT,
    val rates: RateModel = RateModel.DEFAULT,
    val costInput: String = "",
    val rateInput: String = "",
    val feeInput: String = "",
    val marginInput: String = "",
    /** Desglose recalculado en cada cambio de campo; null si falta algún dato. */
    val result: PriceResult? = null,
)

/**
 * ViewModel de la Calculadora de Precios de Reposición (PriceCalculatorScreen).
 * Cada cambio de campo recalcula reactivamente el precio final sugerido.
 *
 * El campo de tasa se auto-rellena con la tasa paralela vigente de la región
 * en cuanto llega (y siempre que el usuario no haya escrito un valor propio),
 * de modo que la calculadora muestre un resultado desde el primer costo
 * ingresado.
 */
class PriceCalculatorViewModel(
    private val repository: ExchangeRateRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    init {
        // Arranque inmediato: si el respaldo local ya trae tasa (Bolivia),
        // la calculadora muestra resultados aunque aún no haya red.
        _uiState.update { state ->
            if (state.rateInput.isBlank() && state.rates.parallelAverage > 0.0) {
                recalculate(state.copy(rateInput = formatNumber(state.rates.parallelAverage)))
            } else {
                state
            }
        }

        // Región vigente + tasa paralela de su moneda para el auto-relleno.
        viewModelScope.launch {
            repository.selectedRegion.collect { region ->
                val currencyChanged = _uiState.value.region.currencyCode != region.currencyCode
                _uiState.update { state ->
                    recalculate(
                        if (currencyChanged) {
                            // La tasa escrita pertenecía a otra moneda: se descarta.
                            state.copy(
                                region = region,
                                rates = RateModel.fallbackFor(region),
                                rateInput = "",
                            )
                        } else {
                            state.copy(region = region)
                        },
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.cachedRates.collect { cached ->
                val state = _uiState.value
                if (cached != null && cached.currencyCode == state.region.currencyCode && cached.hasData) {
                    _uiState.update { current ->
                        var next = current.copy(rates = cached)
                        // Auto-relleno: si el usuario no fijó su propia tasa, usa la vigente.
                        if (next.rateInput.isBlank() && cached.parallelAverage > 0.0) {
                            next = next.copy(rateInput = formatNumber(cached.parallelAverage))
                        }
                        recalculate(next)
                    }
                }
            }
        }
        // Valores por defecto de comisión y margen ("custom_rates" del JSON).
        viewModelScope.launch {
            val fee = repository.defaultFeePercent.first()
            val margin = repository.defaultMarginPercent.first()
            _uiState.update { state ->
                recalculate(
                    state.copy(
                        feeInput = formatNumber(fee),
                        marginInput = formatNumber(margin),
                    ),
                )
            }
        }
    }

    fun onCostChange(input: String) = updateInput { it.copy(costInput = input) }

    fun onRateChange(input: String) = updateInput { it.copy(rateInput = input) }

    fun onFeeChange(input: String) = updateInput { it.copy(feeInput = input) }

    fun onMarginChange(input: String) = updateInput { it.copy(marginInput = input) }

    /** Copia la tasa paralela promedio actual al campo de tasa personalizada. */
    fun useCurrentParallelRate() {
        _uiState.update { state ->
            val rate = state.rates.parallelAverage
            if (rate > 0.0) recalculate(state.copy(rateInput = formatNumber(rate))) else state
        }
    }

    /** Recalcula el desglose sobre una copia del estado y la fija como vigente. */
    private fun recalculate(state: CalculatorUiState): CalculatorUiState {
        val cost = state.costInput.toDoubleOrNull()
        val rate = state.rateInput.toDoubleOrNull()
        val fee = (state.feeInput.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
        val margin = state.marginInput.toDoubleOrNull() ?: 0.0
        if (cost == null || rate == null) return state.copy(result = null)

        val suggested = calculateSuggestedPrice(cost, rate, fee, margin)
            ?: return state.copy(result = null)
        val breakEven = cost * rate * (1.0 + fee / 100.0)
        return state.copy(
            result = PriceResult(
                exchangeRate = rate,
                feePercent = fee,
                marginPercent = margin,
                breakEven = breakEven,
                suggestedPrice = suggested,
                netProfit = suggested - breakEven,
            ),
        )
    }

    private fun updateInput(transform: (CalculatorUiState) -> CalculatorUiState) {
        _uiState.update { recalculate(transform(it)) }
    }

    /** Desglose en texto plano para compartir por WhatsApp (moneda de la región). */
    fun buildShareText(): String {
        val state = _uiState.value
        val result = state.result
            ?: return "Completa los campos de la calculadora para generar la cotización."
        val region = state.region
        val symbol = region.currencySymbol
        val code = region.currencyCode

        val cost = state.costInput.toDoubleOrNull() ?: 0.0
        return buildString {
            appendLine("💵 *Dólar Paralelo ${region.countryName} – Cotización*")
            appendLine()
            appendLine("• Costo del producto: USD ${cost.f2()}")
            appendLine("• Tasa de cambio: ${result.exchangeRate.f2()} $code/USD")
            appendLine("• Comisión P2P/bancaria: ${result.feePercent.f2()}%")
            appendLine("• Margen de ganancia: ${result.marginPercent.f2()}%")
            appendLine("──────────────")
            appendLine("💰 *Precio de venta sugerido: $symbol ${result.suggestedPrice.f2()}*")
            appendLine("📈 Utilidad neta: $symbol ${result.netProfit.f2()}")
            appendLine("⚖️ Punto de equilibrio: $symbol ${result.breakEven.f2()}")
            appendLine()
            appendLine("Generado con Dólar Paralelo")
        }
    }

    companion object {
        fun formatNumber(value: Double): String = String.format(Locale.US, "%.2f", value)

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { PriceCalculatorViewModel(Graph.repository) }
        }
    }
}
