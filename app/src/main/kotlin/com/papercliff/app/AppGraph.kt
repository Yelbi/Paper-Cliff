package com.papercliff.app

import android.content.Context
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.papercliff.app.battery.UsageMeter
import com.papercliff.app.core.SystemClockSource
import com.papercliff.app.data.CarouselRepository
import com.papercliff.app.data.EditRepository
import com.papercliff.app.data.PaperCliffDb
import com.papercliff.app.data.SettingsRepository
import com.papercliff.app.engine.EngineHub
import com.papercliff.app.media.MediaRepository
import com.papercliff.app.media.MediaStoreRepository

private val Context.settingsStore by preferencesDataStore(name = "settings")

/** Contenedor de dependencias a mano. Las tareas siguientes le añaden `val … by lazy`. */
class AppGraph(val context: Context) {
    val db: PaperCliffDb by lazy {
        Room.databaseBuilder(context.applicationContext, PaperCliffDb::class.java, "paper-cliff.db").build()
    }
    val edits: EditRepository by lazy { EditRepository(db) }
    val settings: SettingsRepository by lazy { SettingsRepository(context.applicationContext.settingsStore) }
    val media: MediaRepository by lazy { MediaStoreRepository(context) }
    val carousels: CarouselRepository by lazy { CarouselRepository(db, media, SystemClockSource) }
    val engineHub: EngineHub by lazy { EngineHub() }
    /** Una sola instancia por proceso: guarda en memoria la última CPU leída. */
    val usage: UsageMeter by lazy { UsageMeter(db.usage(), SystemClockSource) }
}

fun Context.graph(): AppGraph = (applicationContext as PaperCliffApp).graph
