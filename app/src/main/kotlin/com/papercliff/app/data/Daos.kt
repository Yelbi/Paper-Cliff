package com.papercliff.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface CarouselDao {
    @Query("SELECT * FROM carousel ORDER BY id") fun observeAll(): Flow<List<CarouselEntity>>
    @Query("SELECT * FROM carousel_item ORDER BY carousel_id, position") fun observeItems(): Flow<List<CarouselItemEntity>>
    @Query("SELECT * FROM carousel WHERE id = :id") suspend fun get(id: Long): CarouselEntity?
    @Query("SELECT * FROM carousel_item WHERE carousel_id = :id ORDER BY position") suspend fun items(id: Long): List<CarouselItemEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(c: CarouselEntity): Long
    @Insert suspend fun insertItems(items: List<CarouselItemEntity>)
    @Query("DELETE FROM carousel_item WHERE carousel_id = :id") suspend fun clearItems(id: Long)
    @Query("DELETE FROM carousel WHERE id = :id") suspend fun delete(id: Long)
    @Query("SELECT created_at FROM carousel WHERE id = :id") suspend fun createdAt(id: Long): Long?
}

@Dao
interface AssignmentDao {
    @Query("SELECT * FROM screen_assignment") fun observeAll(): Flow<List<ScreenAssignmentEntity>>
    @Query("SELECT * FROM screen_assignment") suspend fun all(): List<ScreenAssignmentEntity>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(a: ScreenAssignmentEntity)
    @Query("UPDATE screen_assignment SET carousel_id = NULL, fixed_media_key = NULL WHERE carousel_id = :id")
    suspend fun clearCarousel(id: Long)
}

@Dao
interface RotationDao {
    @Query("SELECT * FROM rotation_state") fun observeAll(): Flow<List<RotationStateEntity>>
    @Query("SELECT * FROM rotation_state WHERE carousel_id = :id") suspend fun get(id: Long): RotationStateEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(s: RotationStateEntity)
    @Query("DELETE FROM rotation_state WHERE carousel_id = :id") suspend fun delete(id: Long)
    @Query("UPDATE rotation_state SET last_change_at = :now WHERE carousel_id IN (:ids)")
    suspend fun resetClock(ids: Set<Long>, now: Long)
}

@Dao
interface EditDao {
    @Query("SELECT * FROM media_edit WHERE media_key = :key") suspend fun get(key: String): MediaEditEntity?
    @Query("SELECT * FROM media_edit WHERE media_key = :key") fun observe(key: String): Flow<MediaEditEntity?>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun put(e: MediaEditEntity)
}

@Dao
interface UsageDao {
    @Query("INSERT OR IGNORE INTO usage_hour(hour_start, cpu_ms, changes) VALUES(:hourStart, 0, 0)")
    suspend fun ensure(hourStart: Long)

    @Query("UPDATE usage_hour SET cpu_ms = cpu_ms + :cpuMs, changes = changes + :changes WHERE hour_start = :hourStart")
    suspend fun bump(hourStart: Long, cpuMs: Long, changes: Int)

    /** Suma a la fila de esa hora o la crea. */
    @Transaction
    suspend fun add(hourStart: Long, cpuMs: Long, changes: Int) {
        ensure(hourStart)
        bump(hourStart, cpuMs, changes)
    }

    @Query("SELECT * FROM usage_hour WHERE hour_start >= :fromHour ORDER BY hour_start")
    fun since(fromHour: Long): Flow<List<UsageHourEntity>>
}
