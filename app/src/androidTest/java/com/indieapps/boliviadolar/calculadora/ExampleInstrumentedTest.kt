package com.indieapps.boliviadolar.calculadora

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Prueba instrumentada básica: verifica el packageId de la app
 * (com.indieapps.boliviadolar.calculadora según la especificación).
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {

    @Test
    fun useAppContext() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.indieapps.boliviadolar.calculadora", appContext.packageName)
    }
}
