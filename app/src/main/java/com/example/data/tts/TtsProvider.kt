package com.example.data.tts

import com.example.data.model.SynthesisRequest
import com.example.data.model.SynthesisResult

interface TtsProvider {
    suspend fun synthesize(request: SynthesisRequest): Result<SynthesisResult>
    fun release() = Unit
}
