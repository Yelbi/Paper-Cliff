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
- **Fase 0** (rama `fase0-sonda`): tareas 1 y 2 hechas (la Sonda está en `spikes/sonda/`). Tarea 3 a medias: faltan las preguntas 5, 6 y 8 en `docs/superpowers/fase0-resultados.md`.
- **Fase 1** (rama `fase1-nucleo`, sale de `fase0-sonda`): tareas 1 a 10 hechas y revisadas (70 pruebas JVM y 11 instrumentadas en verde en la laptop de trabajo). La Tarea 11 solo tiene `FakeClock` (commit `859662a`).
- Registro de ejecución de la Fase 1 (rulings, minors diferidos y notas para las tareas siguientes): `.superpowers/sdd/2026-11-30-fase1-nucleo/`, sobre todo `progress.md`, `task-11-resoluciones.md` y `task-12-notas.md`. Git lo ignora: solo existe en las copias de la carpeta.
- Decisiones, hallazgos con sus fuentes y cómo retomar: `docs/TRASPASO.md`.
- Prototipo de referencia: `design/Paper Cliff.dc.html` (la lógica y los textos están en `renderVals()`).

## Siguiente paso

Forma de ejecutar elegida por el usuario: la Fase 0 en la misma sesión, la Fase 1 por subagentes (`superpowers:subagent-driven-development`).

1. **Cerrar la Fase 0** con el POCO conectado (la noche del 30/11 al 1/12):
   - leer el registro con `adb exec-out run-as com.papercliff.sonda cat files/sonda.log`;
   - leer `adb shell dumpsys batterystats` del uid 10441. Se reinició el 30/11 a las 10:17; si el volcado muestra otro «Start clock time», vale ese periodo;
   - calcular `k` y `p` (§8), escribir las conclusiones y hacer commit. Llevar `k` y `p` también a la rama `fase1-nucleo`: la Tarea 18 usa valores provisionales hasta tenerlos.
2. **Fase 1:** seguir por la Tarea 11 (`task-11-brief.md` y `task-11-resoluciones.md`) y después la 12 (`task-12-brief.md` y `task-12-notas.md`).

## Ya decidido (no volver a plantearlo)

- No usar las API de Pexels, Unsplash ni Pixabay: sus normas prohíben las apps de fondos. Explorar usa un catálogo propio de imágenes libres.
- Sin IA y sin «Profundidad».
- No se publica en Google Play por ahora, así que la app tiene acceso completo a la galería, como en el prototipo.
- Los teléfonos sin soporte de fondos animados quedan fuera.
- Nunca subir claves de firma (`*.jks`, `*.keystore`, `firma.properties`) ni `local.properties`.
