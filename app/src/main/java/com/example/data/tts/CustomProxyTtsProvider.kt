package com.example.data.tts

import android.content.Context
import com.example.data.model.SynthesisRequest
import com.example.data.model.SynthesisResult
import com.example.data.model.TtsProviderType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * Connects to a user-hosted backend proxy (Node.js Express / Python FastAPI)
 * so third-party TTS API keys (ElevenLabs, OpenAI TTS, Edge TTS) remain safely
 * on the server and are never bundled inside the APK.
 */
class CustomProxyTtsProvider(private val context: Context) : TtsProvider {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    override suspend fun synthesize(request: SynthesisRequest): Result<SynthesisResult> =
        withContext(Dispatchers.IO) {
            try {
                val url = request.proxyUrl.trim().toHttpUrlOrNull()
                if (url == null || !url.isHttps) {
                    return@withContext Result.failure(
                        IllegalArgumentException(
                            "URL backend proxy belum valid. Atur endpoint HTTPS di tab Provider terlebih dahulu."
                        )
                    )
                }

                val payload = JSONObject().apply {
                    put("text", request.text)
                    put("voiceId", request.voice.externalVoiceId)
                    put("voiceName", request.voice.name)
                    put("language", request.language.code)
                    put("speed", request.speed)
                    put("pitch", request.pitch)
                    put("provider", request.proxyUpstream.id)
                }

                val httpRequest = Request.Builder()
                    .url(url)
                    .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
                    .header("Accept", "audio/mpeg, audio/wav, audio/*")
                    .build()

                client.newCall(httpRequest).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext Result.failure(
                            IllegalStateException(
                                "Server proxy mengembalikan HTTP ${response.code}. Periksa log backend kamu."
                            )
                        )
                    }

                    val body = response.body
                        ?: return@withContext Result.failure(IllegalStateException("Respons audio dari server kosong."))

                    val contentType = body.contentType()?.toString().orEmpty().lowercase()
                    val (ext, mime) = if (contentType.contains("wav")) {
                        "wav" to "audio/wav"
                    } else {
                        "mp3" to "audio/mpeg"
                    }

                    val bytes = body.bytes()
                    if (bytes.isEmpty()) {
                        return@withContext Result.failure(IllegalStateException("File audio dari server kosong."))
                    }

                    val audioDir = File(context.filesDir, "generated_audio").apply { mkdirs() }
                    val fileName = "suara_${request.proxyUpstream.id}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$ext"
                    val outputFile = File(audioDir, fileName)
                    outputFile.writeBytes(bytes)

                    val durationMs = AndroidTtsProvider.readAudioDurationMs(outputFile.absolutePath)
                    Result.success(
                        SynthesisResult(
                            audioPath = outputFile.absolutePath,
                            fileExtension = ext,
                            mimeType = mime,
                            durationMs = durationMs,
                            providerUsed = TtsProviderType.CUSTOM_PROXY,
                            providerLabel = "Proxy • ${request.proxyUpstream.label}"
                        )
                    )
                }
            } catch (e: Exception) {
                Result.failure(
                    IllegalStateException(
                        e.localizedMessage ?: "Gagal terhubung ke server backend proxy."
                    )
                )
            }
        }
}
