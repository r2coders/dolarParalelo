# Kit Play Store — Dólar Paralelo

Todo lo necesario para publicar en Google Play. Generado: 20-nov-2026 · App v1.1.1 (versionCode 3).

| Qué | Archivo |
|---|---|
| 📝 Textos de la ficha (nombre, descripciones) | [ficha-listing.md](ficha-listing.md) |
| 🔒 Política de privacidad (hostear y pegar URL) | [politica-privacidad.md](politica-privacidad.md) |
| 🌐 Página lista para GitHub Pages | [../../web/index.html](../../web/index.html) |
| ✅ Respuestas de formularios (Data safety, IARC, etc.) | [respuestas-play-console.md](respuestas-play-console.md) |
| 🖼️ Icono 512×512 | [img/icono-512.png](img/icono-512.png) |
| 🖼️ Gráfico destacado 1024×500 | [img/grafico-destacado-1024x500.png](img/grafico-destacado-1024x500.png) |
| 📱 Capturas 1080×1920 (5) | [img/capturas/](img/capturas/) |
| 🔁 Script para regenerar imágenes | [generar-assets.py](generar-assets.py) |

**AAB a subir:** `app/build/outputs/bundle/release/app-release.aab` (regenerar con `./gradlew bundleRelease`).

## Orden sugerido en Play Console
1. Crear app → nombre, idioma es-419, app/pago: gratis.
2. Ficha de Play Store → pegar textos y subir imágenes (mín. 2 capturas).
3. App content → política de privacidad (URL), Data safety, clasificación, público objetivo, app access, anuncios = sin anuncios.
4. Producción → subir `.aab` + notas de versión.
5. Enviar a revisión.
