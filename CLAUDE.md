# Paper Cliff

App Android de fondos de pantalla que cambian solos. Se hace en Kotlin con Jetpack Compose, y el motor es un fondo animado (`WallpaperService`).

## Cómo trabajar con el usuario

- Responde siempre en español.
- Sé breve y céntrate en resultados. Para decidir, ofrece 2 o 3 opciones concretas con tu recomendación.
- Antes de pruebas que gasten cuota de servicios de pago, di cuántas peticiones vas a hacer y a qué servicio.
- Haz commit o push solo cuando el usuario lo pida.

## Estado (27/11/2026)

- Diseño escrito y revisado, **pendiente de aprobación**: `docs/superpowers/specs/2026-11-27-paper-cliff-design.md`. La §11 recoge las decisiones de Claude que el usuario debe revisar.
- Decisiones, hallazgos con sus fuentes y cómo retomar: `docs/TRASPASO.md`.
- Prototipo de referencia: `design/Paper Cliff.dc.html` (la lógica y los textos están en `renderVals()`).
- Todavía no hay código.

## Siguiente paso

1. Que el usuario apruebe el diseño.
2. Hacer el plan de trabajo con `superpowers:writing-plans`.
3. Fase 0: prueba desechable en el POCO X7 Pro del usuario (HyperOS 3), conectado por USB.

## Ya decidido (no volver a plantearlo)

- No usar las API de Pexels, Unsplash ni Pixabay: sus normas prohíben las apps de fondos. Explorar usa un catálogo propio de imágenes libres.
- Sin IA y sin «Profundidad».
- No se publica en Google Play por ahora, así que la app tiene acceso completo a la galería, como en el prototipo.
- Los teléfonos sin soporte de fondos animados quedan fuera.
- Nunca subir claves de firma (`*.jks`, `*.keystore`, `firma.properties`) ni `local.properties`.
