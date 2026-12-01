# SDD ledger — plan: docs/superpowers/plans/2026-11-30-fase1-nucleo.md

Spec: docs/superpowers/specs/2026-11-27-paper-cliff-design.md (aprobado 30/11/2026). Rama: fase1-nucleo (sale de fase0-sonda; plan actualizado con la Fase 0 en ee26eed). Forma de ejecutar elegida por el usuario: subagentes.

## Pre-flight (pares que comparten archivo o interfaz)
| Productor → consumidor | Qué | Resultado |
|---|---|---|
| T1 → T8, T9, T12, T13 | AppGraph / MainActivity | OK (cada tarea añade lo suyo) |
| T2 → T8, T13–T18 | ThemeMode, PcColors, PaperCliffTheme, PcIcon, MonoLabel | OK (T2 va antes) |
| T3 → T14–T18 | ReferenceCompare + 24 capturas (bienvenida, permisos, primer-paso, inicio-bloqueo, inicio-inicio, crear-1/2/3, vista-previa-bloqueo/inicio, aplicar, ajustes) | OK, los nombres coinciden |
| T4 → T5–T19 | Modelo, formatos, TriggerKind (movido a T4) | OK |
| T5 → T8, T12, T15 | Rotation.next/current/upcoming/applyMedia/reconcile | OK |
| T6 → T10, T12, T15, T17 | FilterName.steps, applySteps, composeForCompose | OK |
| T7 → T10, T12, T17 | SrcRect, visibleSourceRect, gaussianBlur, blurSigmaPx | OK (comprobé a mano las 5 pruebas de encuadre) |
| T8 → T9 | interfaz MediaRepository (T8) e implementación (T9) | CONFLICTO: AppGraph de T8 no puede crear CarouselRepository sin MediaRepository → Ruling abajo |
| T8 → T11 | LockScreenMode | OK |
| T8 → T12, T15–T19 | repositorios, Settings, UsageDao | OK |
| T9 → T14, T16, T18 | MediaPermissions, albums/items/access | OK |
| T10 → T12, T17 | WallpaperRenderer, EglCore, RenderFrame | OK |
| T11 → T12 | EngineController, DoubleTapDetector, LockPlacement, LockMode | OK |
| T12 → T15–T19 | EngineHub, EngineStatus, StaticLockWriter, BitmapLoader | OK (T18 crea StaticLockWriter(context) directamente) |
| T13 → T14–T18 | Route, AppNavigator, componentes, LocalMediaPainter, ToastState, PaperCliffRoot | OK |
| T14 → T15, T18, T19 | LiveWallpaper; testing/ScreenshotRule (matches) | OK |
| T15 → T16–T18 | DemoState (pruebas); T18 modifica HomeViewModel | OK |
| T18, T19 → T12 | modifican PaperCliffWallpaperService | OK (después de T12) |

## Pre-flight (coherencia interna de cada tarea)
- T1 ✓ (SmokeTest ↔ Text "Paper Cliff"; T14 la ajusta). T2 ✓. T3 ✗ (prueba de relleno, ver Ruling). T4 ✓ (7). T5 ✓ (10). T6 ✓ (4). T7 ✓ (9). T8 ✓ (10). T9 ✓ (5+1). T10 ✓ (5). T11 ✓ (23+4+5 = 32). T12 ✓ (4+2). T13 ✓ (4). T14 ✓ (11; ver Ruling de imágenes). T15 ✓ (11). T16 ✓ (15). T17 ✓ (15). T18 ✓ (10). T19 ✓ (5). T20: manual, con el usuario.

## Rulings del pre-flight
- Pre: Ruling: AppGraph — T8 añade db, edits y settings; `carousels` (que necesita MediaRepository) se añade en T9 junto con `media`, como ya dice T9 — evita una dependencia hacia delante — coste si es incorrecto: ninguno.
- Pre: Ruling: T3 `onePixelShift_isTolerated` viene de relleno en el plan (assertEquals(0.0, 0.0)) — el implementador escribe la prueba real (línea negra de 1 px en x=50 frente a x=51 → diffRatio == 0.0) — coste: ninguno.
- Pre: Ruling: T14 bienvenida — el diseño pide «imágenes del catálogo», que no existe hasta la Fase 3; en la Fase 1 se usan las 5 del prototipo (1050, 1022, 1043, 1055, 1041; licencia Unsplash, uso decorativo permitido) y se sustituyen por imágenes del catálogo en la Fase 3 — coste si es incorrecto: cambiar 5 archivos.
- Pre: Ruling: las pruebas instrumentadas se lanzan con ANDROID_SERIAL=emulator-5554 — el POCO del usuario está conectado y connectedAndroidTest instalaría en él — coste: ninguno.

## Tareas
- Task 1: BASE ee26eed; implementador lanzado (sonnet).
- Task 1: implementador DONE_WITH_CONCERNS (94e4731): compileSdk 37.1 con minorApiLevel (lo permite el plan), compose rule junit4.v2, .superpowers ya ignorado (preocupación sin efecto). Revisor lanzado (sonnet).
- Task 1: review Approved (sin Critical/Important). Minors: gradlew 100644 (arreglado por el controlador: ff6cf6c, Ruling: +x en gradlew y spikes/sonda/gradlew — clones en Linux/macOS — coste: ninguno); gradle.properties con useAndroidX/nonTransitiveRClass redundantes; literal "Paper Cliff" en MainActivity (lo sustituye T13); icono sin capa monocroma (provisional).
Task 1: complete (commits ee26eed..94e4731, review clean)
- Task 2: BASE ff6cf6c; implementador lanzado (sonnet).
- Task 2: implementador DONE_WITH_CONCERNS (335ddcc): @GraphicsMode(NATIVE) necesario para medir texto/iconos en Robolectric (avisar en T13–T18); JetBrains Mono estáticas del repo oficial de JetBrains (OFL); subconjunto de Material Symbols TTF 11,6 KB.
- Task 2: review Approved, con ⚠️ resueltos por el controlador: (a) minSdk 29 ≥ 26 → FontVariation funciona, no es un hueco; (b) fontTools: las 37 ligaduras están, PERO material_symbols_rounded.ttf es estático (sin fvar, Light 300) → sin FILL 1 → HUECO REAL → fix round 1 (implementador reanudado).
- Task 2: minor (deferred): PcIcon expone el nombre de la ligadura a TalkBack (llevar a T13: semántica de iconos decorativos).
- Task 2: minor (deferred): MonoLabel sin parámetro Modifier y uppercase() con la configuración regional por defecto (llevar a T13).
- Task 2: minor (deferred): la prueba de colores no cubre las alfas oscuras ni la resolución de PaperCliffTheme.
- Task 2: minor (deferred): jetbrains_mono_medium.ttf tiene usWeightClass 436 (instancia «Medium» del repo de JetBrains); diferencia visual despreciable.
Task 2: fix round 1/5 (1 addressed, 0 open — F1 fuente rellena: segunda instancia estática FILL 1 + prueba de píxeles; commits 335ddcc..0bf2a05)
- Task 2: minor (deferred): PcIcon.kt no es UTF-8 válido (comentario «est?ticas» guardado en ANSI) — arreglar en la ola final; regla añadida a entorno.md.
- Task 2: minor (deferred): PcThemeTest calcula po/pf sin usarlos.
Task 2: complete (commits ff6cf6c..0bf2a05, review clean)
- Task 3: BASE 0bf2a05; implementador lanzado (sonnet).
- Task 3: implementador DONE (a0614b9). Preocupaciones: servidor HTTP local para el prototipo; setFixedTime + anula el setInterval (pausar colgaba); «ajustes» solo captura la parte de arriba (Pantalla de bloqueo/Permisos/Créditos no salen); capturas ≈17 MB.
- Task 3: review Needs fixes — I1 el script no falla con una imagen rota (onload=onerror) ni cuenta los 24 PNG; I2 (plan-mandated) bienvenida y crear-1 dicen «videos y colecciones».
- Task 3: Ruling (I2, plan-mandated): manda la restricción global (en la Fase 1 no aparecen videos ni colecciones) — en la referencia y luego en la app: bienvenida «Rota tus fotos en la pantalla de bloqueo y de inicio. Tú eliges el ritmo.»; crear paso 1 (nuevo) «Fotos de tus álbumes. El orden en que las tocas es el orden del carrusel.»; se restauran en las Fases 2 y 3 — coste si es incorrecto: dos textos.
- Task 3: minor (deferred): ajustes solo captura la parte alta (Pantalla de bloqueo/Permisos/Créditos sin referencia); assertMatches repite valores por defecto; sin try/finally en capturas.mjs; navegación de permisos frágil (.first/.last); PNG ≈17 MB.
Task 3: fix round 1/5 (2 addressed, 0 open — I1 capturas fallan con imagen rota + cuenta de 24; I2 textos sin videos/colecciones; commits a0614b9..147c7ab)
- Task 3: minor (deferred): cuerpo del try de capturar sin reindentar.
Task 3: complete (commits 0bf2a05..147c7ab, review clean)
- Task 4: BASE 147c7ab; implementador lanzado (sonnet).
- Task 4: implementador DONE_WITH_CONCERNS (52b5d12): 27/11/2026 es VIERNES (el prototipo dice «jueves, 27 nov», válido para 2025); usó 26/11/2026; JUnit 4 en lugar de kotlin.test; «días» plural para >1440 (extra inocuo).
- Task 4: Ruling: fechas de pruebas y del DemoState = 2025-11-27 09:41 (jueves), para reproducir literalmente «jueves, 27 nov» de las capturas de referencia — llevar a T15 (DemoState decía 2026-11-27) — coste si es incorrecto: ninguno, solo afecta a pruebas. Implementador reanudado para cambiar la prueba antes de la revisión.
- Task 4: revisión interrumpida por el límite de uso (5 h); revisor reanudado tras el «Continúa» del usuario (cuenta cambiada).
- Task 4: review Approved. Minors (deferred): intervalLabel/intervalBig descartan el resto con división entera (sin efecto con los presets); decimalEs sin pruebas de negativos/NaN; pruebas densas (forma del plan).
Task 4: complete (commits 147c7ab..8c903f5, review clean)
- Task 5: BASE 8c903f5; implementador lanzado (sonnet).
- Task 5: implementador DONE (7dac795), 10/10 RotationTest, 27 en total.
- Task 5: review Approved. Minors (deferred): cobertura fina (avoidFirst determinista, upcoming vs next en RANDOM, reconcile con el actual borrado/RANDOM, next con lista vacía); reconcile IN_ORDER con el actual borrado puede apuntar mal si se insertan nuevos antes; IN_ORDER→RANDOM mantiene el orden hasta la vuelta siguiente; toSet() dentro del filtro (O(n²)); bagFor en IN_ORDER devuelve la misma lista del llamador (alias).
Task 5: complete (commits 8c903f5..7dac795, review clean)
- Task 6: BASE 7dac795; implementador lanzado (sonnet).
- Task 6: implementador DONE (5980f32), 4/4; diferencia máxima con Chrome 0 por canal en sRGB; composeForCompose sin prueba propia.
- Task 6: review Approved. Minors (deferred): composeForCompose sin prueba; la prueba no comprueba la forma del fixture (5×12); parámetro n sin usar en filtros.mjs.
Task 6: complete (commits 7dac795..5980f32, review clean)
- Task 7: BASE 5980f32; implementador lanzado (sonnet).
- Task 7: implementador DONE (88a534d), 9/9, 40 en total; visibleSourceRect no recorta a 0..1 (con zoom >= 100 queda dentro).
- Task 7: review Approved. Minors (deferred): gaussianBlur es O(w·h·r) sin tope — el llamador DEBE reducir a 1/4 con sigma/4 (llevar a T12, BlurCache); entradas degeneradas (0, NaN) sin guardas; ARGB sin premultiplicar (inocuo en fondos opacos); pruebas finas (pan 100 con blurred, energía del núcleo, alfa).
Task 7: complete (commits 5980f32..88a534d, review clean)
- Task 8: BASE 88a534d; implementador lanzado (sonnet), con los rulings de AppGraph (carousels en T9) y Settings sin lockPresence.
- Task 8: implementador DONE (16e1f6c), 13/13 (10 + 3 extra); current() sin estado calcula Rotation.start sin guardar; screen_assignment sin FK (limpieza manual); FakeMediaRepository.accessLevel; intentó un git checkout -- . que fue denegado (sin efecto; árbol limpio).
- Task 8: review Approved con 1 Important → fix round 1: I1 media.items() (MediaStore) dentro de las transacciones de Room.
- Task 8: ⚠️ resueltos por el controlador: (a) assign no escribe Carousel.target — no hace falta, lo guarda save() (T16 llama save + assign); (b) 1.json existe → ubicación del esquema bien; (c) UsageDao.add sin probar — lo ejercita T18 (UsageMeterTest).
- Task 8: minor (deferred): carrusel de álbum que se resuelve vacío pierde la posición de rotación (save/applyMedia/dropMissing reconcilian contra []); observeCarousels combina dos flows (emisión transitoria sin items); faltan pruebas (applyMedia temp, resetClock, EditRepository, UsageDao, LOCK_ONLY con el mismo carrusel); sin índice único (carousel_id, position); entidades con enums del dominio; assignmentOf carga todas las filas; current() de álbum sin reconciliar.
Task 8: fix round 1/5 (1 addressed, 2 open — N1 escritura de una copia obsoleta en dropMissing/advance/assign; N2 applyMedia reconcilia un álbum no resuelto contra []; commits 16e1f6c..d62b201)
- Task 8: minor (deferred): current() consulta MediaStore siempre para carruseles de álbum (antes solo sin estado); applyMedia/assign resuelven todos los carruseles asignados.
- Task 8: implementador ronda 2 DONE (5159417): releer dentro de la transacción + listas de álbum por AlbumRef + gancho onGapForTest; re-revisión interrumpida por el límite de uso y reanudada tras el «Continúa» del usuario.
Task 8: fix round 2/5 (2 addressed, 0 open — N1 relectura dentro de la transacción; N2 sin reconciliar álbumes no resueltos; commits d62b201..5159417)
- Task 8: minor (deferred): en la ventana de carrera applyMedia omite en silencio una pantalla cuyo álbum no se resolvió; assign/resolveFrozen podría congelar a None en esa misma carrera (sin prueba); gancho onGapForTest (@VisibleForTesting, nulo en producción).
Task 8: complete (commits 88a534d..5159417, review clean)
- Task 9: BASE 5159417; implementador lanzado (sonnet); AppGraph añade media + carousels (ruling del pre-flight); prueba instrumentada solo en emulator-5554.
- Task 9: implementador DONE (7decec3): 5 JVM + 1 instrumentada en el emulador; 63 JVM en total; items() propaga SecurityException; Favoritos solo API 30+.
- Task 9: review Needs fixes → fix round 1: I1 items() sin permiso devuelve [] en silencio (API 29+ no lanza); I2 exists() devuelve false sin permiso.
- Task 9: Ruling para T12 (llevar en su envío): BitmapLoader distingue «archivo borrado» (FileNotFoundException → null → dropMissing) de «sin permiso» (SecurityException → NO se borra nada; EngineProblem.NO_PERMISSION); con un permiso retirado, el motor nunca debe vaciar los carruseles — coste si es incorrecto: carruseles vaciados por un permiso.
- Task 9: minor (deferred): albums() carga todas las filas en memoria; varios buckets DCIM/Camera (tarjeta SD) y coincidencia sensible a mayúsculas; MediaPermissionsTest con nombres q/t/u; faltan pruebas de Favoritos, acceso PARTIAL y DATE_TAKEN nulo; Dispatchers.IO fijo.
Task 9: fix round 1/5 (2 addressed, 0 open — I1/I2 items() y exists() lanzan SecurityException sin permiso; commits 7decec3..079b788)
Task 9: complete (commits 5159417..079b788, review clean)
- Task 10: BASE 079b788; implementador lanzado (opus, renderizador GL); pruebas instrumentadas solo en emulator-5554.
- Task 10: implementador DONE_WITH_CONCERNS (1b36ad2): 9/9 instrumentadas (5 del plan + 4), 68 JVM; 5 mutaciones detectadas; extras en EglCore/GlSurfaces; fundido lineal; captura a mitad de transición con el tamaño del último draw; notas para T12/T17 en su informe.
- Task 10: Ruling: el Fundido sigue la curva CSS ease (cubic-bezier .25,.1,.25,1) como el prototipo («transition: opacity 1.1s ease»); la prueba del plan fadeHalfway_mixes (50/50 a 550 ms) era un defecto del plan → se espera ≈0,8024 — coste si es incorrecto: el fundido se vería distinto del prototipo. Implementador reanudado antes de la revisión.
- Task 10: minor (deferred): la captura a mitad de transición usa el tamaño del último draw (si gira la pantalla en ese instante, esa transición sale estirada).
- Task 10: seguimiento hecho (57992f9): fundido y aparición del Zoom suave con CSS ease; escala del zoom con ease-out cúbico; 9/9 instrumentadas, 70 JVM.
- Task 10: revisor lanzado (opus) sobre 079b788..57992f9.
- Task 11: brief generado; resoluciones del modelo en task-11-resoluciones.md (se lanza tras cerrar la revisión de T10).
- Task 11: Ruling: «último cambio efectivo» = max(config, último Advance emitido por el controlador) — la config llega tarde tras repo.advance y sucesos seguidos (ScreenOn→Visible) darían dos cambios — coste si es incorrecto: ninguno visible.
- Task 11: Ruling: UserPresent pone keyguard=false — en el POCO no llega otro Visible al desbloquear y el doble toque quedaría bloqueado — coste: ninguno.
- Task 11: Ruling: plan B — la foto fija del bloqueo se escribe en ScreenOff también cuando está «desactualizada» (al empezar, al pasar a STATIC, al cambiar de carrusel, tras Skip(LOCK), tras avanzar un carrusel compartido con el inicio, tras contentChanged()); desbloqueo y cargador aplazan el bloqueo STATIC a ScreenOff — si no, el bloqueo del POCO no mostraría el carrusel hasta su primer vencimiento — coste si es incorrecto: una escritura de más en algún apagado.
- Task 11: Ruling: método nuevo EngineController.contentChanged() (fuera de la interfaz del plan) para que T12 avise al recargar — una edición del bloqueo STATIC no se vería hasta el siguiente cambio — coste: una línea de API.
- Task 11: Ruling: huecos del brief — Skip y DoubleTap funcionan en pausa; nada avanza con itemCount<2; animate = su pantalla se ve; cada handle() termina con ScheduleTick o CancelTick; ScreenOn/ScreenOff repetidos se ignoran; Tick con la pantalla apagada no hace nada; un cambio con la pantalla apagada notifica colores (y escribe el bloqueo STATIC) en el acto; R4 solo con el inicio a la vista — coste: bajo, comportamiento de bordes.
- Task 11: Ruling: el brief pide 32 pruebas; se añaden 7 de las resoluciones con riesgo — coste: ninguno.
- Para T12 (llevar en su envío): enviar al crear el motor ScreenOn/ScreenOff según isInteractive; llamar a controller.contentChanged() en reload(); DoubleTapDetector usa un solo slop (pasar getScaledDoubleTapSlop) para la distancia entre toques y el movimiento dentro del toque.
- Task 10: review Needs fixes (spec ✅) → fix round 1 lanzado (implementador reanudado): I1 un error de GL en texImage2D deja una textura vacía (fondo negro) que además se reutiliza para el mismo bitmap; arreglo: show lanza y no cambia el estado, borra la textura a medias y no la guarda.
- Task 10: ⚠️ resueltos por el controlador: (4) los dos commits llevan Co-Authored-By (comprobado con git log); (3) para T12: el desenfoque lo aplica quien construye el RenderFrame, y si cambia la proporción de la superficie hay que volver a llamar a show con el src recalculado (el plan ya recarga en onSurfaceChanged).
- Task 10: Ruling: Zoom suave — opacidad con la ease de CSS (como el Fundido) y escala 1,08→1,0 con ease-out cúbica — el prototipo no dibuja el zoom (cTrans se guarda y no se usa) y el diseño solo fija extremos y duración — coste si es incorrecto: cambiar una función de curva.
- Task 10: Ruling: el Fundido es una disolución limpia (la saliente queda opaca debajo), no la pila CSS del prototipo, donde la saliente también se desvanece y a mitad asoma ≈16 % del fondo de la tarjeta — en un fondo de pantalla eso sería un destello hacia el color de fondo — coste si es incorrecto: la mitad del fundido algo distinta del prototipo.
- Task 10: minor (deferred): Zoom suave sin prueba en la GPU (la escala solo se prueba en la JVM); EglCore.swap traga el código de error (T12 puede necesitar distinguir superficie perdida de EGL_CONTEXT_LOST — llevar a T12); fuera de transiciones el shader filtra dos veces la misma capa (8 mat4 siempre; rendimiento en la vista previa de T17); cubicBezier/cssEase estarían mejor junto a CssFilters.
Task 10: fix round 1/5 (1 addressed, 0 open — I1 subida fallida dejaba el fondo negro: ahora show lanza GLException sin cambiar nada y reintenta; commits 57992f9..d83b437)
- Para T12 (llevar en su envío): capturar android.opengl.GLException alrededor de WallpaperRenderer.show (subida fallida: se conserva el fondo actual).
Task 10: complete (commits 079b788..d83b437, review clean)
- Task 11: BASE d83b437; implementador lanzado (opus) con task-11-resoluciones.md.
- 30/11 (noche): la carpeta se copió a la laptop personal (CachyOS, `/home/yelbi/Descargas/Paper-Cliff`). Arreglos locales: `local.properties` (raíz y sonda) → `/home/yelbi/Android/Sdk`; `gradlew` +x; git `core.filemode=true`, `core.ignorecase=false`, `core.symlinks=true`; 8 archivos con CRLF pasados a LF (mismo contenido que el índice). Commit f3c024d: CLAUDE.md y TRASPASO con el estado real. Nota 18 en task-12-notas.md (`ScheduleTick` en tiempo de reloj ≠ `postAtTime`). AVD `papercliff_a16` creado (Android 16, arranca en ≈34 s, bloqueo activado). Pendiente del usuario: `platforms;android-37.1` y el plugin superpowers (no está instalado aquí). Sin compilar todavía en esta máquina.
- 30/11 (noche, Linux): instalada `platforms;android-37.1` (el usuario lo autorizó). POCO conectado: día de uso analizado (commit ba6bcfd: pregunta 6 sí, k = 0.0009168, p = 0.2091; la noche sigue pendiente, Sonda reactivada a las 20:00). Arreglos de la revisión de f3c024d aplicados: la Fase 0 se cierra en `fase1-nucleo`; registro .md en git salvo entorno.md (9904d8c; entorno.md lleva el serie del POCO y rutas personales).
- Ruling: la Tarea 18 usa k = 0.0009168 y p = 0.2091 (día del 30/11, CPU sola sobre la capacidad aprendida de 5242 mAh) — el plan pedía la noche, pero el día es una medida válida del mismo coeficiente y la noche solo afina — coste si es incorrecto: cambiar dos constantes.
- Task 11: reanudada en Linux. El implementador de la laptop de trabajo se cortó sin informe; solo quedó FakeClock (859662a, commit del usuario). BASE 9904d8c (FakeClock ya está antes de BASE: el revisor lo lee aparte).
- 30/11 20:04 (Linux): `./gradlew :app:testDebugUnitTest` → BUILD SUCCESSFUL, 70/70 JVM (primera compilación en esta máquina, 4 min 21 s). Task 11: implementador lanzado (opus) con task-11-resoluciones.md.
- 30/11 20:21: la laptop se reinició a mitad de la Tarea 11 (código sin commit en engine/, sin informe). 20:24: implementador reanudado con SendMessage sobre su propio trabajo.
- Task 11: implementador DONE (63376cd): 39 pruebas (32 del plan + 7 de las resoluciones), suite JVM 109/109. El límite de uso de 5 h cortó su respuesta final, pero el commit y el informe (20:28) estaban hechos. 8 interpretaciones anotadas en el informe.
- 30/11 20:35 (Linux): `ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest` → 12/12 en papercliff_a16 (11 del renderizador + MediaStore), BUILD SUCCESSFUL; el POCO no se tocó. Task 11: revisor lanzado (opus) sobre 9904d8c..63376cd.
- Task 11: review Needs fixes (spec ❌ por la interpretación 1). I1: R3 se aplica en el primer `ScreenOn` tras crear el controlador (screenOn == null); T12 envía ese `ScreenOn` con la pantalla ya encendida → un plan vencido que espera cambiaría delante del usuario. Arreglo: R3 solo si la pantalla venía apagada (wasOn == false), con prueba.
- Task 11: Ruling (I2, plan-mandated): R5 (desbloqueo) y R7 (cargador) siguen sin mirar «Esperar» — «Esperar a que se apague la pantalla» gobierna los cambios por intervalo («un cambio vencido queda pendiente y se aplica al apagarse la pantalla», spec §6.1); desbloqueo, cargador y doble toque son sucesos que el usuario eligió ver, el plan verifica «Al desbloquear cambia el inicio con fundido» (Tarea 20, punto 4) y la Tarea 12 sincroniza ese fundido con `keyguardgoingaway` — coste si es incorrecto: convertir la petición del bloqueo STATIC en un conjunto y aplazar R5/R7 con espera a ScreenOff (unas líneas y sus pruebas). Se avisa al usuario por si prefiere lo contrario.
- Task 11: minor (deferred): `masterScreenOffOnly` sin prueba (false en todas; quitar `|| c.masterScreenOffOnly` no rompe nada).
- Task 11: minor (deferred): casos sin prueba (lógica leída y correcta): cambio con la pantalla ya apagada (punto 12), R7 con STATIC y R7 silencioso, ScreenOn/ScreenOff repetidos y Visible antes de ScreenOn, cruce del umbral de batería y lowBatteryPause=false, cambio de lockMode/lock.carouselId, interpretación 5, DoubleTapDetector MOVE/CANCEL/reinicio, LockPlacement API 34+ con flags null.
- Task 11: minor (deferred): intervalo sin acotar (EngineController.kt:74): un intervalMin 0 corrupto en Room daría un bucle ScheduleTick(now)→Tick→Advance con la pantalla encendida; `coerceAtLeast(1)`.
- Task 11: minor (deferred): `advancedAt` con fecha futura (advance que no llegó a escribir + reloj hacia atrás) alarga la cuenta atrás; `advancedAt.values.removeAll { it > now + 60_000 }`.
- Task 11: minor (deferred): `last()`/`due()` dependen de leerse antes/después de la línea 118 (orden frágil, sin comentario).
- Task 11: ⚠️ resueltos por el controlador (no son huecos de T11, van a task-12-notas.md puntos 19–21): (a) reload()→contentChanged() tras el propio Advance del motor daría escrituras dobles del bloqueo; (b) EngineStatus.batteryPaused debe empezar en false al crear el motor; (c) un Advance silencioso en ScreenOn (R3) debe dibujarse sin transición antes del primer fotograma visible.
Task 11: fix round 1/5 (1 addressed, 0 open — I1 R3 solo si la pantalla venía apagada, con prueba screenOnAtCreation_dueWait_pendingUntilScreenOff; commits 63376cd..fd10df1)
Task 11: complete (commits 9904d8c..fd10df1, review clean) — 40 pruebas del motor, 110 JVM en total.
- Task 12: BASE 262334a; implementador lanzado (opus) con task-12-notas.md (21 puntos). Emulador emulator-5554 encendido; el POCO puede estar conectado → ANDROID_SERIAL=emulator-5554 en el envío.
- Task 12: implementador DONE_WITH_CONCERNS (b53a430): 5 JVM nuevas (115 en total), 2 instrumentadas en el emulador y comprobación a mano bien (motor visible, cambio animado al minuto, animado=false tras apagar con «Esperar», R3, R5 por keyguardgoingaway, planB escrito=true). 16 preocupaciones e interpretaciones en el informe. Ejecutó una vez `pm list packages` (solo lectura) en el POCO por error; nada instalado.
- Task 12: Ruling (preocupación 6, defecto del plan): BitmapLoader decodifica solo la región visible de la foto (ImageDecoder.setCrop con visibleSourceRect calculado del tamaño de la cabecera), escalada para cubrir la superficie sin ampliar (factor ≤ 1, setTargetSize), en lugar de «lado corto entre el de la superficie y el doble» — la spec dice «decodificada al tamaño de la pantalla» (§6.1); la regla del brief ampliaba casi todas las fotos (×1,36 una vertical 4:3, ×1,8 una apaisada en 1220×2712) y decodificar la foto entera a tamaño cover costaría 48–144 MB por bitmap. RenderFrame pasa a usar el rect completo y las cachés de FrameSource y BlurCache se indexan por lo decodificado (foto + tamaño + recorte). Se arregla antes de la revisión — coste si es incorrecto: volver a decodificar la foto entera en BitmapLoader/FrameSource.
- Task 12: Ruling (preocupación 11): sin permiso (NO_PERMISSION) se dibuja el fondo liso bg, como con NO_ITEMS — Review Focus 1, «sin pantallas negras» — coste: ninguno.
- Task 12: Ruling (preocupación 2): dos motores reales a la vez (bloqueo flags 2 e inicio flags 1, Android 14+) pueden avanzar dos veces el mismo carrusel — se aplaza a la revisión final: en AUTO se arregla solo en el primer apagado (el plan B sustituye al motor del bloqueo) y solo persiste con «Animada» forzada, una combinación rara; opción anotada: que solo cambie el estado el motor con FLAG_SYSTEM (o el único) — coste si es incorrecto: saltos dobles en esa combinación.
- Task 12: aceptadas sin cambios: contentChanged() una vez al crear el motor (colores null al poner el fondo; no repite escrituras tras el propio Advance, que era el motivo de la nota 19), «Desenfocar en el inicio» = max(blur propio, 12), DebugSeedReceiver toca masterScreenOffOnly (solo depuración), sin EGL_CONTEXT_LOST (nota 9, YAGNI), foto dañada no se quita (brief), vista previa no enganchada al hub.
- Para T17 (llevar en su envío): la sigma del desenfoque en píxeles del bitmap es blurSigmaPx(px, w) ÷ cover. La vista previa guarda la foto entera y recorta en la GPU, así que tiene que dividir por su cover; el motor, tras el ruling de la preocupación 6, decodifica la región visible y su cover ≈ 1.
- Task 12: minor (deferred): con ANIMATED y carruseles distintos, al apagar isKeyguardLocked aún puede ser false y el bloqueo enseña un instante la foto del inicio al encender (preocupación 12; solo AOSP/Pixel con «ambas»).
- Task 12: arreglos previos a la revisión hechos (04108f5): región visible al tamaño de la pantalla (instrumentada: antes 2000×1500, ahora 1220×2712), cachés por foto+superficie+encuadre, preloadNext con el encuadre de esa foto, bg sin permiso. 117 JVM, 2 instrumentadas; emulador: cambia, fondo liso sin permiso y la misma foto al devolverlo (carrusel intacto).
- Task 12: Ruling: el desenfoque visible es blurSigmaPx(px, anchoSuperficie) en píxeles del dispositivo y no crece con el zoom — lo fija la restricción global «El desenfoque en píxeles del dispositivo es px × anchoSuperficie / 412»; el CSS del prototipo lo escalaba con transform: scale — coste si es incorrecto: con zoom > 100 % y desenfoque, el desenfoque se ve algo menor que en el prototipo. Para T17: con la foto entera en memoria, sigma en píxeles del bitmap = blurSigmaPx(px, w) ÷ (cover × s), con s = zoom/100 × 1,06.
- Task 12: revisor lanzado (opus) sobre 262334a..04108f5 (2 commits, 58 KB de diff).
- Task 12: review Needs fixes (spec ✅). I1: un fallo de decodificación que no sea FileNotFoundException aborta todo el trabajo (pantalla negra al crear el motor; se pierden WriteStaticLock, NotifyColors y el temporizador que el controlador ya dio por hechos). I2: al desbloquear se vuelve a mostrar el mismo fotograma con transición (la clave de «ya mostrado» incluye la pantalla). I3: ImageDecoder decodifica la foto entera al muestreo del códec antes de recortar → pico pasajero de 48 MB (4000×3000) a 256 MB (panorámica 16000×4000); lo decide el controlador.
- Task 12: Ruling (I3): tope de 24 MP para el intermedio de decodificación — si ancho×alto de la foto pasa de 24 MP, el factor f se limita a 1/ceil(sqrt(píxeles/24 MP)), así el códec muestrea al menos a ese paso; además BitmapLoader captura OutOfMemoryError y lo trata como foto dañada (se anota, no se quita). Con 12, 50, 108 y 200 MP la región visible sigue cubriendo la pantalla sin ampliar; solo las panorámicas de más de 24 MP se amplían algo (16000×4000 → ×1,36). Prueba JVM de la función de escala (sin crear una panorámica en el emulador). Se descarta BitmapRegionDecoder: necesitaría aplicar la orientación EXIF a mano — coste si es incorrecto: algunas panorámicas algo blandas.
- Task 12: ⚠️ resueltos por el controlador: (a) ventana de 50 ms entre el UP y el comando tap — en el registro de la Sonda del 30/11 en el POCO, los 17 comandos que siguen a un UP llegan entre 1 y 13 ms después; los demás llegan sin UP (el lanzador se queda el gesto) y cuentan como su propio toque: la ventana vale; (b) Review Focus 4: la espera está acotada por el controlador (R14 + intervalo ≤ 1 día); (c) HyperOS: se comprueba en la Tarea 20; (d) FileNotFoundException con una microSD desmontada quitaría las fotos de un carrusel con lista propia (los de álbum se recuperan solos) → minor diferido.
- Task 12: minor (deferred): draw() puede tumbar el proceso — win.makeCurrent() lanza IllegalStateException si falla eglMakeCurrent y nadie la captura (RenderLoop.kt:74-81, también makeNothingCurrent en surfaceDestroyed); varias caídas seguidas hacen que el sistema quite el fondo. PRIORIDAD ALTA para la revisión final.
- Task 12: minor (deferred): primer fotograma negro al crear el motor hasta la primera decodificación (mejor bgFrame).
- Task 12: minor (deferred): lastBattery se guarda antes de `config ?: return` (no se reenvía si loadConfig falló).
- Task 12: minor (deferred): los motores de vista previa llaman a repo.dropMissing (el brief dice que no cambian el estado).
- Task 12: minor (deferred): bgFrame lazy no sigue el cambio de tema claro/oscuro.
- Task 12: minor (deferred): onComputeColors con un motor en las dos pantallas da los colores del bloqueo si se está viendo.
- Task 12: minor (deferred): faltan pruebas de BlurCache (1/4, sigma/4, LRU 2), homeBlur max(…,12), el tope `tried`, BitmapLoader con encuadre desplazado y 100×100; la orquestación de refresh y run no se puede probar en la JVM.
- Task 12: minor (deferred): claves de caché poco tipadas (List<Any>, Pair<Any,Float>); líneas de más de 120 columnas en el servicio.
- Task 12: minor (deferred): FileNotFoundException con microSD desmontada quita para siempre las fotos de un carrusel con lista propia.
- 30/11 22:31: el límite de 5 h cortó la ronda 1 de la Tarea 12 al empezar (sin cambios). Cambio de cuenta del usuario; implementador reanudado con SendMessage. El POCO ya no está conectado.
- Task 12: ronda 1 hecha (80a613e): I1 acciones aisladas y fallo de carga = «nada nuevo», I2 decisión por lo que se dibuja, I3 decodeSize con tope de 24 MP + OutOfMemoryError como foto dañada; 120 JVM, 2 instrumentadas, emulador con foto dañada sin pantalla negra. Matiz del implementador al ruling de I3: las apaisadas de 25 a 45 MP en pantalla vertical también se amplían ×1,15–1,3 (aceptado: el modo normal del POCO saca 12,5 MP y el de 50 MP muestrea a 2 sin ampliar). Re-revisión lanzada (sonnet) sobre 04108f5..80a613e.
Task 12: fix round 1/5 (3 addressed, 0 open — I1 acciones aisladas y fallo de carga como «nada nuevo», I2 «ya mostrado» por bitmap+recorte+filtro+atenuado, I3 tope de 24 MP y OutOfMemoryError como foto dañada; commits 04108f5..80a613e)
- Task 12: minor (deferred): decodeSize con step mayor que una dimensión (imagen de 1 px de ancho y >24 MP) da tamaño 0 y setTargetSize lanza; lo capturan refresh/guarded, pero `.coerceAtLeast(1)` lo evitaría.
- Task 12: minor (deferred): I2 sin prueba ni línea de log (verificado solo leyendo el código).
Task 12: complete (commits 262334a..80a613e, review clean) — 120 JVM, 2 instrumentadas, comprobación a mano en el emulador.
- Task 13: BASE efdb358; implementador lanzado (sonnet) con los minors de T2 (PcIcon y TalkBack, MonoLabel con Modifier y locale explícito) y la regla de mantener SmokeTest en verde con un Placeholder temporal.
- Task 13: implementador DONE_WITH_CONCERNS (14aabbe): 124 JVM (AppNavigatorTest 3, PcSwitchTest 1; SmokeTest sin tocar y en verde). Sin RED previo (escribió la implementación antes de la primera ejecución). PcIcon.kt pasado a UTF-8 (cierra el minor de T2). Trailer «Claude Sonnet 5.5» por el aviso de atribución de su sesión — Ruling: se deja así (atribuye al modelo que escribió el código; reescribir el commit no aporta nada) — coste: ninguno.
- Task 13: Ruling: BottomBar sin desenfoque real del fondo (Compose no difumina lo que hay detrás), solo bg al 94 % — casi opaco, la diferencia no se ve — coste: un detalle visual frente al prototipo.
- Para T14/T15 (llevar en su envío): ToastState aún no se crea en PaperCliffRoot (ninguna pantalla lo usa); la primera tarea que muestre avisos lo crea y lo provee con ToastHost. LocalMediaPainter usa Coil por defecto; el pintor de pruebas «demo:<id>» llega en T15 con test/resources/demo/*.webp.
- Task 13: revisor lanzado (sonnet) sobre efdb358..14aabbe.
- Task 13: review Needs fixes (spec ❌). I1: back() desde Welcome o Incompatible va a Inicio y se salta la bienvenida (la regla del brief es solo para pestañas). I2: la pila de navegación se pierde al recrear la actividad (giro, cambio de tema claro/oscuro del sistema), también a mitad de Crear.
- Task 13: Ruling (I2): el AppNavigator vive en un ViewModel de la actividad — sobrevive a los cambios de configuración; tras la muerte del proceso se vuelve a la ruta inicial, aceptable — coste: unas líneas.
- Para T15–T18 (llevar en su envío): con el navegador propio, los ViewModel de pantalla que se piden con viewModel() quedan ligados a la actividad, no a la ruta: hay que darles una clave por instancia de ruta (p. ej. Create con su editId) para que abrir Crear otra vez no reutilice el estado viejo. Y las pantallas sin barra inferior (Welcome, Create, Preview…) aplican ellas el margen de la barra de navegación: la raíz solo pone statusBarsPadding.
- Task 13: ⚠️ resueltos: SmokeTest — Robolectric parte de datos limpios en cada prueba y T14 la cambia; márgenes de navegación y posiciones de los avisos → notas para T14–T18; pintor demo:<id> → T15.
- Task 13: minor (deferred): PcIcon.kt:675, comentario con doble codificación («descripciÃ³n»).
- Task 13: minor (deferred): ACCESIBILIDAD, prioridad en la revisión final: zonas táctiles de menos de 48 dp (PcSwitch 46×28, PcChip y Segmented de 36); minimumInteractiveComponentSize o ampliar solo la zona de toque.
- Task 13: minor (deferred): Segmented sin selectableGroup y con selección por texto (dos etiquetas iguales se marcarían a la vez); PcChip con Role.RadioButton donde varios pueden estar activos.
- Task 13: minor (deferred): PcIcon con contentDescription conserva el nombre de la ligadura como texto (clearAndSetSemantics { contentDescription = it }).
- Task 13: minor (deferred): BackHandler siempre activo (se pierde la animación de atrás predictiva en Inicio); go() no evita apilar dos veces la misma ruta; PcSwitchTest solo comprueba el estado final (falta assertIsOn).
Task 13: fix round 1/5 (2 addressed, 0 open — I1 atrás solo vuelve a Inicio desde una pestaña, I2 navegador en un ViewModel de la actividad; commits 14aabbe..a117c48)
- Task 13: minor (deferred): Incompatible sin prueba propia de atrás (mismo camino que Welcome); imports de androidx.lifecycle desordenados en PaperCliffRoot.kt.
Task 13: complete (commits efdb358..a117c48, review clean) — 125 JVM.
- Controlador: cambios (a)–(g) de la Tarea 3 copiados a cambios-tarea3.md para los envíos de T14–T18.
- Task 14: BASE 1200ebb; implementador lanzado (sonnet) con cambios-tarea3.md, notas de márgenes, ViewModel y avisos, y la regla de no tocar el umbral de las capturas.
- Task 14: implementador DONE_WITH_CONCERNS (db3fad2): 11/11 de onboarding y suite JVM en verde; capturas: bienvenida 0,0124, permisos 0,0275, primer paso 0,0088 (máx 0,04). Preocupaciones: OnbTitle fuerza la caja de 40 dp por línea porque Robolectric no aplica lineHeight 1.em (comprobar en el POCO); matches con captureToImage+ImageIO; OnboardingParts.kt e img_1036 extra; «Continuar» deshabilitado sin el diálogo del prototipo y sin camino a Ajustes si se deniega fotos para siempre; aviso «Tiff header» de ImageIO en la salida. Revisor lanzado (sonnet) sobre 1200ebb..db3fad2.
- Task 14: review Needs fixes (spec ❌ por el anti-objetivo). I1: con el permiso de fotos denegado para siempre, «Permitir» no hace nada y no hay camino a Ajustes del sistema (usuario atascado). I2: la caja del título de OnbTitle va en dp y el texto en sp: con escala de letra > 1 se solapa. I3: Bienvenida y «¿Por dónde empezamos?» no se desplazan: en teléfonos bajos o con letra grande «Empezar» queda cortado.
- Task 14: minor (deferred): PRIORIDAD — fuga de la actividad: el inicializador del ViewModel captura LocalContext (la actividad) en markDone (PaperCliffRoot.kt:135-137); usar applicationContext.
- Task 14: minor (deferred): incompatible_whenNoFeature puede pasar sin la comprobación (Robolectric trae la función desactivada); falta el control positivo.
- Task 14: minor (deferred): pruebas del ViewModel estrechas (filas concedidas «Listo», finish guarda antes de navegar).
- Task 14: minor (deferred): ACCESIBILIDAD — botones de fila sin el título de la fila para TalkBack; botón atrás de 44 dp; reloj falso de la tarjeta de bienvenida legible por TalkBack.
- Task 14: minor (deferred): startActivity(chooserIntent) sin proteger contra ActivityNotFoundException; doble toque en «Con mis fotos» llama dos veces a finish y puede apilar Create dos veces.
- Task 14: minor (deferred): ruido «Tiff header had invalid endian marker» de ImageIO en la salida de las pruebas; imports desordenados en ScreenshotRule.
Task 14: fix round 1/5 (3 addressed, 0 open — I1 «Abrir ajustes» tras negativa permanente, I2 caja del título en sp, I3 Bienvenida y Start desplazables; commits db3fad2..5d04812)
- Task 14: minor (deferred): afterRequest con un mapa vacío (petición cancelada) marca fotos como bloqueadas; `blocked` no sobrevive a la recreación (vuelve el «Permitir» muerto hasta otro intento); I1 e I3 sin prueba propia.
Task 14: complete (commits 1200ebb..5d04812, review clean) — 136 JVM; capturas 0,0124 / 0,0275 / 0,0088.
