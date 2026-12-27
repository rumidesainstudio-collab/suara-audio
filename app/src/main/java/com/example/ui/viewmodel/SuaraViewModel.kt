package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.audio.AudioExportManager
import com.example.data.audio.AudioPlayerManager
import com.example.data.audio.PlaybackState
import com.example.data.local.AppDatabase
import com.example.data.local.AudioHistoryEntity
import com.example.data.local.ProviderPreferences
import com.example.data.model.EmotionPreset
import com.example.data.model.LanguageOption
import com.example.data.model.ProviderConfig
import com.example.data.model.ProxyUpstream
import com.example.data.model.StudioCatalog
import com.example.data.model.SynthesisRequest
import com.example.data.model.TtsProviderType
import com.example.data.model.VoicePreset
import com.example.data.repository.SuaraRepository
import com.example.ui.state.GenerationStatus
import com.example.ui.state.SuaraUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SuaraViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SuaraRepository(
        context = application.applicationContext,
        historyDao = AppDatabase.getInstance(application).audioHistoryDao(),
        providerPreferences = ProviderPreferences(application)
    )
    private val audioPlayer = AudioPlayerManager()

    private val _uiState = MutableStateFlow(SuaraUiState())
    val uiState: StateFlow<SuaraUiState> = _uiState.asStateFlow()

    val playbackState: StateFlow<PlaybackState> = audioPlayer.state

    val historyItems: StateFlow<List<AudioHistoryEntity>> = repository.historyFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    private var proxyDraftInitialized = false

    init {
        viewModelScope.launch {
            repository.providerConfigFlow.collect { config ->
                _uiState.update { state ->
                    val nextDraft = if (!proxyDraftInitialized) {
                        proxyDraftInitialized = true
                        config.proxyUrl
                    } else {
                        state.proxyUrlDraft
                    }
                    state.copy(
                        providerConfig = config,
                        proxyUrlDraft = nextDraft
                    )
                }
            }
        }
    }

    fun onScriptChange(newText: String) {
        val trimmed = newText.take(StudioCatalog.MAX_TEXT_LENGTH)
        _uiState.update {
            it.copy(
                scriptText = trimmed,
                generationStatus = if (it.generationStatus is GenerationStatus.Error) {
                    GenerationStatus.Idle
                } else {
                    it.generationStatus
                }
            )
        }
    }

    fun insertSampleText() {
        _uiState.update { state ->
            state.copy(
                scriptText = state.selectedLanguage.sampleText,
                generationStatus = GenerationStatus.Idle
            )
        }
    }

    fun clearScript() {
        _uiState.update { it.copy(scriptText = "", generationStatus = GenerationStatus.Idle) }
    }

    fun onLanguageSelected(language: LanguageOption) {
        _uiState.update { it.copy(selectedLanguage = language) }
    }

    fun onVoiceSelected(voice: VoicePreset) {
        _uiState.update { it.copy(selectedVoice = voice) }
    }

    fun onEmotionSelected(emotion: EmotionPreset) {
        _uiState.update { it.copy(selectedEmotion = emotion) }
    }

    fun onSpeedChange(speed: Float) {
        _uiState.update { it.copy(speed = speed.coerceIn(0.6f, 1.8f)) }
    }

    fun onPitchChange(pitch: Float) {
        _uiState.update { it.copy(pitch = pitch.coerceIn(0.7f, 1.3f)) }
    }

    fun resetVoiceTuning() {
        _uiState.update {
            it.copy(speed = 1.0f, pitch = 1.0f, selectedEmotion = EmotionPreset.NATURAL)
        }
    }

    fun generateAudio() {
        val snapshot = _uiState.value
        val text = snapshot.scriptText.trim()
        if (text.isEmpty()) {
            _uiState.update {
                it.copy(generationStatus = GenerationStatus.Error("Masukkan teks terlebih dahulu sebelum menghasilkan audio."))
            }
            return
        }
        if (snapshot.generationStatus is GenerationStatus.Generating) return

        viewModelScope.launch {
            _uiState.update { it.copy(generationStatus = GenerationStatus.Generating) }
            val request = SynthesisRequest(
                text = text,
                language = snapshot.selectedLanguage,
                voice = snapshot.selectedVoice,
                speed = snapshot.speed,
                pitch = snapshot.pitch,
                providerType = snapshot.providerConfig.providerType,
                proxyUrl = snapshot.providerConfig.proxyUrl,
                proxyUpstream = snapshot.providerConfig.proxyUpstream,
                emotion = snapshot.selectedEmotion
            )
            repository.generateAndSave(request)
                .onSuccess { outcome ->
                    _uiState.update {
                        it.copy(
                            generationStatus = GenerationStatus.Success(notice = outcome.result.noticeMessage),
                            activeAudio = outcome.entry,
                            snackbarMessage = outcome.result.noticeMessage ?: "Audio berhasil dibuat!"
                        )
                    }
                    audioPlayer.playFile(outcome.entry.id, outcome.entry.audioPath)
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            generationStatus = GenerationStatus.Error(
                                error.localizedMessage ?: "Gagal menghasilkan audio. Silakan coba lagi."
                            )
                        )
                    }
                }
        }
    }

    fun togglePlay(item: AudioHistoryEntity) {
        _uiState.update { it.copy(activeAudio = item) }
        audioPlayer.togglePlay(item.id, item.audioPath)
    }

    fun seekTo(positionMs: Long) {
        audioPlayer.seekTo(positionMs)
    }

    fun saveAndSupport(item: AudioHistoryEntity) {
        if (_uiState.value.isExporting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val exportResult = repository.exportAudio(item)
            val context = getApplication<Application>().applicationContext
            val opened = AudioExportManager.openSociaBuzz(context)

            exportResult
                .onSuccess { savedPath ->
                    val supportSuffix = if (opened) {
                        " Membuka SociaBuzz…"
                    } else {
                        " Kunjungi sociabuzz.com/rumislow/tribe untuk mendukung."
                    }
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            activeAudio = if (it.activeAudio?.id == item.id) item.copy(isExported = true) else it.activeAudio,
                            snackbarMessage = "Tersimpan di $savedPath.$supportSuffix"
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isExporting = false,
                            snackbarMessage = "Gagal menyimpan audio: ${error.localizedMessage ?: "Kesalahan penyimpanan"}"
                        )
                    }
                }
        }
    }

    fun openSociaBuzzOnly() {
        val opened = AudioExportManager.openSociaBuzz(getApplication<Application>().applicationContext)
        if (!opened) {
            _uiState.update {
                it.copy(snackbarMessage = "Tidak ada browser ditemukan untuk membuka SociaBuzz.")
            }
        }
    }

    fun deleteHistoryItem(item: AudioHistoryEntity) {
        viewModelScope.launch {
            audioPlayer.stopIfPlaying(item.audioPath)
            repository.deleteHistoryItem(item)
            _uiState.update { state ->
                state.copy(
                    activeAudio = if (state.activeAudio?.id == item.id) null else state.activeAudio,
                    snackbarMessage = "Audio dihapus dari riwayat lokal."
                )
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            audioPlayer.stop()
            repository.clearAllHistory()
            _uiState.update {
                it.copy(
                    activeAudio = null,
                    snackbarMessage = "Seluruh riwayat audio lokal telah dihapus."
                )
            }
        }
    }

    fun onProviderTypeSelected(providerType: TtsProviderType) {
        viewModelScope.launch {
            val next = _uiState.value.providerConfig.copy(providerType = providerType)
            repository.saveProviderConfig(next)
            _uiState.update {
                it.copy(
                    providerConfig = next,
                    snackbarMessage = "Provider aktif: ${providerType.displayName}"
                )
            }
        }
    }

    fun onProxyUpstreamSelected(upstream: ProxyUpstream) {
        viewModelScope.launch {
            val next = _uiState.value.providerConfig.copy(proxyUpstream = upstream)
            repository.saveProviderConfig(next)
            _uiState.update { it.copy(providerConfig = next) }
        }
    }

    fun onProxyUrlDraftChange(url: String) {
        _uiState.update { it.copy(proxyUrlDraft = url) }
    }

    fun saveProxyConfig() {
        val draft = _uiState.value.proxyUrlDraft.trim()
        val isValid = draft.isEmpty() || draft.startsWith("https://", ignoreCase = true)
        if (!isValid) {
            _uiState.update {
                it.copy(snackbarMessage = "Gunakan URL HTTPS yang valid (mis. https://api.domainmu.com/v1/tts).")
            }
            return
        }
        viewModelScope.launch {
            val next = _uiState.value.providerConfig.copy(proxyUrl = draft)
            repository.saveProviderConfig(next)
            _uiState.update {
                it.copy(
                    providerConfig = next,
                    snackbarMessage = "Konfigurasi provider berhasil disimpan."
                )
            }
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    override fun onCleared() {
        audioPlayer.release()
        repository.release()
        super.onCleared()
    }
}
