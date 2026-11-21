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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Dirección de conversión seleccionada por el usuario. */
enum class ConversionDirection {
    LOCAL_TO_USD,
    USD_TO_LOCAL,
}

/** Estado inmutable de la pantalla principal de cotización y conversor. */
data class ExchangeUiState(
    /** Región (país/moneda) seleccionada. */
    val region: RegionConfig = RegionConfig.DEFAULT,
    /** True mientras el botón consulta el dólar oficial directamente. */
    val isOfficialLoading: Boolean = false,
    val isLoading: Boolean = false,
    val rates: RateModel = RateModel.DEFAULT,
    val amountInput: String = "100",
    val direction: ConversionDirection = ConversionDirection.LOCAL_TO_USD,
    val error: String? = null,
)

/**
 * ViewModel de la pantalla principal (ExchangeScreen):
 * expone la región vigente, las cotizaciones de su moneda, el monto a
 * convertir y la dirección de la conversión, recalculando de forma reactiva.
 */
class ExchangeViewModel(
    private val repository: ExchangeRateRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExchangeUiState())
    val uiState: StateFlow<ExchangeUiState> = _uiState.asStateFlow()

    init {
        // Arranque instantáneo con la caché local mientras llega la red.
        viewModelScope.launch {
            repository.cachedRates.collect { cached ->
                val state = _uiState.value
                if (cached != null && cached.currencyCode == state.region.currencyCode && cached.hasData) {
                    _uiState.update { it.copy(rates = cached) }
                }
            }
        }
        // Región persistida: al cambiar se recargan las cotizaciones de esa moneda.
        viewModelScope.launch {
            repository.selectedRegion.distinctUntilChanged().collect { region ->
                val currencyChanged = _uiState.value.region.currencyCode != region.currencyCode
                _uiState.update {
                    it.copy(
                        region = region,
                        rates = if (currencyChanged) RateModel.fallbackFor(region) else it.rates,
                    )
                }
                refresh()
            }
        }
    }

    /** Recarga las cotizaciones del mercado (remoto -> caché -> respaldo). */
    fun refresh() {
        viewModelScope.launch {
            val region = _uiState.value.region
            _uiState.update { it.copy(isLoading = true, error = null) }
            val result = runCatching { repository.refreshRates(region) }
            _uiState.update { state ->
                result.fold(
                    onSuccess = { rates -> state.copy(isLoading = false, rates = rates) },
                    onFailure = { error ->
                        state.copy(
                            isLoading = false,
                            error = error.message ?: "No se pudieron actualizar las cotizaciones",
                        )
                    },
                )
            }
        }
    }

    /**
     * Cambia la región (país/moneda), la persiste y refresca sus cotizaciones.
     */
    fun onRegionChange(region: RegionConfig) {
        if (region.code == _uiState.value.region.code) return
        viewModelScope.launch {
            repository.selectRegion(region)
            // El collector de selectedRegion se encarga de actualizar y refrescar.
        }
    }

    /**
     * Refresca SOLO el dólar oficial de la región (botón dedicado):
     * BCB en Bolivia, API de referencia en los demás países.
     */
    fun refreshOfficialRate() {
        viewModelScope.launch {
            val region = _uiState.value.region
            _uiState.update { it.copy(isOfficialLoading = true, error = null) }
            val result = runCatching { repository.refreshOfficialRate(region) }
            _uiState.update { state ->
                result.fold(
                    onSuccess = { rates -> state.copy(isOfficialLoading = false, rates = rates) },
                    onFailure = { error ->
                        state.copy(
                            isOfficialLoading = false,
                            error = error.message ?: "No se pudo obtener el dólar oficial",
                        )
                    },
                )
            }
        }
    }

    /** Actualiza el monto a convertir; los resultados se recalculan en tiempo real. */
    fun onAmountChange(input: String) {
        _uiState.update { it.copy(amountInput = input) }
    }

    /** Invierte la relación de divisas (local a USD o USD a local). */
    fun toggleDirection() {
        _uiState.update { state ->
            state.copy(
                direction = if (state.direction == ConversionDirection.LOCAL_TO_USD) {
                    ConversionDirection.USD_TO_LOCAL
                } else {
                    ConversionDirection.LOCAL_TO_USD
                },
            )
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { ExchangeViewModel(Graph.repository) }
        }
    }
}
