package com.kvrae.easykitchen.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** One "I cooked this" entry. Recipe name/image/cuisine are snapshotted so history survives catalogue changes. */
@Entity(tableName = "cook_log", indices = [Index("mealId"), Index("cookedOn")])
data class CookLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val mealId: String,
    val mealName: String,
    val image: String? = null,
    val category: String? = null,
    val area: String? = null,
    /** ISO-8601 date the meal was cooked. */
    val cookedOn: String,
    /** 1-5 stars, or null if not rated. */
    val rating: Int? = null,
    val note: String? = null,
    val createdAt: Long = 0,
)
