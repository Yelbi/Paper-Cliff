package com.papercliff.sonda

import android.Manifest
import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowInsets
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.content.FileProvider

/** Pantalla de control de la sonda: datos del teléfono, interruptores de cada experimento y registro. */
class ControlActivity : Activity() {

    private lateinit var info: TextView
    private lateinit var logView: TextView
    private lateinit var planBButton: Button
    private lateinit var colorsButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (16 * resources.displayMetrics.density).toInt()
        val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        info = TextView(this).apply { textSize = 14f }
        column.addView(info)

        column.addView(button("Activar como fondo") { activate() })
        planBButton = button("") {
            SondaPrefs.setPlanB(this, !SondaPrefs.planB(this))
            refresh()
        }
        column.addView(planBButton)
        colorsButton = button("") {
            val next = if (SondaPrefs.colorsMode(this) == ColorsMode.AL_MOMENTO) ColorsMode.AL_APAGAR else ColorsMode.AL_MOMENTO
            SondaPrefs.setColorsMode(this, next)
            refresh()
        }
        column.addView(colorsButton)
        column.addView(button("Permiso de ubicación aproximada") {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION), REQ_LOCATION)
        })
        column.addView(button("Permiso de ubicación precisa") {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION), REQ_LOCATION)
        })
        column.addView(button("Exportar registro") { export() })
        column.addView(button("Borrar registro") {
            SondaLog.clear(this)
            refresh()
        })
        column.addView(button("Refrescar") { refresh() })

        logView = TextView(this).apply {
            typeface = Typeface.MONOSPACE
            textSize = 11f
            setTextIsSelectable(true)
        }
        column.addView(logView)

        val scroll = ScrollView(this).apply { addView(column) }
        scroll.setOnApplyWindowInsetsListener { v, insets ->
            if (Build.VERSION.SDK_INT >= 30) {
                val b = insets.getInsets(WindowInsets.Type.systemBars())
                v.setPadding(b.left + pad, b.top + pad, b.right + pad, b.bottom + pad)
            } else {
                @Suppress("DEPRECATION")
                v.setPadding(insets.systemWindowInsetLeft + pad, insets.systemWindowInsetTop + pad, insets.systemWindowInsetRight + pad, insets.systemWindowInsetBottom + pad)
            }
            insets
        }
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        refresh()
    }

    private fun button(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        setOnClickListener { onClick() }
    }

    private fun refresh() {
        val launcher = packageManager.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
            PackageManager.MATCH_DEFAULT_ONLY,
        )?.activityInfo?.packageName ?: "desconocido"
        val wallpaper = WallpaperManager.getInstance(this).wallpaperInfo?.packageName ?: "fondo fijo"
        val coarse = checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val fine = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        info.text = buildString {
            appendLine("${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Fondos animados: ${if (packageManager.hasSystemFeature(PackageManager.FEATURE_LIVE_WALLPAPER)) "sí" else "NO"}")
            appendLine("Lanzador: $launcher")
            appendLine("Fondo actual: $wallpaper")
            append("Ubicación: ${if (fine) "precisa" else if (coarse) "aproximada" else "sin permiso"}")
        }
        planBButton.text = "Plan B: ${if (SondaPrefs.planB(this)) "sí" else "no"}"
        colorsButton.text = "Colores: ${if (SondaPrefs.colorsMode(this) == ColorsMode.AL_MOMENTO) "al momento" else "al apagar"}"
        logView.text = SondaLog.tail(this, 150).joinToString("\n")
    }

    private fun activate() {
        val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
            .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(this, SondaWallpaperService::class.java))
        startActivity(intent)
    }

    private fun export() {
        val file = SondaLog.file(this)
        if (!file.exists()) {
            logView.text = "El registro está vacío."
            return
        }
        val uri = FileProvider.getUriForFile(this, "$packageName.archivos", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .putExtra(Intent.EXTRA_SUBJECT, "Registro de la Sonda (${Build.MANUFACTURER} ${Build.MODEL})")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        startActivity(Intent.createChooser(send, "Exportar registro"))
    }

    private companion object {
        const val REQ_LOCATION = 1
    }
}
