# Paper Cliff

App Android de fondos de pantalla que cambian solos. Se hace en Kotlin con Jetpack Compose, y el motor es un fondo animado (`WallpaperService`).

## Cómo trabajar con el usuario

- Responde siempre en español.
- Sé breve y céntrate en resultados. Para decidir, ofrece 2 o 3 opciones concretas con tu recomendación.
- Antes de pruebas que gasten cuota de servicios de pago, di cuántas peticiones vas a hacer y a qué servicio.
- Los planes marcan un commit local por tarea. Push y merge, solo cuando el usuario lo pida.

## Estado (30/11/2026)

- Diseño **aprobado** por el usuario, con las 14 decisiones de su §11: `docs/superpowers/specs/2026-11-27-paper-cliff-design.md`.
- Planes escritos, pendientes de que el usuario los revise y elija cómo ejecutarlos:
  - `docs/superpowers/plans/2026-11-30-fase0-sonda.md`: prueba desechable en el teléfono.
  - `docs/superpowers/plans/2026-11-30-fase1-nucleo.md`: la app con tus fotos, en 20 tareas.
- Decisiones, hallazgos con sus fuentes y cómo retomar: `docs/TRASPASO.md`.
- Prototipo de referencia: `design/Paper Cliff.dc.html` (la lógica y los textos están en `renderVals()`).
- Todavía no hay código.

## Siguiente paso

Forma de ejecutar elegida por el usuario: la Fase 0 en la misma sesión (`superpowers:executing-plans`), la Fase 1 por subagentes (`superpowers:subagent-driven-development`).

1. **Fase 0, en la rama `fase0-sonda`.**
   - Tareas 1 y 2 hechas (la Sonda está en `spikes/sonda/`).
   - Tarea 3 a medias: la sesión en el POCO del 30/11 ya está en `docs/superpowers/fase0-resultados.md`. Faltan las preguntas 5, 6 y 8, que salen de la noche del 30/11 al 1/12:
     - leer el registro con `adb exec-out run-as com.papercliff.sonda cat files/sonda.log`;
     - leer `adb shell dumpsys batterystats` del uid 10441, reiniciado el 30/11 a las 10:17;
     - calcular `k` y `p`, escribir las conclusiones y hacer commit.
2. Antes de la Fase 1, aplicar a su plan los hallazgos de la Fase 0 (sección «Hallazgos que afectan a la Fase 1» de los resultados).
3. Fase 1.

## Ya decidido (no volver a plantearlo)

- No usar las API de Pexels, Unsplash ni Pixabay: sus normas prohíben las apps de fondos. Explorar usa un catálogo propio de imágenes libres.
- Sin IA y sin «Profundidad».
- No se publica en Google Play por ahora, así que la app tiene acceso completo a la galería, como en el prototipo.
- Los teléfonos sin soporte de fondos animados quedan fuera.
- Nunca subir claves de firma (`*.jks`, `*.keystore`, `firma.properties`) ni `local.properties`.
