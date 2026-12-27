package com.example.ui.state

import com.example.data.local.AudioHistoryEntity
import com.example.data.model.EmotionPreset
import com.example.data.model.LanguageOption
import com.example.data.model.ProviderConfig
import com.example.data.model.StudioCatalog
import com.example.data.model.VoicePreset

enum class StudioDestination(val route: String) {
    STUDIO("studio"),
    HISTORY("history"),
    PROVIDER("provider")
}

sealed interface GenerationStatus {
    data object Idle : GenerationStatus
    data object Generating : GenerationStatus
    data class Success(val notice: String? = null) : GenerationStatus
    data class Error(val message: String) : GenerationStatus
}

data class SuaraUiState(
    val scriptText: String = "",
    val selectedLanguage: LanguageOption = StudioCatalog.languages.first(),
    val selectedVoice: VoicePreset = StudioCatalog.voices.first(),
    val selectedEmotion: EmotionPreset = EmotionPreset.NATURAL,
    val speed: Float = 1.0f,
    val pitch: Float = 1.0f,
    val generationStatus: GenerationStatus = GenerationStatus.Idle,
    val activeAudio: AudioHistoryEntity? = null,
    val isExporting: Boolean = false,
    val providerConfig: ProviderConfig = ProviderConfig(),
    val proxyUrlDraft: String = "",
    val snackbarMessage: String? = null
)

fun formatTimeMs(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L) / 1000L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}

fun formatRelativeDate(timestampMs: Long): String {
    val diffMs = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val minutes = diffMs / 60_000L
    val hours = diffMs / 3_600_000L
    val days = diffMs / 86_400_000L
    return when {
        minutes < 1L -> "Baru saja"
        minutes < 60L -> "$minutes mnt lalu"
        hours < 24L -> "$hours jam lalu"
        days == 1L -> "Kemarin"
        else -> "$days hari lalu"
    }
}
