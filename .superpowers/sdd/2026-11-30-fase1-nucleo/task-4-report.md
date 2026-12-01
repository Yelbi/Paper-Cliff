# Task 4 report
Implemented Model.kt, Clock.kt, Formats.kt (no Android imports) and FormatsTest (7 tests).
TDD: RED = first run failed to compile (Unresolved reference 'domain'; red.log). GREEN = full :app:testDebugUnitTest BUILD SUCCESSFUL, FormatsTest 7/7 (all.log).
Deviations: (1) test uses org.junit (kotlin.test not on classpath). (2) 27 nov 2026 is a Friday, not Thursday; the brief's test expected "jueves, 27 nov" which no correct calendar gives. Implementation is correct; test now uses 26 nov 2026 (real Thursday). If the prototype's date is hardcoded, later tasks should not assume 27 nov = jueves.
Extra: intervalLabel/Big pluralise "días" for >1 day. UTF-8 verified with iconv.

## Fix (controller ruling)
FormatsTest.dates() now uses LocalDate.of(2025, 11, 27) and asserts "jueves, 27 nov" / "jueves, 27 de noviembre" (27/11/2025 is a Thursday, matching the prototype). No production change.
Command: ./gradlew :app:testDebugUnitTest --tests "com.papercliff.app.core.FormatsTest" -> BUILD SUCCESSFUL, tests="7" failures="0".
