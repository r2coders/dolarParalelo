# ⚙️ Guía de configuración

Todo lo que hay que saber para mantener y extender la app en producción: países/monedas soportados, firma del release y puntos de extensión.

---

## 1. Anuncios (AdMob)

> **Eliminados en v1.1.0.** La app se publicó **sin anuncios**: los IDs de prueba de Google mostraban anuncios rotulados "Anuncio de prueba", algo que no puede ir a producción (política de AdMob). El SDK, el banner (`AdBanner.kt`) y el intersticial de la calculadora se quitaron por completo, junto con la dependencia `play-services-ads`.

Si más adelante quieres monetizar con anuncios reales:

1. Añade de nuevo `implementation("com.google.android.gms:play-services-ads:…")` en `app/build.gradle.kts`.
2. Declara tu App ID real en el manifest: `<meta-data android:name="com.google.android.gms.ads.APPLICATION_ID" android:value="ca-app-pub-XXXX~XXXX" />` (usa `~`).
3. Crea banner/intersticial con **unidades reales** (`/`), nunca con los IDs `ca-app-pub-3940256099942544/…` de prueba.

---

## 1.bis Países y monedas (multi-moneda)

Desde v1.1.0 la app es multi-país: el usuario elige su moneda en la pantalla principal (arriba a la derecha) y la elección se persiste en DataStore (`selected_region_code`).

| País | Moneda | Símbolo | Oficial | Paralelo |
|------|--------|---------|---------|----------|
| Bolivia | BOB | Bs | Escaneo de bcb.gob.bo (`BcbApiService`) | Binance P2P USDT/BOB |
| Perú | PEN | S/ | open.er-api.com (`ErApiService`) | Binance P2P USDT/PEN |
| Argentina | ARS | $ | open.er-api.com | Binance P2P USDT/ARS |
| Colombia | COP | $ | open.er-api.com | Binance P2P USDT/COP |
| México | MXN | $ | open.er-api.com | Binance P2P USDT/MXN |
| Brasil | BRL | R$ | open.er-api.com | Binance P2P USDT/BRL |

Para agregar un país nuevo basta una entrada en `RegionConfig.ALL` (`data/RegionCatalog.kt`): código, nombre, moneda ISO-4217, símbolo y fuente del oficial. La caché se guarda por moneda (`RateModel.currencyCode`), así que cambiar de país nunca mezcla tasas.

---

## 2. Fuentes de tasas

No hay backend propio: la app consume fuentes públicas reales y degrada con elegancia (red → caché DataStore por moneda → respaldo de referencia).

| Fuente | Servicio | Qué aporta |
|--------|----------|------------|
| bcb.gob.bo | `BcbApiService` (OkHttp, escaneo del HTML) | Oficial Bolivia con fecha de vigencia |
| Binance P2P | `BinanceP2pApiService` (endpoint público del buscador) | Paralelo: promedio de las 5 mejores ofertas por moneda |
| open.er-api.com | `ErApiService` (gratuita, sin API key) | Oficial de referencia para PE/AR/CO/MX/BR |

Si una fuente cambia su formato, solo hay que ajustar su parser (están aislados y cubiertos por tests unitarios sin red).

---

## 3. Firma del release

El proyecto **ya genera el release firmado e instalable**: `./gradlew :app:assembleRelease` produce `app/build/outputs/apk/release/app-release.apk`, firmado con el keystore incluido para desarrollo local.

### 3.1 Keystore actual (creado en este proyecto)

| Dato | Valor |
|------|-------|
| Ruta | `keystore/dolarparalelo-release.keystore` |
| Alias | `dolarparalelo` |
| Store/Key password | `DolarParaleloBO2026` |
| Validez | 9 125 días (~25 años) |
| CN | `CN=Dolar Paralelo Bolivia, O=IndieApps, L=La Paz, C=BO` |

La configuración vive en `app/build.gradle.kts` → `signingConfigs.release`.

### 3.2 Keystore propio para producción

```bash
keytool -genkeypair -v -keystore keystore/mi-release.keystore -alias mialias \
  -keyalg RSA -keysize 2048 -validity 9125
```

Después actualiza `storeFile`, `keyAlias` y contraseñas en el `signingConfigs` (mejor aún: muévelas a `gradle.properties` local, fuera del repo):

```kotlin
signingConfigs {
    create("release") {
        storeFile = rootProject.file(providers.gradleProperty("STORE_FILE").get())
        storePassword = providers.gradleProperty("STORE_PASSWORD").get()
        keyAlias = providers.gradleProperty("KEY_ALIAS").get()
        keyPassword = providers.gradleProperty("KEY_PASSWORD").get()
    }
}
```

```bash
./gradlew :app:assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

> 🔐 Nunca subas el keystore de producción ni las contraseñas al repositorio público. Para Play Store usa preferentemente **Android App Bundle** (`./gradlew :app:bundleRelease`) y *Play App Signing*. Si pierdes el keystore, no podrás actualizar la app (por eso Play App Signing es lo recomendado).

---

## 4. Versionado para publicación

En `app/build.gradle.kts` → `defaultConfig`:

```kotlin
versionCode = 2       // incrementar en cada release a Play Store
versionName = "1.1"   // visible para el usuario
```

---

## 5. Puntos de extensión (roadmap natural)

| Mejora | Dónde empezarla |
|--------|-----------------|
| Gráfico del histórico de brecha | `history_json` ya guarda 30 snapshots (`ExchangeHistoryEntity`); pintarlos en una pantalla nueva |
| Notificaciones de cambio de tasa | `WorkManager` + `ExchangeRateRepository.refreshRates(region)` |
| Widget de tasa en el home | `RateModel.parallelAverage` + Glance |
| Base de datos real (Room) | Reemplazar `ExchangeHistoryEntity`-en-DataStore por Room cuando el histórico crezca |
| Tasas de varios proveedores | Agregar servicios en `data/` y promediar en el repositorio |

---

## 6. Checklist pre-publicación

- [x] Sin anuncios de prueba (AdMob eliminado por completo en v1.1.0)
- [x] Fuentes públicas de tasas (BCB + Binance P2P + open.er-api.com)
- [x] `targetSdk` 36 (requisito vigente de Play)
- [x] Keystore + firma del release
- [x] Probar el APK release en un dispositivo físico
- [x] Incrementar `versionCode`

⬅️ Volver a [🏗️ Arquitectura](guia-arquitectura.md) · [🇧🇴 Inicio](/)
