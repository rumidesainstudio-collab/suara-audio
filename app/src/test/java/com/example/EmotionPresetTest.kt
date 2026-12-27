package com.example

import com.example.data.model.EmotionPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmotionPresetTest {
    @Test
    fun neutralKeepsBaseProsodyWhileEmotionsAdjustIt() {
        assertEquals(1.0f, EmotionPreset.NATURAL.adjustedSpeechRate(1.0f), 0.001f)
        assertEquals(1.0f, EmotionPreset.NATURAL.adjustedPitch(1.0f), 0.001f)
        assertTrue(EmotionPreset.ANGRY.adjustedSpeechRate(1.0f) > 1.0f)
        assertTrue(EmotionPreset.SAD.adjustedSpeechRate(1.0f) < 1.0f)
        assertTrue(EmotionPreset.QUESTIONING.adjustedPitch(1.0f) > 1.0f)
    }

    @Test
    fun emotionalProsodyStaysWithinAndroidTtsLimits() {
        assertEquals(2.0f, EmotionPreset.HAPPY.adjustedSpeechRate(1.9f), 0.001f)
        assertEquals(0.5f, EmotionPreset.SAD.adjustedSpeechRate(0.4f), 0.001f)
        assertEquals(1.5f, EmotionPreset.QUESTIONING.adjustedPitch(1.4f), 0.001f)
        assertEquals(0.5f, EmotionPreset.SAD.adjustedPitch(0.4f), 0.001f)
    }
}
