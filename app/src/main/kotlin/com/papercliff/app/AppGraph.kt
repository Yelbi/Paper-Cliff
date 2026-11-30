package com.papercliff.app

import android.content.Context

/** Contenedor de dependencias a mano. Las tareas siguientes le añaden `val … by lazy`. */
class AppGraph(val context: Context)

fun Context.graph(): AppGraph = (applicationContext as PaperCliffApp).graph
