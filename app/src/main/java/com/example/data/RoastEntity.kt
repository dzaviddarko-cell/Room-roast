package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "roasts")
data class RoastEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val imagePath: String,
    val roastText: String,
    val styleScore: Int,
    val clutterLevel: String,
    val roomType: String,
    val roastTone: String,
    val timestamp: Long = System.currentTimeMillis()
)
