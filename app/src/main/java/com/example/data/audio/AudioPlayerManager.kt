package com.example.data.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class PlaybackState(
    val activeItemId: Long? = null,
    val activePath: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val error: String? = null
)

class AudioPlayerManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    fun togglePlay(itemId: Long, audioPath: String) {
        val current = _state.value
        if (current.activePath == audioPath && mediaPlayer != null) {
            if (current.isPlaying) {
                pause()
            } else {
                resume()
            }
            return
        }
        playFile(itemId, audioPath)
    }

    fun playFile(itemId: Long, audioPath: String) {
        val file = File(audioPath)
        if (!file.exists()) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    error = "File audio lokal tidak ditemukan."
                )
            }
            return
        }

        stopInternal()
        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(audioPath)
                prepare()
                setOnCompletionListener {
                    stopProgressPolling()
                    _state.update { st ->
                        st.copy(
                            isPlaying = false,
                            positionMs = st.durationMs
                        )
                    }
                }
                setOnErrorListener { _, _, _ ->
                    stopProgressPolling()
                    _state.update { st ->
                        st.copy(
                            isPlaying = false,
                            error = "Terjadi kendala saat memutar audio."
                        )
                    }
                    true
                }
            }
            mediaPlayer = player
            val duration = player.duration.toLong().coerceAtLeast(0L)
            player.start()
            _state.value = PlaybackState(
                activeItemId = itemId,
                activePath = audioPath,
                isPlaying = true,
                positionMs = 0L,
                durationMs = duration,
                error = null
            )
            startProgressPolling()
        } catch (e: Exception) {
            stopInternal()
            _state.value = PlaybackState(
                error = e.localizedMessage ?: "Gagal membuka file audio."
            )
        }
    }

    fun pause() {
        mediaPlayer?.let { player ->
            if (player.isPlaying) {
                player.pause()
            }
            stopProgressPolling()
            _state.update {
                it.copy(
                    isPlaying = false,
                    positionMs = player.currentPosition.toLong().coerceAtLeast(0L)
                )
            }
        }
    }

    fun resume() {
        mediaPlayer?.let { player ->
            if (player.currentPosition >= player.duration && player.duration > 0) {
                player.seekTo(0)
            }
            player.start()
            _state.update { it.copy(isPlaying = true, error = null) }
            startProgressPolling()
        }
    }

    fun seekTo(positionMs: Long) {
        mediaPlayer?.let { player ->
            val clamped = positionMs.coerceIn(0L, player.duration.toLong().coerceAtLeast(0L))
            player.seekTo(clamped.toInt())
            _state.update { it.copy(positionMs = clamped) }
        }
    }

    fun stopIfPlaying(audioPath: String) {
        if (_state.value.activePath == audioPath) {
            stop()
        }
    }

    fun stop() {
        stopInternal()
        _state.value = PlaybackState()
    }

    private fun stopInternal() {
        stopProgressPolling()
        mediaPlayer?.let {
            runCatching { it.stop() }
            runCatching { it.release() }
        }
        mediaPlayer = null
    }

    private fun startProgressPolling() {
        stopProgressPolling()
        progressJob = scope.launch {
            while (true) {
                val player = mediaPlayer
                if (player != null && player.isPlaying) {
                    _state.update {
                        it.copy(
                            positionMs = player.currentPosition.toLong().coerceAtLeast(0L),
                            durationMs = player.duration.toLong().coerceAtLeast(it.durationMs)
                        )
                    }
                }
                delay(100L)
            }
        }
    }

    private fun stopProgressPolling() {
        progressJob?.cancel()
        progressJob = null
    }

    fun release() {
        stopInternal()
    }
}
