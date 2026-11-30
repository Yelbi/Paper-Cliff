package com.papercliff.app.data

import androidx.room.TypeConverter
import com.papercliff.app.domain.FilterName
import com.papercliff.app.domain.MediaKey
import com.papercliff.app.domain.Order
import com.papercliff.app.domain.Screen
import com.papercliff.app.domain.Target
import com.papercliff.app.domain.Transition

/** Los enums se guardan por nombre. */
class Converters {
    @TypeConverter fun targetToDb(v: Target): String = v.name
    @TypeConverter fun targetFromDb(v: String): Target = Target.valueOf(v)
    @TypeConverter fun orderToDb(v: Order): String = v.name
    @TypeConverter fun orderFromDb(v: String): Order = Order.valueOf(v)
    @TypeConverter fun transitionToDb(v: Transition): String = v.name
    @TypeConverter fun transitionFromDb(v: String): Transition = Transition.valueOf(v)
    @TypeConverter fun filterToDb(v: FilterName): String = v.name
    @TypeConverter fun filterFromDb(v: String): FilterName = FilterName.valueOf(v)
    @TypeConverter fun screenToDb(v: Screen): String = v.name
    @TypeConverter fun screenFromDb(v: String): Screen = Screen.valueOf(v)
}

/** Las claves de medios nunca contienen saltos de línea. */
internal fun List<MediaKey>.joinBag(): String = joinToString("\n") { it.value }

internal fun String.splitBag(): List<MediaKey> =
    if (isEmpty()) emptyList() else split("\n").map(::MediaKey)
