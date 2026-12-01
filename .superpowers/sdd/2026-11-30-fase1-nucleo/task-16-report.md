# Tarea 16 - informe

## Implementado
CreateViewModel (+ CreateUi, `done`, `toasts`, `partialNotice`, `homeCover`), CreateScreen/CreateRoute (barra superior con cerrar y eliminar, progreso, pie, diálogo de eliminar), Step1Photos (LazyVerticalGrid como contenedor de scroll), Step2Rhythm, Step3Target. Ruta en PaperCliffRoot (toasts a 112 dp con Crear). Cambios menores en PcChip (param `height`, 38 en intervalos) y OnbTitle (param `size`).

## Pruebas
- 9 VM + 6 capturas en verde; suite JVM completa: 165 pruebas, 0 fallos.
- Diff aproximado (píxeles magenta): crear-1 claro 2,5 %, oscuro 2,5 %; crear-2 1,5 %/1,6 %; crear-3 1,7 %/1,8 % (umbral 4 %).
- RED: `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.ui.create.*"` -> `Unresolved reference 'CreateViewModel'` (no compila, esperado). GREEN: mismo comando, 15 superadas.

## Interpretaciones
- Al editar, `assign` solo se llama si el usuario cambia el destino (reasignar con SOLO_INICIO/SOLO_BLOQUEO congelaría la otra pantalla). Destino inicial al editar: ambas->BOTH, solo inicio->HOME_ONLY, resto->DISTINCT.
- Carruseles de álbum guardan también `items` = selección (Inicio cuenta con `items.size`).
- «El inicio sigue con «X»»: X es el carrusel de Inicio (null si es el que se edita o no hay) y entonces se usa «El inicio no cambia». Miniatura: `homeCover` (VM, no en CreateUi).
- Al editar se ocultan álbumes e interruptor «todo el álbum» (como el prototipo).
- Clave del VM: UUID con rememberSaveable por entrada; los VM viejos quedan en la actividad hasta que se destruya.
- Texto nuevo ««X» eliminado» (toast al eliminar) y plurales de «seleccionado(s)».
- Tras terminar: `nav.tab(Home)` (como el prototipo).
- Aviso de acceso parcial: cuadro surf2 con texto (sin diseño en el prototipo).

## Ronda de arreglos 1
- I1: al editar, `target = c.target` (el guardado); `assign` solo si cambia. Nueva prueba `edit_keepsSavedTarget_andDoesNotReassign` (LOCK_ONLY se muestra y guardar no reasigna: LOCK sigue en None).
- I2: PcChip envuelve el chip (36/38 dibujados) en un Box `heightIn(min = 48.dp)` con el `selectable`. Compensación: Step1 (sub->chips 16->10, switch top 6->0), Step2 (FlowRow top 20->15, filas -2 dp, y -5 dp de alto de la columna).
- Comando: `./gradlew :app:testDebugUnitTest --offline` -> 166 pruebas, 0 fallos (incluye Home y Onboarding).
- Diff: crear-1 2,5 %/2,5 %; crear-2 1,5 %/1,6 %; crear-3 1,7 %/1,8 %; inicio 0,4-0,6 %; bienvenida 1,2 %; permisos 2,8 %; primer-paso 0,9 %.
