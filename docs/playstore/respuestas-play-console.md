# Respuestas exactas para los formularios de Play Console

## 1. Clasificación y etiquetas
- **Categoría:** Finanzas
- **Etiquetas (máx. 5):** Finanzas · Divisas · Dólar · Economía · Herramientas
- **App gratuita, sin compras, sin anuncios.**

## 2. Seguridad de los datos (Data safety) — ruta: App content → Data safety
| Pregunta | Respuesta |
|---|---|
| ¿Recopila alguno de tus datos? | **No** (seleccionar "No" en todas las secciones) |
| ¿Comparte datos con terceros? | **No** |
| ¿Se cifran los datos en tránsito? | **Sí** (la app solo usa HTTPS) |
| ¿Se puede solicitar la eliminación de datos? | No aplica (no se recopilan datos) |

Resultado esperado: el listado mostrará **"Esta app no recopila datos"** ✅ (coincide con `politica-privacidad.md`).

## 3. Clasificación de contenido (IARC) — ruta: App content → Clasificación de contenido
Responder a todo el cuestionario:
| Pregunta | Respuesta |
|---|---|
| ¿Contiene violencia/drogas/blasfemia/contenido sexual? | **No** a todo |
| ¿Aparecen apuestas con dinero real o simuladas? | **No** |
| ¿Comparte información del usuario? | **No** |
| ¿Muestra contenido generado por usuarios sin filtro? | **No** |
| ¿La app comparte información personal con terceros? | **No** |

Resultado esperado: **Todos los públicos (E / 3+)**.

## 4. Público objetivo — ruta: App content → Público objetivo
- Grupos de edad: **13–17, 18–24, 25–34, 35–44, 45–54, 55+** (o dejar solo 18+)
- ¿Dirigida exclusivamente a niños? **No**
- ¿Atrae involuntariamente a niños? **No**

## 5. Acceso a la app — ruta: App content → App access
- **Toda la funcionalidad está disponible sin restricciones** (no hay login ni contenido bloqueado).

## 6. Anuncios — ruta: App content → Anuncios
- **La app NO contiene anuncios** ✅

## 7. Selección de países y precio
- Distribución: **Todos los países** (o priorizar: Bolivia, Perú, Argentina, Colombia, México, Brasil, Chile, Ecuador, Uruguay, Paraguay, Estados Unidos, España).
- Precio: **Gratis.**

## 8. Subir el app bundle
1. Producción → **Crear versión nueva** → subir `app/build/outputs/bundle/release/app-release.aab` (v1.1.1, versionCode 3).
2. Notas de la versión ( release notes ), máx. 500:
```
🌍 ¡Ahora internacional! La moneda se configura según tu país: Bolivia (Bs), Perú (S/), Argentina, Colombia, México y Brasil.
🧮 Calculadora mejorada: la tasa paralela se rellena sola y el resultado se actualiza al instante.
📲 Compartir por WhatsApp corregido.
🚫 Sin anuncios y sin recopilación de datos.
```
3. Al pedirlo Play App Signing: **Aceptar** (Google custodia la clave final).
4. Revisión: normalmente 1–7 días para cuentas nuevas de desarrollador.

## Checklist final antes de "Enviar para revisión"
- [ ] Ficha completa: textos de `ficha-listing.md`
- [ ] Icono 512 + gráfico destacado + 5 capturas subidas (carpeta `img/`)
- [ ] URL pública de la política de privacidad (hostear `politica-privacidad.md`)
- [ ] Data safety, clasificación de contenido, público objetivo y app access completados
- [ ] Correo de contacto visible
- [ ] AAB v1.1.1 subido
