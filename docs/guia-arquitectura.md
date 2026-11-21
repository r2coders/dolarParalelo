# 🏗️ Guía de arquitectura

Cómo funciona **Dólar Paralelo** por dentro: capas MVVM, flujo de datos multi-moneda, fórmulas de negocio y navegación.

---

## 1. Stack tecnológico (versiones estables vigentes, nov-2026)

> Las versiones del JSON de especificación eran de **ejemplo**; el proyecto usa las líneas actuales.

| Capa | Tecnología | Versión |
|------|-----------|---------|
| UI | Jetpack Compose + Material 3 (+ icons-core) | BOM **2026.09.00** |
| Arquitectura | MVVM (`lifecycle-viewmodel-compose`) | 2.11.1 |
| Navegación | `navigation-compose` | 2.10.2 |
| Persistencia | DataStore Preferences | 1.3.0 |
| Red | OkHttp + Gson | 4.12.0 · 2.13.1 |
| Base | `core-ktx` 1.19.1 · `activity-compose` 1.13.0 | — |
| Compatibilidad | Desugaring (`desugar_jdk_libs`) | 2.1.5 |

Build: Gradle 9.5 (wrapper) · AGP 9.3.3 · Kotlin 2.2.10 (incluido en AGP) · **minSdk 24** · **targetSdk 36** · compileSdk 37 · release firmado.

---

## 2. Capas y responsabilidades

```
┌───────────────────────────────────────────────────────────────┐
│  UI (Compose)                                                 │
│  ExchangeScreen · PriceCalculatorScreen · LegalScreen · AppNav │
│  components: AdBanner · RateCard · NumberInputField           │
│  theme: Color · Theme · Type                                   │
├──────────────────────── ▲ collectAsState() ───────────────────┤
│  VIEWMODEL (StateFlow)                                        │
│  ExchangeViewModel      · PriceCalculatorViewModel             │
│  Estado inmutable + lógica de presentación (sin Android UI)   │
├──────────────────────── ▼ repositorio (suspend) ──────────────┤
│  DATA                                                         │
│  ExchangeRateRepository  ── Single Source of Truth            │
│   ├── ExchangeRateApiService   (Retrofit, remoto)             │
│   └── ExchangeRatePreferences  (DataStore, local)             │
│  Modelos: RateModel · ExchangeHistoryEntity                    │
│  Graph: contenedor de dependencias manual (DI sin Hilt)       │
└───────────────────────────────────────────────────────────────┘
```

### Inyección de dependencias

La especificación no incluye Hilt/Koin, así que se usa un **ServiceLocator mínimo** (`Graph` en `ExchangeRateRepository.kt`), inicializado una única vez en `MainActivity.onCreate()`:

```kotlin
Graph.initialize(applicationContext)   // crea Retrofit + DataStore + repositorio
```

Los ViewModels se crean con factories estándar:

```kotlin
viewModel(factory = ExchangeViewModel.Factory)
viewModel(factory = PriceCalculatorViewModel.Factory)
```

---

## 3. Fuentes de datos REALES 🌐

El dólar oficial del BCB **ya no es estacionario**: es dinámico y el banco lo ajusta periódicamente (nov-2026: Bs 11,75). La app consume dos fuentes vivas:

| Fuente | Servicio | Qué aporta |
|--------|----------|------------|
| **BCB** (bcb.gob.bo) | `BcbApiService` — escanea la portada y extrae el KPI `bcb-tco-num` + fecha de vigencia `<time datetime>` | Tipo de cambio **oficial** vigente |
| **Binance P2P** | `BinanceP2pApiService` — `POST /bapi/c2c/v2/friendly/c2c/adv/search` (USDT/BOB, pública) | Promedio de las **5 mejores ofertas** de compra y venta → tasa paralela real |

**Cuándo se actualizan:**
1. Al **abrir la app** (fetch en el `init` del ViewModel).
2. Con **pull-to-refresh** (todas las fuentes en paralelo).
3. Con el **botón "Actualizar dólar oficial (BCB)"** → `repository.refreshOfficialRate()` escanea solo el BCB bajo demanda.
4. En **segundo plano cada 12 h** vía WorkManager (`RefreshRatesWorker` + `DolarParaleloApp`), para que siempre haya datos recientes en caché.

Cada fuente degrada de forma independiente: red → caché DataStore → último valor de referencia. Los parsers (`parseOfficialRate`, `parseAdPrices`) están separados y cubiertos por tests unitarios sin red.

---

## 4. Flujo de datos (una iteración típica)

1. **Arranque**: `DolarParaleloApp` inicializa `Graph` y agenda el Worker; la región persistida define la moneda de toda la sesión.
2. **Caché instantánea**: `ExchangeViewModel.init` colecciona `repository.cachedRates` → si hay datos en DataStore, la UI muestra tasas al instante mientras salen las peticiones reales.
3. **Refresh** (apertura / pull / botón oficial): `refreshRates(region)` consulta el oficial (BCB o er-api) y Binance P2P **en paralelo** (`async`), fusiona resultados con fallbacks por fuente y persiste en DataStore + histórico.
4. **Reactividad**: cada `update` del `MutableStateFlow` recompone solo lo que cambió; escribir en el monto recalcula conversiones en tiempo real.

---

## 4. Lógica de negocio (la parte importante 🧮)

> Con datos reales nov-2026: oficial 11,75 · paralelo prom. ~11,94 → brecha ≈ **+1,6%**. (En la era pre-2025 la brecha llegaba a ~87% porque el oficial estaba congelado en 6,96; el BCB ahora lo mueve.)

### 4.1 Tasa paralela promedio ponderada

```text
calle        = (parallel_buy + parallel_sell) / 2
paralela_prom = 0.60 × usdt_p2p  +  0.40 × calle
```

El P2P (Binance) pesa 60% por mayor volumen y menor dispersión; la cotización callejera, 40%. *Con el JSON de ejemplo: `0.6×13.05 + 0.4×12.975 = 13.02`.*

### 4.2 Brecha cambiaria porcentual

```text
brecha% = ((paralela_prom − oficial_venta) / oficial_venta) × 100
```

Ejemplo: `((13.02 − 6.96) / 6.96) × 100 ≈ 87.07 %`.

### 4.3 Calculadora de reposición

```text
costo_total_BOB  = Costo_USD × Tasa × (1 + Comisión% / 100)      ← punto de equilibrio
precio_sugerido  = costo_total_BOB / (1 − Margen% / 100)
utilidad_neta    = precio_sugerido − costo_total_BOB
```

Ejemplo de la especificación (validado en unit tests): `100 × 13.05 × 1.015 / 0.75 = 1 766.10 BOB`, utilidad `441.53 BOB`.

**Reglas de validación** (`calculateSuggestedPriceBob` en `PriceCalculatorViewModel.kt`): tasa ≤ 0, margen < 0 o ≥ 100%, costo o comisión negativos → resultado inválido (la UI deshabilita "Compartir" y muestra el motivo).

### 4.4 Conversor bidireccional

- **BOB → USD**: `monto / tasa` (oficial o paralela, se muestra **ambas** columnas y la diferencia a favor del paralelo).
- **USD → BOB**: `monto × tasa`.

---

## 5. Pantallas y comportamientos

### ExchangeScreen (`ui/screens/ExchangeScreen.kt`)

| Elemento | Comportamiento |
|----------|----------------|
| Tarjetas de tasas | Paralelo prom. / Oficial BCB / Brecha % (destacada) |
| Selector + botón ⇄ | Alterna `ConversionDirection` (BOB⇄USD) al instante |
| Campo de monto | `NumberInputField` filtra entrada decimal; recalcula en tiempo real |
| Resultado | Card comparativa oficial vs paralela + diferencia |
| Pull-to-refresh | `PullToRefreshBox` (Material 3 moderno) → `viewModel.refresh()` |
| FAB "Calculadora" | Navega a `price_calculator` |

### PriceCalculatorScreen (`ui/screens/PriceCalculatorScreen.kt`)

Entradas: Costo USD · Tasa (manual o botón **"Usar tasa paralela actual"**) · Comisión % · Margen %.
Salidas: precio sugerido, utilidad neta, punto de equilibrio y fórmula aplicada.
Acción: **"Compartir Cotización por WhatsApp"** construye el desglose en texto plano y lanza `Intent.ACTION_SEND` con `setPackage("com.whatsapp")` (+ fallback al chooser genérico).

---

## 6. Multi-moneda (regiones) 🌎

> Anuncios **eliminados** en v1.1.0: los IDs de prueba de Google mostraban anuncios de demostración en producción. Ver [Guía de configuración](guia-configuracion.md) si se desean reintroducir con IDs reales.

El usuario elige el país/moneda en el selector de la pantalla principal (`RegionSelector` → `ExchangeViewModel.onRegionChange`); la elección persiste en DataStore (`selected_region_code`) y alimenta toda la app:

| Pieza | Rol |
|-------|-----|
| `RegionConfig.ALL` (`data/RegionCatalog.kt`) | Catálogo de países: código, moneda ISO-4217, símbolo y fuente del oficial |
| `RateModel.currencyCode` | La caché guarda a qué moneda pertenece cada tasación; nunca se mezclan países |
| `BinanceP2pApiService.fetchParallelRates(fiat)` | Paralelo por moneda (BOB, PEN, ARS, COP, MXN, BRL) |
| `BcbApiService` / `ErApiService` | Oficial Bolivia (escaneo) / oficial de referencia resto |

---

## 7. Persistencia (DataStore)

Archivo `exchange_rates` (`ExchangeRatePreferences.kt`):

| Clave | Contenido |
|-------|-----------|
| `cached_rates_json` | Última `RateModel` persistida (JSON) |
| `history_json` | Últimos **30** snapshots (`ExchangeHistoryEntity`, brecha histórica) |
| `default_p2p_fee_percentage` | Comisión por defecto (1.5%) |
| `default_margin_percentage` | Margen por defecto (25%) |
| `selected_region_code` | País/moneda elegido por el usuario (multi-moneda) |

Los valores por defecto alimentan la calculadora en el primer arranque (espejo de `custom_rates` del JSON de la especificación).

---

## 8. Contrato de la API y navegación

**Fuentes reales** (ver sección 3): portada de **bcb.gob.bo** (escaneo HTML) y **Binance P2P** (`adv/search`). Además existe un endpoint JSON genérico opcional (`ExchangeRateApiService`, `GET v1/bolivia/rates.json`) como fuente alternativa configurable:

```json
{
  "last_updated": "2024-11-20T14:30:00Z",
  "rates": {
    "official_buy": 6.86, "official_sell": 6.96,
    "parallel_buy": 12.80, "parallel_sell": 13.15,
    "usdt_p2p": 13.05
  },
  "custom_rates": { "default_p2p_fee_percentage": 1.5, "default_margin_percentage": 25.0 }
}
```

Mapeo con `@SerializedName` → `ExchangeRateResponse`. La URL es un *placeholder* configurable con fallback automático ([cómo cambiarla](guia-configuracion.md#endpoint-de-la-api)).

**Navegación** (`AppNavigation.kt`): `exchange` (inicio) ⇄ `price_calculator`; `exchange` → `legal` (Términos y Condiciones, enlace al pie de la pantalla principal).

---

## 9. Dónde tocar para cada cambio

| Quiero cambiar… | Archivo |
|-----------------|---------|
| Colores / tema | `ui/theme/Color.kt`, `Theme.kt` |
| Fórmula de precio o validaciones | `viewmodel/PriceCalculatorViewModel.kt` (`calculateSuggestedPrice`) |
| Pesos del promedio paralelo | `data/RateModel.kt` (`USDT_P2P_WEIGHT`, `STREET_WEIGHT`) |
| Escaneo del BCB (selectores/regex) | `data/BcbApiService.kt` (`parseOfficialRate`) |
| Ofertas P2P consideradas | `data/BinanceP2pApiService.kt` (`rows`, `topN`) |
| Frecuencia de actualización de fondo | `DolarParaleloApp` (PeriodicWorkRequest, 12 h) |
| Países/monedas soportados | `data/RegionCatalog.kt` (`RegionConfig.ALL`) |
| Texto compartido por WhatsApp | `PriceCalculatorViewModel.buildShareText()` |

➡️ Siguiente: [⚙️ Guía de configuración — monedas, firma y puntos de extensión](guia-configuracion.md)
