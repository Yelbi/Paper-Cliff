package com.papercliff.app.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.papercliff.app.graph

/** El botón del widget. No exportado: solo lo lanza el `PendingIntent` explícito del propio widget. */
class SkipReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        context.graph().engineHub.skip()
    }
}
