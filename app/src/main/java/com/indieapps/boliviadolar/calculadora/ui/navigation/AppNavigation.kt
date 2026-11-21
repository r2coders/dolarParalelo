package com.indieapps.boliviadolar.calculadora.ui.navigation

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.indieapps.boliviadolar.calculadora.ui.screens.ExchangeScreen
import com.indieapps.boliviadolar.calculadora.ui.screens.LegalScreen
import com.indieapps.boliviadolar.calculadora.ui.screens.PriceCalculatorScreen

/** Rutas de navegación de la aplicación. */
object Routes {
    const val EXCHANGE = "exchange"
    const val PRICE_CALCULATOR = "price_calculator"
    const val LEGAL = "legal"
}

/**
 * Grafo de navegación principal:
 * ExchangeScreen (inicio) -> PriceCalculatorScreen / LegalScreen.
 */
@Composable
fun AppNavigation(
    padding: PaddingValues,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = Routes.EXCHANGE,
        modifier = modifier.padding(padding),
    ) {
        composable(Routes.EXCHANGE) {
            ExchangeScreen(
                onNavigateToCalculator = {
                    navController.navigate(Routes.PRICE_CALCULATOR) {
                        launchSingleTop = true
                    }
                },
                onNavigateToLegal = {
                    navController.navigate(Routes.LEGAL) {
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(Routes.PRICE_CALCULATOR) {
            PriceCalculatorScreen(
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.LEGAL) {
            LegalScreen(
                onBack = { navController.popBackStack() },
            )
        }
    }
}
