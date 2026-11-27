package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_history")
data class ChatEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val userMessage: String,
    val assistantResponse: String,
    val timestamp: Long = System.currentTimeMillis()
)
