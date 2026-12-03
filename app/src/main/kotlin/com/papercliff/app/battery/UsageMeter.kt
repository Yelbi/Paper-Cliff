package com.papercliff.app.battery

import android.os.Process
import com.papercliff.app.core.Clock
import com.papercliff.app.data.UsageDao
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class HourUsage(val hourStart: Long, val cpuMs: Long, val changes: Int)

private const val HOUR_MS = 3_600_000L

/** Principio de la hora local en curso en [now]: las barras de Ajustes son horas del reloj del usuario. */
internal fun hourStart(now: Long): Long = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).truncatedTo(ChronoUnit.HOURS).toInstant().toEpochMilli()

/**
 * Anota por horas la CPU que gasta el proceso y los cambios de fondo. Una sola instancia por proceso: la CPU anterior
 * vive en memoria, así que la primera muestra solo fija la referencia y un proceso nuevo cuenta desde cero.
 */
class UsageMeter(
    private val dao: UsageDao,
    private val clock: Clock,
    private val cpu: () -> Long = Process::getElapsedCpuTime,
    private val procStart: () -> Long = Process::getStartElapsedRealtime,
) {
    private val lock = Mutex()
    private var lastCpu: Long? = null
    private var lastStart = 0L

    /** Suma a la hora en curso la CPU gastada desde la muestra anterior. */
    suspend fun sample() = lock.withLock {
        val now = cpu()
        val start = procStart()
        val before = lastCpu
        lastCpu = now
        val restarted = start != lastStart
        lastStart = start
        if (before == null) return@withLock
        val delta = if (restarted) now else now - before
        if (delta > 0) dao.add(hourStart(clock.now()), delta, 0)
    }

    suspend fun onChange() = lock.withLock { dao.add(hourStart(clock.now()), 0, 1) }

    /** Las últimas 24 horas (la actual y las 23 anteriores); se renueva al cambiar de hora. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun last24h(): Flow<List<HourUsage>> =
        flow { while (true) { emit(hourStart(clock.now())); delay(30_000) } }.distinctUntilChanged()
            .flatMapLatest { h -> dao.since(h - 23 * HOUR_MS).map { rows -> rows.map { HourUsage(it.hourStart, it.cpuMs, it.changes) } } }
}
