# Task 7 - Encuadre y desenfoque
Archivos: render/EditTransform.kt, render/GaussianBlur.kt (+ tests EditTransformTest, GaussianBlurTest, 9 pruebas del brief verbatim).
RED: `./gradlew :app:testDebugUnitTest --tests ...EditTransformTest --tests ...GaussianBlurTest` -> compileDebugUnitTestKotlin falla (no compila).
GREEN: mismo comando -> BUILD SUCCESSFUL. Suite completa :app:testDebugUnitTest: 40 pruebas, 0 fallos.
Notas: sin recorte (clamp) de la región visible (zoom >= 100 la mantiene dentro de la imagen). Blur: pasada horizontal a FloatArray, vertical con un solo redondeo; alfa incluido; bordes repetidos.
Sin preocupaciones.
