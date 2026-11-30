package com.papercliff.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.papercliff.app.domain.FilterName
import com.papercliff.app.domain.Order
import com.papercliff.app.domain.Screen
import com.papercliff.app.domain.Target
import com.papercliff.app.domain.Transition

@Entity(tableName = "carousel")
data class CarouselEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val target: Target,
    @ColumnInfo(name = "interval_min") val intervalMin: Int,
    @ColumnInfo(name = "order_mode") val orderMode: Order,
    val transition: Transition,
    @ColumnInfo(name = "trig_unlock") val trigUnlock: Boolean,
    @ColumnInfo(name = "trig_double_tap") val trigDoubleTap: Boolean,
    @ColumnInfo(name = "trig_charge") val trigCharge: Boolean,
    @ColumnInfo(name = "wait_screen_off") val waitScreenOff: Boolean,
    @ColumnInfo(name = "blur_on_home") val blurOnHome: Boolean,
    @ColumnInfo(name = "album_kind") val albumKind: String?,
    @ColumnInfo(name = "album_bucket_id") val albumBucketId: Long?,
    @ColumnInfo(name = "album_name") val albumName: String?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
    tableName = "carousel_item",
    foreignKeys = [ForeignKey(
        entity = CarouselEntity::class,
        parentColumns = ["id"],
        childColumns = ["carousel_id"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("carousel_id")],
)
data class CarouselItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "carousel_id") val carouselId: Long,
    val position: Int,
    @ColumnInfo(name = "media_key") val mediaKey: String,
)

@Entity(tableName = "media_edit")
data class MediaEditEntity(
    @PrimaryKey @ColumnInfo(name = "media_key") val mediaKey: String,
    val filter: FilterName,
    @ColumnInfo(name = "blur_px") val blurPx: Int,
    @ColumnInfo(name = "dim_pct") val dimPct: Int,
    @ColumnInfo(name = "zoom_pct") val zoomPct: Int,
    @ColumnInfo(name = "pan_x") val panX: Float,
    @ColumnInfo(name = "pan_y") val panY: Float,
)

@Entity(tableName = "screen_assignment")
data class ScreenAssignmentEntity(
    @PrimaryKey val screen: Screen,
    @ColumnInfo(name = "carousel_id") val carouselId: Long?,
    @ColumnInfo(name = "fixed_media_key") val fixedMediaKey: String?,
)

@Entity(tableName = "rotation_state")
data class RotationStateEntity(
    @PrimaryKey @ColumnInfo(name = "carousel_id") val carouselId: Long,
    val cycle: Int,
    val idx: Int,
    @ColumnInfo(name = "last_change_at") val lastChangeAt: Long,
    @ColumnInfo(name = "temp_media_key") val tempMediaKey: String?,
    val bag: String,
)

@Entity(tableName = "usage_hour")
data class UsageHourEntity(
    @PrimaryKey @ColumnInfo(name = "hour_start") val hourStart: Long,
    @ColumnInfo(name = "cpu_ms") val cpuMs: Long,
    val changes: Int,
)
