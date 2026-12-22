package com.kvrae.easykitchen.data.local.converters

import androidx.room.TypeConverter
import com.kvrae.easykitchen.data.remote.dto.RecipeCredit
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class MealTypeConverters {
    @TypeConverter
    fun fromList(list: List<String>): String {
        return Json.encodeToString(list)
    }

    @TypeConverter
    fun toList(value: String): List<String> {
        return Json.decodeFromString(value)
    }

    @TypeConverter
    fun fromCredit(credit: RecipeCredit?): String? = credit?.let { Json.encodeToString(it) }

    @TypeConverter
    fun toCredit(value: String?): RecipeCredit? = value?.let { Json.decodeFromString(it) }
}
