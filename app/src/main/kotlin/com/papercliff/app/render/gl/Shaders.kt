package com.papercliff.app.render.gl

import android.opengl.GLES20

/** Pasos de color que aplica el shader a cada capa: los filtros del prototipo tienen como mucho 4. */
internal const val MAX_STEPS = 4

/**
 * El programa del renderizador: un cuadro que llena la vista con dos capas, la anterior («from») y la nueva («to»).
 * A cada capa le aplica hasta [MAX_STEPS] matrices de color seguidas, recortando a [0, 1] después de cada una, luego
 * su atenuado (`rgb *= 1 − dim`) y al final la mezcla de la transición. La salida siempre es opaca.
 */
internal object Shaders {
    /**
     * `aPos` es el cuadro en coordenadas normalizadas. Cada capa recibe su recorte de la textura como origen y
     * tamaño (`xy`, `zw`), con (0, 0) arriba a la izquierda, como `SrcRect` y la primera fila del bitmap.
     */
    val VERTEX = """
        attribute vec2 aPos;
        uniform vec4 uFromRect;
        uniform vec4 uToRect;
        varying vec2 vFromUv;
        varying vec2 vToUv;
        void main() {
            vec2 base = vec2(aPos.x * 0.5 + 0.5, 0.5 - aPos.y * 0.5);
            vFromUv = uFromRect.xy + base * uFromRect.zw;
            vToUv = uToRect.xy + base * uToRect.zw;
            gl_Position = vec4(aPos, 0.0, 1.0);
        }
    """.trimIndent()

    val FRAGMENT = """
        #ifdef GL_FRAGMENT_PRECISION_HIGH
        precision highp float;
        #else
        precision mediump float;
        #endif
        uniform sampler2D uFromTex;
        uniform sampler2D uToTex;
        uniform mat4 uFromSteps[$MAX_STEPS];
        uniform mat4 uToSteps[$MAX_STEPS];
        uniform float uFromDim;
        uniform float uToDim;
        uniform float uMix;
        varying vec2 vFromUv;
        varying vec2 vToUv;
        void main() {
            vec3 a = texture2D(uFromTex, vFromUv).rgb;
            vec3 b = texture2D(uToTex, vToUv).rgb;
            for (int i = 0; i < $MAX_STEPS; i++) {
                a = clamp((uFromSteps[i] * vec4(a, 1.0)).rgb, 0.0, 1.0);
                b = clamp((uToSteps[i] * vec4(b, 1.0)).rgb, 0.0, 1.0);
            }
            a *= 1.0 - uFromDim;
            b *= 1.0 - uToDim;
            gl_FragColor = vec4(mix(a, b, uMix), 1.0);
        }
    """.trimIndent()

    /** Compila y enlaza el programa; si falla, lanza una excepción con el registro del compilador. */
    fun program(): Int {
        val vs = compile(GLES20.GL_VERTEX_SHADER, VERTEX)
        val fs = try {
            compile(GLES20.GL_FRAGMENT_SHADER, FRAGMENT)
        } catch (e: RuntimeException) {
            GLES20.glDeleteShader(vs)
            throw e
        }
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        // Quedan marcados para borrarse con el programa.
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        val linked = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linked, 0)
        if (linked[0] == 0) {
            val log = GLES20.glGetProgramInfoLog(program)
            GLES20.glDeleteProgram(program)
            throw IllegalStateException("No se pudo enlazar el programa: $log")
        }
        return program
    }

    private fun compile(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw IllegalStateException("No se pudo compilar el shader: $log")
        }
        return shader
    }
}

/**
 * Los pasos (matrices de 4×5 por filas R, G, B y A, con el desplazamiento en la quinta columna, como los de
 * `FilterName.steps()`) como [MAX_STEPS] `mat4` por columnas para `uFromSteps`/`uToSteps`. Cada una hace
 * `rgb' = M · (r, g, b, 1)`, igual que `applySteps`; la fila y la columna del alfa no se usan, porque la salida es
 * opaca. Los pasos que faltan son la identidad, que con el color ya recortado no cambia nada.
 */
internal fun packSteps(steps: List<FloatArray>): FloatArray {
    require(steps.size <= MAX_STEPS) { "Como mucho $MAX_STEPS pasos de color, no ${steps.size}" }
    val out = FloatArray(MAX_STEPS * 16)
    for (k in 0 until MAX_STEPS) {
        val o = k * 16
        val m = steps.getOrNull(k)
        if (m == null) {
            out[o] = 1f; out[o + 5] = 1f; out[o + 10] = 1f; out[o + 15] = 1f
            continue
        }
        require(m.size == 20) { "Cada paso es una matriz de 4×5 (20 valores), no de ${m.size}" }
        for (row in 0 until 3) {
            out[o + row] = m[row * 5] // columna de r
            out[o + 4 + row] = m[row * 5 + 1] // columna de g
            out[o + 8 + row] = m[row * 5 + 2] // columna de b
            out[o + 12 + row] = m[row * 5 + 4] // desplazamiento
        }
        out[o + 15] = 1f
    }
    return out
}
