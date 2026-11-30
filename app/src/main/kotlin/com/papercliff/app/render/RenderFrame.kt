package com.papercliff.app.render

import android.graphics.Bitmap

/**
 * Un fondo listo para el renderizador compartido (`render.gl.WallpaperRenderer`), que dibujan igual el motor y la
 * vista previa.
 *
 * @property bitmap la foto, ya desenfocada si la edición lo pide: el renderizador no desenfoca.
 * @property src la parte de la foto que llena la vista, de 0 a 1 (la de [visibleSourceRect]).
 * @property steps los pasos del filtro, como los de `FilterName.steps()`: hasta 4 matrices de 4×5 que se aplican
 * seguidas, recortando a [0, 1] después de cada una.
 * @property dim el atenuado, de 0 a 0,6: el color se multiplica por `1 − dim` después del filtro.
 */
data class RenderFrame(val bitmap: Bitmap, val src: SrcRect, val steps: List<FloatArray>, val dim: Float)
