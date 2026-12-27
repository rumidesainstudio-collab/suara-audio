package com.example.data.tts

import android.content.Context
import android.media.MediaMetadataRetriever
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.data.model.EmotionPreset
import com.example.data.model.SynthesisRequest
import com.example.data.model.SynthesisResult
import com.example.data.model.TtsProviderType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume

class AndroidTtsProvider(private val context: Context) : TtsProvider {
    private val initMutex = Mutex()
    private val synthMutex = Mutex()
    private var tts: TextToSpeech? = null
    private var isInitialized = false

    private suspend fun ensureInitialized(): TextToSpeech = initMutex.withLock {
        val current = tts
        if (current != null && isInitialized) {
            return current
        }

        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { continuation ->
                var engineRef: TextToSpeech? = null
                engineRef = TextToSpeech(context.applicationContext) { status ->
                    if (status == TextToSpeech.SUCCESS && engineRef != null) {
                        tts = engineRef
                        isInitialized = true
                        if (continuation.isActive) {
                            continuation.resume(engineRef!!)
                        }
                    } else {
                        engineRef?.shutdown()
                        if (continuation.isActive) {
                            continuation.resumeWith(
                                Result.failure(
                                    IllegalStateException(
                                        "Mesin Text-to-Speech perangkat gagal diinisialisasi. Pastikan Google Speech Services aktif."
                                    )
                                )
                            )
                        }
                    }
                }
                continuation.invokeOnCancellation {
                    if (!isInitialized) {
                        engineRef?.shutdown()
                    }
                }
            }
        }
    }

    override suspend fun synthesize(request: SynthesisRequest): Result<SynthesisResult> =
        synthMutex.withLock {
            try {
                val engine = ensureInitialized()
                val audioDir = File(context.filesDir, "generated_audio").apply { mkdirs() }
                val fileName = "suara_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.wav"
                val outputFile = File(audioDir, fileName)

                val langStatus = engine.isLanguageAvailable(request.language.locale)
                if (langStatus == TextToSpeech.LANG_MISSING_DATA || langStatus == TextToSpeech.LANG_NOT_SUPPORTED) {
                    return@withLock Result.failure(
                        IllegalStateException(
                            "Suara offline ${request.language.label} belum tersedia. Unduh paket bahasa di pengaturan Text-to-Speech Android."
                        )
                    )
                }

                engine.language = request.language.locale
                if (!selectMatchingVoice(engine, request.language.locale, request.voice.id)) {
                    return@withLock Result.failure(
                        IllegalStateException(
                            "Tidak ada suara offline untuk ${request.language.label}. Unduh suara tersebut di pengaturan Text-to-Speech Android."
                        )
                    )
                }

                val effectiveRate = request.emotion.adjustedSpeechRate(
                    request.speed + request.voice.defaultSpeedOffset
                )
                val effectivePitch = request.emotion.adjustedPitch(
                    request.pitch + request.voice.defaultPitchOffset
                )
                engine.setSpeechRate(effectiveRate)
                engine.setPitch(effectivePitch)
                val synthesisText = if (request.emotion == EmotionPreset.BREATH) {
                    "… ${request.text}"
                } else {
                    request.text
                }

                val utteranceId = "utt_${UUID.randomUUID()}"
                val params = Bundle().apply {
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, request.emotion.volume)
                }

                withTimeout(45_000L) {
                    suspendCancellableCoroutine<Unit> { continuation ->
                        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                            override fun onStart(id: String?) = Unit

                            override fun onDone(id: String?) {
                                if (id == utteranceId && continuation.isActive) {
                                    continuation.resume(Unit)
                                }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onError(id: String?) {
                                if (id == utteranceId && continuation.isActive) {
                                    continuation.resumeWith(
                                        Result.failure(IllegalStateException("Gagal membuat file audio pada perangkat."))
                                    )
                                }
                            }

                            override fun onError(id: String?, errorCode: Int) {
                                if (id == utteranceId && continuation.isActive) {
                                    continuation.resumeWith(
                                        Result.failure(IllegalStateException("Sintesis suara gagal (kode $errorCode)."))
                                    )
                                }
                            }
                        })

                        val enqueueResult = engine.synthesizeToFile(
                            synthesisText,
                            params,
                            outputFile,
                            utteranceId
                        )
                        if (enqueueResult != TextToSpeech.SUCCESS && continuation.isActive) {
                            continuation.resumeWith(
                                Result.failure(IllegalStateException("Tidak dapat menjadwalkan sintesis audio."))
                            )
                        }
                        continuation.invokeOnCancellation {
                            engine.stop()
                        }
                    }
                }

                if (!outputFile.exists() || outputFile.length() == 0L) {
                    outputFile.delete()
                    return@withLock Result.failure(
                        IllegalStateException("File audio kosong. Periksa paket bahasa TTS di pengaturan HP.")
                    )
                }

                val durationMs = readAudioDurationMs(outputFile.absolutePath)
                Result.success(
                    SynthesisResult(
                        audioPath = outputFile.absolutePath,
                        fileExtension = "wav",
                        mimeType = "audio/wav",
                        durationMs = durationMs,
                        providerUsed = TtsProviderType.LOCAL_ANDROID,
                        providerLabel = "Mesin Lokal • ${request.voice.name} • ${request.emotion.label}",
                        noticeMessage = if (request.emotion == EmotionPreset.NATURAL) {
                            null
                        } else {
                            "Preset ${request.emotion.label} memakai prosodi lokal perangkat. Tidak ada pemrosesan AI cloud."
                        }
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun selectMatchingVoice(engine: TextToSpeech, locale: Locale, presetId: String): Boolean {
        val languageVoices: List<Voice> = engine.voices
            ?.filter { voice ->
                voice.locale.language.equals(locale.language, ignoreCase = true) &&
                    !voice.isNetworkConnectionRequired
            }
            ?.sortedBy { it.name }
            .orEmpty()
        val availableVoices = if (locale.language.equals("en", ignoreCase = true)) {
            languageVoices.filter {
                it.locale.country.equals(locale.country, ignoreCase = true)
            }
        } else {
            languageVoices
        }

        if (availableVoices.isEmpty()) return false

        val indexSeed = when (presetId) {
            "aira_warm" -> 0
            "raka_deep" -> 1
            "nadia_bright" -> 2
            "bima_calm" -> 3
            else -> 4
        }
        val selected = availableVoices[indexSeed % availableVoices.size]
        return runCatching {
            engine.voice = selected
            true
        }.getOrDefault(false)
    }

    override fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
    }

    companion object {
        fun readAudioDurationMs(path: String): Long {
            val retriever = MediaMetadataRetriever()
            return try {
                retriever.setDataSource(path)
                retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            } catch (_: Exception) {
                0L
            } finally {
                runCatching { retriever.release() }
            }
        }
    }
}
