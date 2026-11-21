package com.indieapps.boliviadolar.calculadora.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Emerald,
    onPrimary = Slate900,
    primaryContainer = EmeraldDeep,
    onPrimaryContainer = MintContainer,
    secondary = Amber,
    onSecondary = Slate900,
    secondaryContainer = GapAmber,
    onSecondaryContainer = AmberContainer,
    tertiary = OfficialBlue,
    background = Slate900,
    onBackground = Slate100,
    surface = Slate800,
    onSurface = Slate100,
    surfaceVariant = Slate700,
    onSurfaceVariant = Slate300,
    error = GapRed,
    outline = Slate500,
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldDark,
    onPrimary = Slate50,
    primaryContainer = MintContainer,
    onPrimaryContainer = EmeraldDeep,
    secondary = GapAmber,
    onSecondary = Slate50,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = Slate900,
    tertiary = OfficialBlue,
    background = Slate50,
    onBackground = Slate900,
    surface = Slate50,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate700,
    error = GapRed,
    outline = Slate500,
)

/**
 * Tema de la aplicación. El color dinámico está desactivado por defecto
 * para conservar la identidad visual de marca en todos los dispositivos.
 */
@Composable
fun DolarParaleloBoliviaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content,
    )
}
