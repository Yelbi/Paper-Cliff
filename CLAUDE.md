# Paper Cliff

App Android de fondos de pantalla que cambian solos. Se hace en Kotlin con Jetpack Compose, y el motor es un fondo animado (`WallpaperService`).

## Cómo trabajar con el usuario

- Responde siempre en español.
- Sé breve y céntrate en resultados. Para decidir, ofrece 2 o 3 opciones concretas con tu recomendación.
- Antes de pruebas que gasten cuota de servicios de pago, di cuántas peticiones vas a hacer y a qué servicio.
- Los planes marcan un commit local por tarea. Push y merge, solo cuando el usuario lo pida.

## Estado (30/11/2026, noche)

- Diseño **aprobado** por el usuario, con las 14 decisiones de su §11: `docs/superpowers/specs/2026-11-27-paper-cliff-design.md`.
- Planes:
  - `docs/superpowers/plans/2026-11-30-fase0-sonda.md`: prueba desechable en el teléfono.
  - `docs/superpowers/plans/2026-11-30-fase1-nucleo.md`: la app con tus fotos, en 20 tareas. Ya incorpora los hallazgos de la Fase 0.
- **Fase 0** (rama `fase0-sonda`; sus resultados se guardan ya en `fase1-nucleo`): tareas 1 y 2 hechas (la Sonda está en `spikes/sonda/`). Tarea 3: el día de uso del 30/11 ya está en `docs/superpowers/fase0-resultados.md`, con la pregunta 6 respondida y `k` y `p` en la §8. Falta la noche para las preguntas 5 y 8: la Sonda se volvió a poner de fondo el 30/11 a las 20:00.
- **Fase 1** (rama `fase1-nucleo`, sale de `fase0-sonda`): tareas 1 a 10 hechas y revisadas (70 pruebas JVM y 11 instrumentadas en verde en la laptop de trabajo). La Tarea 11 solo tiene `FakeClock` (commit `859662a`).
- Registro de ejecución de la Fase 1 (rulings, minors diferidos y notas para las tareas siguientes): `.superpowers/sdd/2026-11-30-fase1-nucleo/`, sobre todo `progress.md`, `task-11-resoluciones.md` y `task-12-notas.md`. Git lo ignora: solo existe en las copias de la carpeta.
- Decisiones, hallazgos con sus fuentes y cómo retomar: `docs/TRASPASO.md`.
- Prototipo de referencia: `design/Paper Cliff.dc.html` (la lógica y los textos están en `renderVals()`).

## Siguiente paso

Forma de ejecutar elegida por el usuario: la Fase 0 en la misma sesión, la Fase 1 por subagentes (`superpowers:subagent-driven-development`).

1. **Cerrar la Fase 0** la mañana del 1/12, con el POCO conectado:
   - leer el registro con `adb exec-out run-as com.papercliff.sonda cat files/sonda.log`, y `adb shell dumpsys batterystats` y `dumpsys batterystats --usage` del uid 10441 (`u0a441`);
   - la noche es la diferencia con las instantáneas del 30/11 a las 19:57 en `spikes/sonda/.tmp/`, salvo que «Start clock time» muestre otro reinicio;
   - completar las preguntas 5 (horas seguidas con la pantalla apagada y `POWER_CONNECTED`) y 8, y hacer commit en `fase1-nucleo`, que ya contiene `fase0-sonda`.
2. **Fase 1:** seguir por la Tarea 11 (`task-11-brief.md` y `task-11-resoluciones.md`) y después la 12 (`task-12-brief.md` y `task-12-notas.md`).

## Ya decidido (no volver a plantearlo)

- No usar las API de Pexels, Unsplash ni Pixabay: sus normas prohíben las apps de fondos. Explorar usa un catálogo propio de imágenes libres.
- Sin IA y sin «Profundidad».
- No se publica en Google Play por ahora, así que la app tiene acceso completo a la galería, como en el prototipo.
- Los teléfonos sin soporte de fondos animados quedan fuera.
- Nunca subir claves de firma (`*.jks`, `*.keystore`, `firma.properties`) ni `local.properties`.
