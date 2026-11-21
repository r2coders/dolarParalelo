package com.indieapps.boliviadolar.calculadora.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.indieapps.boliviadolar.calculadora.data.RegionConfig
import com.indieapps.boliviadolar.calculadora.ui.components.NumberInputField
import com.indieapps.boliviadolar.calculadora.ui.theme.Emerald
import com.indieapps.boliviadolar.calculadora.viewmodel.PriceCalculatorViewModel
import com.indieapps.boliviadolar.calculadora.viewmodel.PriceResult
import java.util.Locale

private fun Double.f2(): String = String.format(Locale.US, "%,.2f", this)

/**
 * Calculadora de Precios y Margen de Reposición: costo en USD, tasa
 * (personalizada o paralela actual), comisión P2P y margen deseado.
 * El resultado se recalcula en el ViewModel con cada cambio de campo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PriceCalculatorScreen(
    onBack: () -> Unit,
    viewModel: PriceCalculatorViewModel = viewModel(factory = PriceCalculatorViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsState()
    val result = state.result
    val context = LocalContext.current
    val region = state.region

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Calculadora de Reposición") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Calcula el precio de venta en ${region.countryName} a partir de tu costo en dólares.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            NumberInputField(
                value = state.costInput,
                onValueChange = viewModel::onCostChange,
                label = "Costo del producto",
                suffix = "USD",
            )

            NumberInputField(
                value = state.rateInput,
                onValueChange = viewModel::onRateChange,
                label = "Tasa de cambio",
                suffix = "${region.currencyCode}/USD",
                supportingText = "Tasa personalizada o la paralela actual",
            )
            TextButton(
                onClick = viewModel::useCurrentParallelRate,
                enabled = state.rates.parallelAverage > 0.0,
                modifier = Modifier.padding(start = 4.dp),
            ) {
                Text("Usar tasa paralela actual (${state.rates.parallelAverage.f2()})")
            }

            NumberInputField(
                value = state.feeInput,
                onValueChange = viewModel::onFeeChange,
                label = "Comisión P2P / bancaria",
                suffix = "%",
            )

            NumberInputField(
                value = state.marginInput,
                onValueChange = viewModel::onMarginChange,
                label = "Margen de ganancia deseado",
                suffix = "%",
                supportingText = if ((state.marginInput.toDoubleOrNull() ?: 0.0) >= 100.0) {
                    "El margen debe ser menor a 100%"
                } else {
                    null
                },
            )

            ResultCard(region = region, result = result)

            Button(
                onClick = { launchWhatsAppShare(context, viewModel.buildShareText()) },
                enabled = result != null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Share, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Compartir Cotización por WhatsApp")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ResultCard(region: RegionConfig, result: PriceResult?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (result == null) {
                Text(
                    text = "Completa costo, tasa y margen para ver el precio de venta sugerido.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                return@Column
            }
            Text(
                text = "Precio de venta sugerido",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = "${region.currencySymbol} ${result.suggestedPrice.f2()}",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Utilidad neta",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = "${region.currencySymbol} ${result.netProfit.f2()}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Emerald,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Punto de equilibrio",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Text(
                    text = "${region.currencySymbol} ${result.breakEven.f2()}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Text(
                text = "Fórmula: ((Costo × Tasa) × (1 + Comisión%)) ÷ (1 − Margen%)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
            )
        }
    }
}

/**
 * Lanza el flujo de compartir por WhatsApp con degradación robusta:
 * WhatsApp → WhatsApp Business → selector genérico del sistema.
 * Requiere las declaraciones <queries> del manifest (Android 11+).
 */
fun launchWhatsAppShare(context: Context, text: String) {
    for (pkg in WHATSAPP_PACKAGES) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            setPackage(pkg)
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            runCatching {
                context.startActivity(intent)
                return
            }
        }
    }
    // Fallback: selector del sistema con cualquier app que comparta texto.
    val genericIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(genericIntent, "Compartir cotización"))
    }
}

/** WhatsApp consumer y WhatsApp Business, en orden de preferencia. */
private val WHATSAPP_PACKAGES = listOf("com.whatsapp", "com.whatsapp.w4b")
