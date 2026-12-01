package com.papercliff.app.testing

import android.graphics.BitmapFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import com.papercliff.app.data.CarouselRepository
import com.papercliff.app.data.PaperCliffDb
import com.papercliff.app.data.RotationStateEntity
import com.papercliff.app.data.ScreenAssignmentEntity
import com.papercliff.app.data.Settings
import com.papercliff.app.data.joinBag
import com.papercliff.app.domain.Carousel
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Order
import com.papercliff.app.domain.Rhythm
import com.papercliff.app.domain.RotationState
import com.papercliff.app.domain.Screen
import com.papercliff.app.domain.ScreenAssignment
import com.papercliff.app.engine.EngineStatus
import com.papercliff.app.ui.home.HomeInputs
import java.time.LocalDateTime
import java.time.ZoneId

/** El `state` inicial del prototipo (`design/fase1-referencia.dc.html`): carruseles, asignaciones, rotaciones y reloj. */
object DemoState {
    const val COSTA = 1L
    const val CALMA = 2L
    const val CIUDAD = 3L
    const val NOCHE = 4L
    const val ACANTILADOS = 5L

    private fun keys(vararg ids: Int) = ids.map { MediaKey("demo:$it") }

    val carousels = listOf(
        Carousel(COSTA, "Costa al amanecer", items = keys(1050, 1057, 1055, 1049, 16, 1041, 1061, 13, 1015, 1052, 14, 1051), rhythm = Rhythm(10, Order.RANDOM)),
        Carousel(CALMA, "Calma", items = keys(1056, 1068, 1081, 1064, 1021, 1000)),
        Carousel(CIUDAD, "Ciudad", items = keys(1031, 1048, 1067, 1075, 1076, 1047, 1078, 1029)),
        Carousel(NOCHE, "Noche", items = keys(1022, 1042, 1019, 1079, 1038, 1045)),
        Carousel(ACANTILADOS, "Acantilados", items = keys(1043, 1052, 1015, 1050, 1057, 1061)),
    )

    /** 2025-11-27 09:41, un jueves: «jueves, 27 nov» como en las capturas. */
    val now: Long = LocalDateTime.of(2025, 11, 27, 9, 41).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    val assignments: Map<Screen, ScreenAssignment> = mapOf(
        Screen.LOCK to ScreenAssignment.CarouselRef(COSTA),
        Screen.HOME to ScreenAssignment.CarouselRef(CALMA),
    )

    // Bolsa en el mismo orden que la lista; quedan 462 s de los 600.
    val rotations: Map<Long, RotationState> = mapOf(
        COSTA to RotationState(COSTA, 0, 3, now - 138_000, null, carousels[0].items),
        CALMA to RotationState(CALMA, 0, 1, now - 138_000, null, carousels[1].items),
    )

    internal fun inputs(target: Screen = Screen.LOCK, engine: EngineStatus = EngineStatus(active = true)) =
        HomeInputs(carousels, assignments, rotations, Settings(), engine, target, wallpaperActive = true)

    /** Escribe el estado en una base de datos de pruebas. */
    suspend fun seed(db: PaperCliffDb, repo: CarouselRepository) {
        carousels.forEach { repo.save(it) }
        assignments.forEach { (screen, a) -> db.assignments().put(ScreenAssignmentEntity(screen, (a as ScreenAssignment.CarouselRef).carouselId, null)) }
        rotations.values.forEach { db.rotations().put(RotationStateEntity(it.carouselId, it.cycle, it.index, it.lastChangeAt, null, it.bag.joinBag())) }
    }
}

/** Pinta `demo:<id>` desde `src/test/resources/demo/<id>.webp` (copia de `design/img/`). */
val demoPainter: @Composable (MediaKey) -> Painter = { key ->
    remember(key) {
        val id = key.value.removePrefix("demo:")
        val bmp = checkNotNull(DemoState::class.java.getResourceAsStream("/demo/$id.webp")) { "Falta demo/$id.webp" }.use(BitmapFactory::decodeStream)
        BitmapPainter(bmp.asImageBitmap())
    }
}
