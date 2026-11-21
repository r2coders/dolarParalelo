# Dólar Paralelo Bolivia 🇧🇴

> Aplicación Android nativa (Kotlin + Jetpack Compose + MVVM) para seguir la **brecha cambiaria** entre el dólar oficial del BCB y el mercado paralelo/P2P boliviano, calcular costos de reposición y compartir cotizaciones por WhatsApp.

![Estado del build](https://img.shields.io/badge/build-exitoso-brightgreen) ![Plataforma](https://img.shields.io/badge/plataforma-Android-3DDC84) ![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF)

---

## 📚 Documentación

> Esta carpeta es un sitio **Docsify**: se puede leer directamente en GitHub, o en local con
> `cd docs && python3 -m http.server 4000` → abrir `http://localhost:4000` (o `npx docsify-cli serve docs`).
> Publicada en GitHub Pages, se sirve desde esta misma carpeta (`index.html` + `.nojekyll`).

| Guía | Contenido |
|------|-----------|
| [🚀 Guía de entorno local](guia-entorno-local.md) | Requisitos, cómo compilar, ejecutar en emulador/dispositivo, pruebas y solución de problemas |
| [🏗️ Guía de arquitectura](guia-arquitectura.md) | Cómo funciona: MVVM, flujo de datos, fórmulas de negocio, navegación |
| [⚙️ Guía de configuración](guia-configuracion.md) | Países/monedas, firma del release, puntos de extensión |

## ⚡ Inicio rápido (resumen)

```bash
# 1. Apunta el SDK de Android (si no usas Android Studio)
echo "sdk.dir=$HOME/Android/Sdk" > local.properties

# 2. Compila (debug o release firmado)
./gradlew :app:assembleDebug     # → app-debug.apk
./gradlew :app:assembleRelease   # → app-release.apk (firmado, instalable)

# 3. Instálalo en un dispositivo/emulador conectado
adb install -r app/build/outputs/apk/release/app-release.apk
```

> La guía completa paso a paso está en [🚀 Guía de entorno local](guia-entorno-local.md).

## 🧩 Qué hace la app

- **Datos reales y vivos**: escanea el **BCB** (bcb.gob.bo) para el dólar oficial dinámico con su fecha de vigencia, y el **P2P de Binance** (USDT/BOB) para la tasa paralela real; se actualiza al abrir, con pull-to-refresh, con el botón **"Actualizar dólar oficial (BCB)"** y en segundo plano cada 12 h (WorkManager).
- **ExchangeScreen** (pantalla principal): tarjetas con tasa paralela promedio ponderada, tasa oficial BCB (con fecha de vigencia) y brecha porcentual; conversor rápido BOB ⇄ USD con resultados comparados a tasa oficial vs paralela; *pull-to-refresh*; FAB hacia la calculadora.
- **PriceCalculatorScreen**: costo en USD, tasa personalizada o paralela actual, comisión P2P (%), margen deseado (%) → precio de venta sugerido en la moneda local, utilidad neta y punto de equilibrio; comparte el desglose por WhatsApp.
- **LegalScreen**: Términos y Condiciones, privacidad (la app no recopila datos) y exención de responsabilidad; accesible desde el pie de la pantalla principal.
- **Multi-moneda (internacional)**: Bolivia (Bs), Perú (S/), Argentina, Colombia, México y Brasil — la moneda se elige en la app y se recuerda entre sesiones.

## 📱 Ficha técnica

| Propiedad | Valor |
|-----------|-------|
| `applicationId` | `com.indieapps.boliviadolar.calculadora` |
| `minSdk` / `targetSdk` / `compileSdk` | **24** (Android 7.0+) / **36** (Android 16) / **37** |
| UI | Jetpack Compose (BOM **2026.09.00**) + Material 3 |
| Arquitectura | MVVM + repositorio único + DataStore + Retrofit |
| Red | Retrofit **3.0.0** + Gson |
| Navegación / Persistencia | Navigation Compose **2.10.2** / DataStore **1.3.0** |
| Build | Gradle 9.5 · AGP 9.3.3 · Kotlin 2.2.10 · JDK 17+ |
| Release | **Firmado** con keystore propio (`keystore/dolarparalelo-release.keystore`) |

> Las versiones del JSON original eran de ejemplo; el proyecto usa las líneas estables vigentes (nov-2026), limitadas a la plataforma `android-37.0` disponible en el entorno. El icono adaptativo (moneda dorada + flechas de intercambio sobre esmeralda) incluye capa *monochrome* para Android 13+ y PNGs legacy para Android 7.x.

## 📂 Estructura del proyecto

```
DolarParalelo/
├── app/src/main/java/com/indieapps/boliviadolar/calculadora/
│   ├── MainActivity.kt                  # Actividad única (grafo de navegación)
│   ├── data/                            # Modelos, DataStore, Retrofit, repositorio
│   ├── ui/theme/                        # Color · Theme · Type (Material 3)
│   ├── ui/components/                   # RateCard · NumberInputField
│   ├── ui/screens/                      # ExchangeScreen · PriceCalculatorScreen · LegalScreen
│   ├── ui/navigation/                   # AppNavigation (NavHost)
│   └── viewmodel/                       # ExchangeViewModel · PriceCalculatorViewModel
├── docs/                                # Esta documentación (Docsify)
└── docs/especificaciones_app.json       # Ver: ../especificaciones_app.json
```

> ℹ️ El archivo de especificaciones original vive en `apps/app01/especificaciones_app.json` (un nivel arriba del proyecto).
