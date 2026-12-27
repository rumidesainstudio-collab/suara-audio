package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "audio_history")
data class AudioHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val voiceId: String,
    val voiceName: String,
    val languageCode: String,
    val languageLabel: String,
    val speed: Float,
    val pitch: Float,
    val providerId: String,
    val providerLabel: String,
    val audioPath: String,
    val fileExtension: String,
    val mimeType: String,
    val durationMs: Long,
    val isExported: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
