package com.papercliff.app

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.papercliff.app.data.EditRepository
import com.papercliff.app.data.PaperCliffDb
import com.papercliff.app.data.SettingsRepository

private val Context.settingsStore by preferencesDataStore(name = "settings")

/** Contenedor de dependencias a mano. Las tareas siguientes le añaden `val … by lazy`. */
class AppGraph(val context: Context) {
    val db: PaperCliffDb by lazy {
        Room.databaseBuilder(context.applicationContext, PaperCliffDb::class.java, "paper-cliff.db").build()
    }
    val edits: EditRepository by lazy { EditRepository(db) }
    val settings: SettingsRepository by lazy { SettingsRepository(context.applicationContext.settingsStore) }
    // `carousels` llega en la Tarea 9, junto con MediaStoreRepository.
}

fun Context.graph(): AppGraph = (applicationContext as PaperCliffApp).graph
