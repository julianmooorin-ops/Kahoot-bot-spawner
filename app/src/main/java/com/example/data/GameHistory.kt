package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "game_history")
data class GameHistory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val gamePin: String,
    val botCount: Int,
    val botNamePrefix: String,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String,
    val logs: String
)
