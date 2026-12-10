package com.indieapps.boliviadolar.calculadora.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** Fecha de la versión vigente de los términos. */
private const val LAST_UPDATED = "9 de diciembre de 2026"

/**
 * Pantalla legal: Términos y Condiciones de uso, aviso de privacidad
 * (la app no recopila ni guarda datos del usuario) y exención de
 * responsabilidad. Accesible desde el pie de la pantalla principal.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: ""
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Términos y Condiciones") },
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Dólar Paralelo",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = "Última actualización: $LAST_UPDATED",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            LegalSection(
                title = "1. Aceptación de los términos",
                body = "Al instalar y utilizar esta aplicación (la «Aplicación»), usted acepta de forma plena los presentes Términos y Condiciones de Uso. Si no está de acuerdo con alguno de ellos, no utilice la Aplicación.",
            )
            LegalSection(
                title = "2. Descripción del servicio",
                body = "La Aplicación es una herramienta informativa independiente, desarrollada por terceros. NO representa a ninguna entidad pública ni gubernamental, y NO está afiliada, patrocinada, autorizada ni respaldada por el Banco Central de Bolivia ni por organismo estatal alguno. Muestra tasas de cambio de referencia (dólar oficial y dólar paralelo) obtenidas de fuentes públicas — Banco Central de Bolivia (https://www.bcb.gob.bo/), mercado P2P de Binance (https://p2p.binance.com/) y ExchangeRate-API (https://www.exchangerate-api.com/) —, junto con un conversor de divisas y una calculadora de precios de reposición. Toda la información tiene carácter exclusivamente informativo y no es información oficial.",
            )
            LegalSection(
                title = "3. Sin asesoría financiera",
                body = "Ninguno de los contenidos de la Aplicación constituye asesoría financiera, cambiaria, contable, legal o tributaria. Las tasas mostradas pueden estar desactualizadas, diferir de las del mercado real o contener errores. Verifique siempre con las fuentes oficiales antes de realizar cualquier operación financiera o comercial.",
            )
            LegalSection(
                title = "4. Exención de responsabilidad",
                body = "La Aplicación se proporciona «tal cual» y «según disponibilidad», sin garantías de ningún tipo. En la máxima medida permitida por la ley, el desarrollador NO se responsabiliza por: (a) pérdidas de dinero, ganancias u oportunidades derivadas del uso de la información mostrada; (b) decisiones de compra, venta, importación, fijación de precios u operaciones cambiarias; (c) interrupciones del servicio, errores, omisiones o inexactitudes de los datos; (d) el mal uso que el usuario haga de la Aplicación. El uso de la Aplicación es bajo su propio riesgo y responsabilidad.",
            )
            LegalSection(
                title = "5. Uso lícito",
                body = "Usted se compromete a utilizar la Aplicación únicamente con fines lícitos y conformes a la legislación aplicable. Cualquier uso ilegal o contrario a derechos de terceros es responsabilidad exclusiva del usuario.",
            )
            LegalSection(
                title = "6. Privacidad: esta app no recopila ni guarda sus datos",
                body = "La Aplicación no crea cuentas de usuario, no recopila, almacena, transmite ni comparte datos personales, y no incluye publicidad ni herramientas de análisis. Sus preferencias (país/moneda, comisión y margen) y la última cotización consultada se guardan únicamente en su dispositivo y se eliminan al desinstalar la Aplicación. El único permiso solicitado es el acceso a Internet, imprescindible para consultar las tasas en las fuentes públicas. El desarrollador no ve, recibe ni almacena ninguna información suya.",
            )
            LegalSection(
                title = "7. Fuentes de la información y falta de representación oficial",
                body = "Las tasas provienen de fuentes públicas y verificables: Banco Central de Bolivia (https://www.bcb.gob.bo/), Binance (https://p2p.binance.com/) y ExchangeRate-API (https://www.exchangerate-api.com/). La Aplicación NO representa a ninguna entidad pública ni gubernamental y no es una aplicación oficial del Banco Central de Bolivia. Sus propios términos de uso y su disponibilidad aplican, y el desarrollador no está afiliado, patrocinado ni respaldado por dichas entidades. La disponibilidad y exactitud de esos servicios no está garantizada.",
            )
            LegalSection(
                title = "8. Propiedad intelectual",
                body = "El nombre, el diseño y el código de la Aplicación pertenecen a su desarrollador. Queda prohibida su reproducción, distribución o modificación no autorizadas.",
            )
            LegalSection(
                title = "9. Modificaciones de los términos",
                body = "Estos términos pueden actualizarse en cualquier momento para reflejar mejoras o cambios en la Aplicación. La versión vigente estará siempre disponible en esta pantalla y su uso continuado implica la aceptación de la versión actualizada.",
            )
            LegalSection(
                title = "10. Ley aplicable",
                body = "Los presentes términos se rigen por la legislación de la República de Bolivia. Cualquier controversia se resolverá ante las autoridades competentes de dicha jurisdicción.",
            )

            Text(
                text = "Contacto: a través del listado de la Aplicación en Google Play." +
                    if (versionName.isNotBlank()) "\nVersión $versionName" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun LegalSection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
