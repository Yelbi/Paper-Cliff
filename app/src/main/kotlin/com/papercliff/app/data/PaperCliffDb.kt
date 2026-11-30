package com.papercliff.app.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        CarouselEntity::class, CarouselItemEntity::class, MediaEditEntity::class,
        ScreenAssignmentEntity::class, RotationStateEntity::class, UsageHourEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class PaperCliffDb : RoomDatabase() {
    abstract fun carousels(): CarouselDao
    abstract fun assignments(): AssignmentDao
    abstract fun rotations(): RotationDao
    abstract fun edits(): EditDao
    abstract fun usage(): UsageDao
}
