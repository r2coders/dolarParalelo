package com.indieapps.boliviadolar.calculadora.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.indieapps.boliviadolar.calculadora.data.RateModel
import com.indieapps.boliviadolar.calculadora.data.RegionConfig
import com.indieapps.boliviadolar.calculadora.ui.components.NumberInputField
import com.indieapps.boliviadolar.calculadora.ui.components.RateCard
import com.indieapps.boliviadolar.calculadora.ui.theme.GapAmber
import com.indieapps.boliviadolar.calculadora.ui.theme.OfficialBlue
import com.indieapps.boliviadolar.calculadora.ui.theme.ParallelOrange
import com.indieapps.boliviadolar.calculadora.viewmodel.ConversionDirection
import com.indieapps.boliviadolar.calculadora.viewmodel.ExchangeUiState
import com.indieapps.boliviadolar.calculadora.viewmodel.ExchangeViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Icono de intercambio de divisas (swap horizontal), dibujado manualmente
 * porque material-icons-core no lo incluye.
 */
private val SwapArrowsIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "SwapArrows",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(6.99f, 11f)
            lineTo(3f, 15f)
            lineTo(6.99f, 19f)
            lineTo(6.99f, 16f)
            lineTo(14f, 16f)
            lineTo(14f, 14f)
            lineTo(6.99f, 14f)
            close()
            moveTo(21f, 9f)
            lineTo(17.01f, 5f)
            lineTo(17.01f, 8f)
            lineTo(10f, 8f)
            lineTo(10f, 10f)
            lineTo(17.01f, 10f)
            lineTo(17.01f, 13f)
            close()
        }
    }.build()
}

/** Formato numérico con 2 decimales y separador de miles. */
private fun Double.f2(): String = String.format(Locale.US, "%,.2f", this)

private fun Double.f1(): String = String.format(Locale.US, "%,.1f", this)

/** Valor listo para mostrar; "—" cuando la región aún no tiene ese dato. */
private fun Double.f2OrDash(): String = if (this > 0.0) f2() else "—"

private fun Double.f1OrDash(): String = if (this > 0.0) f1() else "—"

/** Convierte la marca ISO-8601 del servicio a una fecha legible. */
private fun String?.toDisplayTimestamp(): String {
    if (isNullOrEmpty()) return "Tasas de referencia (sin conexión)"
    return runCatching {
        Instant.parse(this)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.getDefault()))
    }.getOrDefault(this)
}

/**
 * Pantalla principal: cotización paralelo/oficial de la MONEDA de la región
 * seleccionada (multi-moneda) con brecha porcentual, conversor rápido
 * moneda local <-> USD/USDT y acceso a la Calculadora de Reposición.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExchangeScreen(
    onNavigateToCalculator: () -> Unit,
    onNavigateToLegal: () -> Unit,
    viewModel: ExchangeViewModel = viewModel(factory = ExchangeViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(state.region.appTitle) },
                actions = { RegionSelector(state.region, viewModel::onRegionChange) },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNavigateToCalculator,
                icon = { Icon(Icons.Filled.ShoppingCart, contentDescription = null) },
                text = { Text("Calculadora") },
            )
        },
    ) { innerPadding ->
        // Pull-to-refresh: al soltar el gesto se recargan las cotizaciones del mercado.
        PullToRefreshBox(
            isRefreshing = state.isLoading,
            onRefresh = viewModel::refresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Spacer(Modifier.height(4.dp))
                HeaderSection(state)
                RatesSection(
                    region = state.region,
                    rates = state.rates,
                    isOfficialLoading = state.isOfficialLoading,
                    onRefreshOfficial = viewModel::refreshOfficialRate,
                )
                ConverterSection(
                    state = state,
                    onAmountChange = viewModel::onAmountChange,
                    onToggleDirection = viewModel::toggleDirection,
                )
                ConversionResultSection(state)
                // Acceso discreto a los términos legales (pie de pantalla).
                TextButton(
                    onClick = onNavigateToLegal,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(
                        text = "Términos y Condiciones · Privacidad",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(72.dp)) // despeja el FAB
            }
        }
    }
}

/** Selector de país/moneda (multi-moneda): persiste la elección y recarga tasas. */
@Composable
private fun RegionSelector(
    selected: RegionConfig,
    onRegionChange: (RegionConfig) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    TextButton(onClick = { expanded = true }) {
        Text("${selected.currencyCode} · ${selected.countryName}")
        Icon(Icons.Filled.ArrowDropDown, contentDescription = "Cambiar país/moneda")
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        RegionConfig.ALL.forEach { region ->
            DropdownMenuItem(
                text = { Text("${region.countryName} (${region.currencySymbol} ${region.currencyCode})") },
                onClick = {
                    expanded = false
                    onRegionChange(region)
                },
            )
        }
    }
}

@Composable
private fun HeaderSection(state: ExchangeUiState) {
    Column {
        Text(
            text = "Actualizado: ${state.rates.lastUpdated.toDisplayTimestamp()}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        state.error?.let { error ->
            Text(
                text = error,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun RatesSection(
    region: RegionConfig,
    rates: RateModel,
    isOfficialLoading: Boolean,
    onRefreshOfficial: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RateCard(
                title = "Paralelo (prom.)",
                value = rates.parallelAverage.f2OrDash(),
                subtitle = "USDT P2P: ${rates.usdtP2p.f2OrDash()}",
                valueColor = ParallelOrange,
                modifier = Modifier.weight(1f),
            )
            RateCard(
                title = "Oficial ${region.officialSourceLabel}",
                value = rates.officialSell.f2OrDash(),
                subtitle = rates.officialDate?.takeIf { it.isNotBlank() }
                    ?.let { "Vigente: $it" }
                    ?: region.officialSourceLabel,
                valueColor = OfficialBlue,
                modifier = Modifier.weight(1f),
            )
        }
        if (rates.officialSell > 0.0 && rates.parallelAverage > 0.0) {
            RateCard(
                title = "Brecha cambiaria",
                value = "${if (rates.gapPercent >= 0) "+" else ""}${rates.gapPercent.f1()}%",
                subtitle = "El mercado paralelo sobre el tipo de cambio oficial",
                valueColor = GapAmber,
                emphasized = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        // El dólar oficial es dinámico: botón para consultarlo bajo demanda.
        FilledTonalButton(
            onClick = onRefreshOfficial,
            enabled = !isOfficialLoading,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (isOfficialLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                )
            } else {
                Icon(Icons.Filled.Refresh, contentDescription = null)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                if (isOfficialLoading) {
                    "Consultando ${region.officialSourceLabel}…"
                } else {
                    "Actualizar dólar oficial (${region.officialSourceLabel})"
                },
            )
        }
    }
}

@Composable
private fun ConverterSection(
    state: ExchangeUiState,
    onAmountChange: (String) -> Unit,
    onToggleDirection: () -> Unit,
) {
    val fromCurrency = if (state.direction == ConversionDirection.LOCAL_TO_USD) {
        state.region.currencyCode
    } else {
        "USD"
    }
    val toCurrency = if (state.direction == ConversionDirection.LOCAL_TO_USD) "USD" else state.region.currencyCode
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Conversor rápido",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "$fromCurrency  →  $toCurrency",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onToggleDirection) {
                    Icon(
                        imageVector = SwapArrowsIcon,
                        contentDescription = "Invertir divisas",
                    )
                }
            }
            NumberInputField(
                value = state.amountInput,
                onValueChange = onAmountChange,
                label = "Monto en $fromCurrency",
                suffix = fromCurrency,
            )
        }
    }
}

@Composable
private fun ConversionResultSection(state: ExchangeUiState) {
    val rates = state.rates
    val region = state.region
    val amount = state.amountInput.toDoubleOrNull() ?: 0.0
    val local = region.currencyCode
    val fromCurrency = if (state.direction == ConversionDirection.LOCAL_TO_USD) local else "USD"
    val toCurrency = if (state.direction == ConversionDirection.LOCAL_TO_USD) "USD" else local

    // Conversión a tasa oficial vs paralela según la dirección elegida;
    // sin datos de la región aún, los resultados se muestran como "—".
    val officialResult: Double
    val parallelResult: Double
    if (state.direction == ConversionDirection.LOCAL_TO_USD) {
        officialResult = if (rates.officialSell > 0.0) amount / rates.officialSell else 0.0
        parallelResult = if (rates.parallelAverage > 0.0) amount / rates.parallelAverage else 0.0
    } else {
        officialResult = amount * rates.officialSell
        parallelResult = amount * rates.parallelAverage
    }
    val difference = parallelResult - officialResult
    val hasData = rates.officialSell > 0.0 && rates.parallelAverage > 0.0

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Resultado ($fromCurrency → $toCurrency)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            ResultRow(
                label = "Tasa oficial (${rates.officialSell.f2OrDash()})",
                value = "${officialResult.f2OrDash()} $toCurrency",
                valueColor = OfficialBlue,
            )
            ResultRow(
                label = "Tasa paralela (${rates.parallelAverage.f2OrDash()})",
                value = "${parallelResult.f2OrDash()} $toCurrency",
                valueColor = ParallelOrange,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = when {
                    !hasData -> "Sin datos todavía: desliza para actualizar las cotizaciones."
                    difference >= 0 ->
                        "Diferencia a tu favor: ${difference.f2()} $toCurrency usando el mercado paralelo"
                    else -> "Diferencia: ${difference.f2()} $toCurrency"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun ResultRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = valueColor,
        )
    }
}
