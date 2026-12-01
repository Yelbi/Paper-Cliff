# Informe Tarea 3 — Prototipo de referencia, capturas y comparador

Estado: DONE (con concerns menores). Commit: a0614b9 (rama fase1-nucleo, sin push).

## Ediciones del prototipo (design/fase1-referencia.dc.html; el original no se tocó)
- (a) Permisos: `permReq` «Segundo plano» -> «Fondo animado» (mismo texto), botón «Activar» (en `prow`, solo para `bg`; concedido = «Listo»); fila «Ubicación aproximada» quitada de `permOpt`.
- (b) `startOpts` solo con «Con mis fotos».
- (c) Inicio: sección «Hoy» entera (franjas del día) eliminada; tarjeta de batería «Hoy, ≈ 0,6 % de batería · ahorro inteligente activo».
- (d) Crear paso 1: `cShowSrc: false` (selector Mis fotos/Galería/Videos oculto).
- (e) Crear paso 3: fila «Profundidad en el bloqueo» eliminada.
- (f) Vista previa: `pvTools` sin Profundidad; `pvDepthOn: false`; `pvTool` por defecto «Filtros» (estado inicial y `openPreview`); `pvDepth: false`.
- (g) Ajustes: quitadas «Videos en pausa…», «Calidad de video», «Descargar solo con Wi-Fi» (borde inferior pasado a la última fila); «≈ 0,6 %» (con `nowrap`, si no se partía en dos líneas); sección «Pantalla de bloqueo» antes de «Apariencia» (selector Automática/Animada/Foto fija, nuevo estado `lockMode`, texto «Paper Cliff elige según tu teléfono»); Permisos = Fotos y videos / Fondo animado (Activo) / Notificaciones; fila «Créditos y licencias» con `chevron_right` antes del pie.
- (h) `VIDEO = []`.

## Capturas (tools/referencia/capturas.mjs -> design/referencia/capturas/)
24 PNG, todos 824x1784: {bienvenida, permisos, primer-paso, inicio-bloqueo, inicio-inicio, crear-1, crear-2, crear-3, vista-previa-bloqueo, vista-previa-inicio, aplicar, ajustes} x {claro, oscuro}.
Revisados con Read: inicio-bloqueo-claro (07:42, sin «Hoy», pantalla correcta), ajustes-oscuro y ajustes-claro («≈ 0,6 %» en una línea, sin Videos/Calidad/Wi-Fi), vista-previa-bloqueo-claro (Encuadre/Filtros/Desenfoque, Filtros activo, sin Profundidad), permisos-claro (Fondo animado/Activar, solo Notificaciones opcional, «Faltan 2 obligatorios»).

Desviaciones del método sugerido (necesarias):
1. El prototipo se carga con `fetch(location.href)`, que no funciona con `file://`: el script levanta un servidor HTTP local (node:http, puerto efímero) sobre `design/`.
2. `clock.install` + `pauseAt` antes de navegar deja colgado el runtime (`support.js` usa setTimeout para arrancar). Solución: `clock.install` + `setFixedTime(9:41)` tras montar, y un `addInitScript` que anula el único `setInterval(…, 250)` (el tick del componente), con lo que la cuenta atrás queda en 07:42 y el carrusel de bienvenida/IA no se mueven. Las transiciones CSS se esperan 1,6 s (no dependen del reloj simulado).
3. Se pulsa «Permitir», «Permitir todo», «Activar», «Permitir» (diálogo) y «Continuar» para llegar a primer-paso; `permisos` se captura antes con nada concedido.

## Pruebas (TDD)
- RED: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.testing.ReferenceCompareTest"` -> BUILD FAILED en `compileDebugUnitTestKotlin` (ReferenceCompare no existe). Log: t3-red.log.
- GREEN: mismo comando -> BUILD SUCCESSFUL, 6 pruebas, 0 fallos (las 4 del brief + `ignoredBands_areNotCounted` + `assertMatches_failsAndWritesDiff`). `onePixelShift_isTolerated` real: línea de 1 px en x=50 vs x=51 -> 0.0. Log: t3-green.log.
- Suite completa `:app:testDebugUnitTest`: BUILD SUCCESSFUL (t3-full.log).

## Comparador
`diffRatio` es simétrico (un píxel sobrante o faltante cuenta); el denominador son los píxeles de las franjas no ignoradas. `assertMatches` escribe el PNG de diferencias (referencia aclarada + magenta) siempre, y lanza AssertionError «<archivo>: <ratio> > <max>».

## Autorevisión / concerns
- La captura de `ajustes` solo cubre la parte superior del scroll: «Pantalla de bloqueo», «Permisos» y «Créditos» no salen en el PNG. Si las Tareas 14–18 quieren comparar esas secciones habrá que añadir capturas con scroll (no pedido en el brief).
- Los textos laterales del prototipo (notas de diseño, índice con «Explorar», «Horario», «Editor de video») no se tocaron; solo cambió lo del teléfono. Las notas aún mencionan videos/Profundidad, pero no entran en la captura.
- Los PNG pesan ~0,7 MB cada uno (~17 MB en total en el repo).
- Git avisa de LF->CRLF en el commit (autocrlf), sin efecto en el contenido.

---
## Ronda de arreglos 1 (I1 e I2)

Cambios:
- I2: solo dos textos en `design/fase1-referencia.dc.html`: bienvenida «Rota tus fotos en la pantalla de bloqueo y de inicio. Tú eliges el ritmo.» y subtítulo de Crear paso 1 (carrusel nuevo) «Fotos de tus álbumes. El orden en que las tocas es el orden del carrusel.».
- I1: `capturas.mjs`: tras esperar imágenes y transiciones, `listo(nombre)` lanza `[estado-esquema] imagen(es) sin cargar: <src>` si alguna `<img>` del teléfono tiene `naturalWidth === 0`; al final se comprueba que se escribieron exactamente 24 PNG distintos (error si no); navegador y servidor local se cierran en `finally`.

Comandos y salida:
- `cd tools/referencia && node capturas.mjs`: 24 líneas `<estado>-<claro|oscuro>.png` y al final `OK: 24 PNG en ...\design\referencia\capturas` (sin errores de imágenes rotas; la comprobación pasó en los 24 estados).
- `ls design/referencia/capturas | wc -l` -> 24.
- `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.testing.ReferenceCompareTest"` -> BUILD SUCCESSFUL, tests="6" failures="0".

PNG revisados: bienvenida-claro muestra el nuevo párrafo (solo fotos, bloqueo e inicio); crear-1-claro muestra «Fotos de tus álbumes. El orden en que las tocas es el orden del carrusel.», sin selector de fuente.
