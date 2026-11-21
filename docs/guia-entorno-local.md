# 🚀 Guía de entorno local

Cómo levantar, compilar y ejecutar **Dólar Paralelo Bolivia** en tu máquina local, ya sea con Android Studio o solo con la línea de comandos.

---

## 1. Requisitos previos

| Herramienta | Versión mínima | Verificación |
|-------------|----------------|--------------|
| **JDK** (Java) | 17 | `java -version` |
| **Android SDK** | Platform **34** + Build-Tools 34+ | `ls $HOME/Android/Sdk/platforms` |
| **Android Studio** (opcional) | Ladybug o superior | — |
| **adb** (platform-tools) | reciente | `adb version` |
| Disco / RAM | ~6 GB libres / 8 GB RAM recomendados | — |

> El proyecto incluye el **Gradle Wrapper** (Gradle 9.5), así que **no necesitas instalar Gradle**. El daemon usa internamente un toolchain JDK 25 que Gradle **descarga automáticamente** vía [Foojay Resolver](https://github.com/gradle/foojay-toolchains) si no está en tu máquina — solo necesitas JDK 17+ en el sistema y conexión a internet la primera vez.

### SDK de Android sin Android Studio

Si no tienes Android Studio, instala el SDK con `sdkmanager` (command-line tools):

```bash
sdkmanager "platform-tools" "platforms;android-34" "build-tools;34.0.0"
sdkmanager --licenses   # acepta las licencias
```

---

## 2. Preparar el proyecto

```bash
cd DolarParalelo
```

Crea (o verifica) el archivo **`local.properties`** en la raíz con la ruta de tu SDK. Gradle lo genera solo si abres el proyecto desde Android Studio; a mano sería:

```properties
# Linux / macOS
sdk.dir=/home/TU_USUARIO/Android/Sdk

# Windows (doble backslash)
sdk.dir=C:\\Users\\TU_USUARIO\\AppData\\Local\\Android\\Sdk
```

> ⚠️ `local.properties` **no se sube al control de versiones** (está en `.gitignore`) porque cada máquina tiene su propia ruta.

---

## 3. Compilar

### Opción A · Línea de comandos (Gradle Wrapper)

```bash
# APK de depuración (verificado: BUILD SUCCESSFUL)
./gradlew :app:assembleDebug

# APK de release SIN firmar (para firmar, ver Guía de configuración)
./gradlew :app:assembleRelease

# Compilar todo (debug + androidTest + release)
./gradlew :app:build
```

Salidas generadas:

| Variante | Ruta del APK |
|----------|--------------|
| Debug | `app/build/outputs/apk/debug/app-debug.apk` |
| **Release firmado** ✅ | `app/build/outputs/apk/release/app-release.apk` |

> Ambos APK son **instalables directamente** en cualquier celular con Android 7.0+ (el release ya sale firmado con el keystore del proyecto; ver [Guía de configuración](guia-configuracion.md#firma-del-release)).

La primera compilación descarga dependencias (Compose, OkHttp, Gson…) y puede tardar **3–10 minutos** según tu conexión. Las siguientes son incrementales (segundos).

### Opción B · Android Studio

1. `File ▸ Open…` y selecciona la carpeta **`DolarParalelo`** (la raíz, no `app`).
2. Espera a que finalice el **Gradle Sync** (esquina inferior).
3. `Build ▸ Build App(s)` o directamente **Run ▶** con un emulador/dispositivo conectado.

Android Studio configura `local.properties` y gestiona el SDK por ti.

---

## 4. Ejecutar en un dispositivo

### Emulador

```bash
# Lista system images disponibles / crea un AVD
avdmanager create avd -n test34 -k "system-images;android-34;google_apis;x86_64"
emulator -avd test34

# Con la app ya compilada
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

O desde Android Studio: **Device Manager ▸ Create Device** (recomendado: Pixel 7, API 34) y **Run ▶**.

### Dispositivo físico

1. Activa **Opciones de desarrollador** y **Depuración USB**.
2. Conecta por USB y acepta el diálogo de confianza.
3. Verifica con `adb devices` y luego:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.indieapps.boliviadolar.calculadora/.MainActivity
```

> 🌐 La app funciona sin internet (caché de DataStore + tasas de respaldo), pero el **refresh de cotizaciones** requiere conexión.

---

## 5. Pruebas

```bash
# Pruebas unitarias (JVM) — lógica de negocio: brecha, promedio ponderado, fórmula de reposición
./gradlew :app:testDebugUnitTest

# Compilar (no ejecutar) las pruebas instrumentadas
./gradlew :app:assembleDebugAndroidTest

# Ejecutar pruebas instrumentadas (requiere emulador o dispositivo conectido)
./gradlew :app:connectedDebugAndroidTest
```

Reporte HTML de las unit tests: `app/build/reports/tests/testDebugUnitTest/index.html`

Las 5 pruebas unitarias incluidas validan contra el JSON de ejemplo de la especificación:

- Brecha cambiaria ≈ **87.07%** con las tasas de referencia.
- Promedio paralelo ponderado = **13.02** (60% USDT P2P + 40% calle).
- Fórmula de reposición: `100 USD × 13.05 × 1.015 ÷ 0.75 = 1 766.10 BOB`.
- Entradas inválidas (tasa ≤ 0, margen ≥ 100%, negativos) → `null`.

---

## 6. Solución de problemas frecuentes

| Síntoma | Causa / Solución |
|---------|------------------|
| **«No se puede instalar el paquete» / «paquete no válido»** | 1) Estabas instalando un APK **sin firmar** (ya resuelto: usa `app-release.apk`, que sale firmado). 2) Play Protect lo bloquea → *Más detalles ▸ Instalar de todas formas*. 3) El celular es Android 6 o menor (la app exige Android 7 / API 24). |
| `SDK location not found` | Falta `local.properties` o `sdk.dir` apunta a una ruta inexistente. |
| `Failed to install the following Android SDK licenses` | Ejecuta `sdkmanager --licenses` y acepta. |
| `Unsupported class file major version` / errores de JVM | Verifica `java -version` ≥ 17. Puedes fijar el JDK con `org.gradle.java.home=/ruta/al/jdk` en `gradle.properties`. |
| El daemon intenta descargar un JDK 25 | Es el comportamiento esperado (foojay). Si estás detrás de un proxy, configura `systemProp.https.proxyHost/Port` en `gradle.properties`. |
| `requires … compile against version 37.1 or later` | Algún BOM/dependencia exige la plataforma 37.1 (no instalada). Quédate en Compose BOM 2026.09.00 o instala `platforms;android-37.1`. |
| `Unable to strip the following libraries… libdatastore_shared_counter.so` | **Solo una advertencia**, no rompe el build. |
| La app arranca con "Tasas de referencia (sin conexión)" | Correcto si no hay backend: el repositorio cae a caché/valores por defecto. Ver [Guía de configuración](guia-configuracion.md#endpoint-de-la-api). |
| Build lento / sin memoria | Ajusta `org.gradle.jvmargs=-Xmx4096m` en `gradle.properties`. |
| Cambios de configuración no se aplican | El proyecto usa *configuration cache*; si algo queda raro: `./gradlew --stop && rm -rf .gradle/configuration-cache`. |

---

## 7. Referencia rápida de comandos

```bash
./gradlew :app:assembleDebug          # APK debug
./gradlew :app:assembleRelease        # APK release sin firmar
./gradlew :app:testDebugUnitTest      # pruebas unitarias
./gradlew :app:connectedDebugAndroidTest  # pruebas en dispositivo/emulador
./gradlew clean                       # limpiar artefactos
./gradlew --stop                      # detener daemons
adb install -r app/build/outputs/apk/debug/app-debug.apk   # instalar
adb logcat --pid=$(adb shell pidof -s com.indieapps.boliviadolar.calculadora)  # logs en vivo
```

➡️ Siguiente: [🏗️ Guía de arquitectura — cómo funciona por dentro](guia-arquitectura.md)
