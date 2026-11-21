package com.indieapps.boliviadolar.calculadora

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.indieapps.boliviadolar.calculadora.ui.navigation.AppNavigation
import com.indieapps.boliviadolar.calculadora.ui.theme.DolarParaleloBoliviaTheme

/**
 * Actividad única de la aplicación. La inicialización global (dependencias
 * y la revisión periódica de cotizaciones) vive en [DolarParaleloApp].
 * El Scaffold raíz aloja el grafo de navegación Compose (MVVM).
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DolarParaleloBoliviaTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AppNavigation(padding = innerPadding)
                }
            }
        }
    }
}
