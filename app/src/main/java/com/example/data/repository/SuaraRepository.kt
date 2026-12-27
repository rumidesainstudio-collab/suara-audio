package com.example.data.repository

import android.content.Context
import com.example.data.audio.AudioExportManager
import com.example.data.local.AudioHistoryDao
import com.example.data.local.AudioHistoryEntity
import com.example.data.local.ProviderPreferences
import com.example.data.model.ProviderConfig
import com.example.data.model.SynthesisRequest
import com.example.data.model.SynthesisResult
import com.example.data.model.TtsProviderType
import com.example.data.tts.AndroidTtsProvider
import com.example.data.tts.CustomProxyTtsProvider
import com.example.data.tts.FirebaseAiTtsPlaceholder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

data class GenerationOutcome(
    val entry: AudioHistoryEntity,
    val result: SynthesisResult
)

class SuaraRepository(
    private val context: Context,
    private val historyDao: AudioHistoryDao,
    private val providerPreferences: ProviderPreferences
) {
    private val localProvider = AndroidTtsProvider(context)
    private val geminiPlaceholderProvider = FirebaseAiTtsPlaceholder(localProvider)
    private val proxyProvider = CustomProxyTtsProvider(context)

    val historyFlow: Flow<List<AudioHistoryEntity>> = historyDao.observeHistory()
    val providerConfigFlow: Flow<ProviderConfig> = providerPreferences.configFlow

    suspend fun saveProviderConfig(config: ProviderConfig) {
        providerPreferences.saveConfig(config)
    }

    suspend fun generateAndSave(request: SynthesisRequest): Result<GenerationOutcome> {
        val activeProvider = when (request.providerType) {
            TtsProviderType.LOCAL_ANDROID -> localProvider
            TtsProviderType.GEMINI_CLOUD_PLACEHOLDER -> geminiPlaceholderProvider
            TtsProviderType.CUSTOM_PROXY -> proxyProvider
        }

        val synthResult = activeProvider.synthesize(request)
        return synthResult.mapCatching { result ->
            val entity = AudioHistoryEntity(
                text = request.text,
                voiceId = request.voice.id,
                voiceName = request.voice.name,
                languageCode = request.language.code,
                languageLabel = request.language.label,
                speed = request.speed,
                pitch = request.pitch,
                providerId = result.providerUsed.id,
                providerLabel = result.providerLabel,
                audioPath = result.audioPath,
                fileExtension = result.fileExtension,
                mimeType = result.mimeType,
                durationMs = result.durationMs
            )
            val insertedId = historyDao.insert(entity)
            GenerationOutcome(
                entry = entity.copy(id = insertedId),
                result = result
            )
        }
    }

    suspend fun exportAudio(entry: AudioHistoryEntity): Result<String> {
        val result = AudioExportManager.saveToDeviceDownloads(
            context = context,
            sourcePath = entry.audioPath,
            voiceName = entry.voiceName,
            fileExtension = entry.fileExtension,
            mimeType = entry.mimeType
        )
        if (result.isSuccess) {
            historyDao.markExported(entry.id)
        }
        return result
    }

    suspend fun deleteHistoryItem(entry: AudioHistoryEntity) {
        withContext(Dispatchers.IO) {
            runCatching { File(entry.audioPath).delete() }
        }
        historyDao.deleteById(entry.id)
    }

    suspend fun clearAllHistory() {
        val paths = historyDao.getAllAudioPaths()
        withContext(Dispatchers.IO) {
            paths.forEach { path -> runCatching { File(path).delete() } }
        }
        historyDao.deleteAll()
    }

    fun release() {
        localProvider.release()
    }
}
