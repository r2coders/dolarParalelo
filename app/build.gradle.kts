import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Credenciales de firma en keystore.properties (fuera del repositorio git).
val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

android {
    namespace = "com.indieapps.boliviadolar.calculadora"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.indieapps.boliviadolar.calculadora"
        minSdk = 24 // Android 7.0+: cobertura máxima de dispositivos
        targetSdk = 36 // Android 16 (requisito vigente de Play Store)
        versionCode = 3
        versionName = "1.1.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            storeFile = rootProject.file(keystoreProperties.getProperty("storeFile") ?: "keystore/dolarparalelo-release.keystore")
            storePassword = keystoreProperties.getProperty("storePassword")
            keyAlias = keystoreProperties.getProperty("keyAlias")
            keyPassword = keystoreProperties.getProperty("keyPassword")
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true // java.time en minSdk 24
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    // ===== Librerías ACTUALIZADAS a versiones estables vigentes =====
    // (las del JSON eran de ejemplo; estas son las actuales de Nov/2026)

    // Core / Lifecycle / Activity
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    implementation("androidx.activity:activity-compose:1.13.0")

    // Jetpack Compose (BOM sep-2026: el más reciente compatible con la
    // plataforma android-37.0 instalada; 2026.11 exige la 37.1)
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    // Material Icons Core: material3 moderno ya no lo arrastra por defecto
    implementation("androidx.compose.material:material-icons-core")

    // Arquitectura MVVM + Navegación + Persistencia (DataStore)
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.navigation:navigation-compose:2.10.2")
    implementation("androidx.datastore:datastore-preferences:1.3.0")

    // Red + serialización (fuentes de cotizaciones y caché en DataStore)
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.google.code.gson:gson:2.13.1")

    // Desugaring: java.time y demás APIs modernas en minSdk 24
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.5")

    // Revisión periódica de cotizaciones (el dólar oficial del BCB es dinámico)
    implementation("androidx.work:work-runtime-ktx:2.12.0")

    // ===== Pruebas =====
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2026.09.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
