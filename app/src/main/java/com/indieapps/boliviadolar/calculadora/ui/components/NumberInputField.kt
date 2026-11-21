package com.indieapps.boliviadolar.calculadora.ui.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import com.indieapps.boliviadolar.calculadora.ui.theme.DolarParaleloBoliviaTheme

/**
 * Acepta únicamente números decimales positivos (se normaliza la coma a punto).
 */
private val DECIMAL_REGEX = Regex("^\\d{0,9}([.]\\d{0,4})?$")

/**
 * Campo de texto numérico reutilizable (montos, tasas, porcentajes).
 * Filtra la entrada inválida y recalcula el estado reactivo del ViewModel.
 */
@Composable
fun NumberInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    suffix: String? = null,
    supportingText: String? = null,
    enabled: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val normalized = raw.replace(',', '.')
            if (normalized.isEmpty() || normalized.matches(DECIMAL_REGEX)) {
                onValueChange(normalized)
            }
        },
        modifier = modifier.fillMaxWidth(),
        label = { Text(label) },
        suffix = { if (suffix != null) Text(suffix) },
        supportingText = if (supportingText != null) {
            { Text(supportingText) }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = ImeAction.Done,
        ),
        singleLine = true,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
    )
}

@Preview(showBackground = true)
@Composable
private fun NumberInputFieldPreview() {
    DolarParaleloBoliviaTheme {
        NumberInputField(
            value = "100",
            onValueChange = {},
            label = "Monto en BOB",
            suffix = "BOB",
        )
    }
}
