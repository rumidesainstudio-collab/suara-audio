package com.example.data.tts

import com.example.data.model.SynthesisRequest
import com.example.data.model.SynthesisResult
import com.example.data.model.TtsProviderType

/**
 * Placeholder provider used when Firebase setup was declined.
 * Never calls Firebase or embeds any API key. Generates a clearly labeled
 * local sample audio via the on-device TTS engine so playback remains usable.
 */
class FirebaseAiTtsPlaceholder(
    private val localFallback: AndroidTtsProvider
) : TtsProvider {
    override suspend fun synthesize(request: SynthesisRequest): Result<SynthesisResult> {
        val localResult = localFallback.synthesize(request)
        return localResult.map { result ->
            result.copy(
                providerUsed = TtsProviderType.GEMINI_CLOUD_PLACEHOLDER,
                providerLabel = "Placeholder • Gemini (Perlu Firebase)",
                noticeMessage = "Sampel placeholder: fitur AI Cloud (Gemini TTS) memerlukan Firebase. Hasil audio ini dibuat secara lokal."
            )
        }
    }
}
