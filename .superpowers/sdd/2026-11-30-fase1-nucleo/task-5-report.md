# Tarea 5 - Rotación (informe)
Estado: DONE. Commit 7dac795.
Archivos: app/src/main/kotlin/com/papercliff/app/domain/Rotation.kt, app/src/test/kotlin/com/papercliff/app/domain/RotationTest.kt (10 pruebas del brief verbatim).
TDD: RED = `./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.domain.RotationTest"` -> "Unresolved reference 'Rotation'" (BUILD FAILED). GREEN = mismo comando -> BUILD SUCCESSFUL, 10/10. Suite completa :app:testDebugUnitTest -> BUILD SUCCESSFUL, 27 pruebas, 0 fallos.
Decisiones: reconcile en IN_ORDER usa el orden de `items` (la bolsa = items); en RANDOM conserva el orden de la bolsa, quita faltantes y añade nuevos al final. Si el actual desaparece, el índice apunta al elemento que le seguía. upcoming itera vueltas (cycle+1, avoidFirst = última de la bolsa) y para si no hay items. applyMedia con bolsa vacía y keep inserta en 0. Todas las ramas de applyMedia fijan lastChangeAt = now.
Autorevisión: Model.kt intacto, sin imports de Android, UTF-8 verificado, logs temporales borrados.
Preocupaciones: ninguna (reconcile y upcoming multi-vuelta no tienen prueba propia más allá de las 10 del brief).
