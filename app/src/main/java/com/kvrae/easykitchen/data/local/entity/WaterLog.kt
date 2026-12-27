package com.kvrae.easykitchen.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A glass or bottle the user drank. */
@Entity(tableName = "water_log", indices = [Index("date")])
data class WaterLog(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    /** ISO-8601 date, e.g. 2026-12-23. */
    val date: String,
    val ml: Int,
    val createdAt: Long = 0,
)
