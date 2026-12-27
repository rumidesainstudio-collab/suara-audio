package com.example.data.model

import java.util.Locale

enum class TtsProviderType(
    val id: String,
    val displayName: String,
    val badge: String
) {
    LOCAL_ANDROID(
        id = "local_android",
        displayName = "Mesin Lokal",
        badge = "AKTIF"
    ),
    GEMINI_CLOUD_PLACEHOLDER(
        id = "gemini_cloud",
        displayName = "Gemini AI Voice",
        badge = "FIREBASE"
    ),
    CUSTOM_PROXY(
        id = "custom_proxy",
        displayName = "Backend Proxy",
        badge = "HTTPS"
    );

    companion object {
        fun fromId(id: String?): TtsProviderType =
            entries.firstOrNull { it.id == id } ?: LOCAL_ANDROID
    }
}

enum class ProxyUpstream(
    val id: String,
    val label: String,
    val description: String
) {
    ELEVENLABS("elevenlabs", "ElevenLabs", "Kualitas ekspresif & kloning suara"),
    OPENAI("openai", "OpenAI TTS", "Suara natural latensi rendah"),
    EDGE_TTS("edge_tts", "Edge TTS", "Neural voice gratis & multibahasa");

    companion object {
        fun fromId(id: String?): ProxyUpstream =
            entries.firstOrNull { it.id == id } ?: ELEVENLABS
    }
}

data class LanguageOption(
    val code: String,
    val label: String,
    val shortLabel: String,
    val locale: Locale,
    val sampleText: String
)

data class VoicePreset(
    val id: String,
    val name: String,
    val characterTag: String,
    val genderTag: String,
    val description: String,
    val defaultPitchOffset: Float = 0f,
    val defaultSpeedOffset: Float = 0f,
    val externalVoiceId: String
)

enum class EmotionPreset(
    val label: String,
    val description: String,
    val speechRateMultiplier: Float,
    val pitchMultiplier: Float,
    val volume: Float
) {
    NATURAL("Natural", "Suara normal dan seimbang.", 1.0f, 1.0f, 1.0f),
    ANGRY("Marah", "Tempo lebih tegas dengan nada lebih rendah.", 1.12f, 0.92f, 1.0f),
    CONFUSED("Bingung", "Tempo sedikit ragu dengan nada lebih tinggi.", 0.92f, 1.08f, 0.9f),
    QUESTIONING("Bertanya", "Nada lebih tinggi dan tempo percakapan.", 1.0f, 1.12f, 1.0f),
    HAPPY("Senang", "Tempo lebih cepat dan nada lebih cerah.", 1.12f, 1.1f, 1.0f),
    SAD("Sedih", "Tempo lambat, nada rendah, dan volume lembut.", 0.82f, 0.86f, 0.75f),
    CALM("Tenang", "Tempo lambat dan volume lebih lembut.", 0.86f, 0.94f, 0.78f),
    BREATH("Tarik napas", "Menambahkan jeda awal; bukan rekaman napas.", 0.84f, 0.9f, 0.72f);

    fun adjustedSpeechRate(baseRate: Float): Float =
        (baseRate * speechRateMultiplier).coerceIn(0.5f, 2.0f)

    fun adjustedPitch(basePitch: Float): Float =
        (basePitch * pitchMultiplier).coerceIn(0.5f, 1.5f)
}

data class SynthesisRequest(
    val text: String,
    val language: LanguageOption,
    val voice: VoicePreset,
    val speed: Float,
    val pitch: Float,
    val providerType: TtsProviderType,
    val proxyUrl: String,
    val proxyUpstream: ProxyUpstream,
    val emotion: EmotionPreset = EmotionPreset.NATURAL
)

data class SynthesisResult(
    val audioPath: String,
    val fileExtension: String,
    val mimeType: String,
    val durationMs: Long,
    val providerUsed: TtsProviderType,
    val providerLabel: String,
    val noticeMessage: String? = null
)

data class ProviderConfig(
    val providerType: TtsProviderType = TtsProviderType.LOCAL_ANDROID,
    val proxyUrl: String = "",
    val proxyUpstream: ProxyUpstream = ProxyUpstream.ELEVENLABS
)

object StudioCatalog {
    const val MAX_TEXT_LENGTH = 2000
    const val SOCIABUZZ_URL = "https://sociabuzz.com/rumislow/tribe"

    val languages = listOf(
        LanguageOption(
            code = "id-ID",
            label = "Bahasa Indonesia",
            shortLabel = "ID",
            locale = Locale.forLanguageTag("id-ID"),
            sampleText = "Selamat datang di Suara Studio. Ubah naskahmu menjadi audio jernih dengan karakter suara yang hangat dan ekspresif."
        ),
        LanguageOption(
            code = "en-US",
            label = "English (US)",
            shortLabel = "EN-US",
            locale = Locale.US,
            sampleText = "Welcome to Suara Studio. Transform your written scripts into crisp, expressive narration in seconds."
        ),
        LanguageOption(
            code = "en-GB",
            label = "English (UK)",
            shortLabel = "EN-GB",
            locale = Locale.UK,
            sampleText = "Good day from Suara Studio. Enjoy clear, studio-ready speech tailored to your project."
        ),
        LanguageOption(
            code = "ja-JP",
            label = "日本語 (Japanese)",
            shortLabel = "JA",
            locale = Locale.JAPAN,
            sampleText = "スアラスタジオへようこそ。テキストを自然で聞き取りやすい音声に変換できます。"
        ),
        LanguageOption(
            code = "ko-KR",
            label = "한국어 (Korean)",
            shortLabel = "KO",
            locale = Locale.KOREA,
            sampleText = "수아라 스튜디오에 오신 것을 환영합니다. 텍스트를 자연스러운 음성으로 변환하세요."
        ),
        LanguageOption(
            code = "ar-SA",
            label = "العربية (Arabic)",
            shortLabel = "AR",
            locale = Locale.forLanguageTag("ar-SA"),
            sampleText = "مرحبًا بك في استوديو سوارا. حوّل نصوصك بسهولة إلى صوت واضح وطبيعي."
        )
    )

    val voices = listOf(
        VoicePreset(
            id = "aira_warm",
            name = "Aira",
            characterTag = "Narator",
            genderTag = "Hangat",
            description = "Intonasi ramah & mengalir untuk podcast atau edukasi.",
            defaultPitchOffset = 0.08f,
            defaultSpeedOffset = 0f,
            externalVoiceId = "21m00Tcm4TlvDq8ikWAM"
        ),
        VoicePreset(
            id = "raka_deep",
            name = "Raka",
            characterTag = "Dokumenter",
            genderTag = "Berat",
            description = "Karakter bariton tegas untuk trailer, berita, dan narasi.",
            defaultPitchOffset = -0.18f,
            defaultSpeedOffset = -0.05f,
            externalVoiceId = "TxGEqnHWrfWFTfGW9XjX"
        ),
        VoicePreset(
            id = "nadia_bright",
            name = "Nadia",
            characterTag = "Kreator",
            genderTag = "Ceria",
            description = "Enerjik dan ritmis, pas untuk konten pendek & iklan.",
            defaultPitchOffset = 0.16f,
            defaultSpeedOffset = 0.08f,
            externalVoiceId = "EXAVITQu4vr4xnSDxMaL"
        ),
        VoicePreset(
            id = "bima_calm",
            name = "Bima",
            characterTag = "Audiobook",
            genderTag = "Tenang",
            description = "Tempo santai & stabil untuk cerita malam dan meditasi.",
            defaultPitchOffset = -0.08f,
            defaultSpeedOffset = -0.12f,
            externalVoiceId = "VR6AewLTigWG4xSOukaG"
        ),
        VoicePreset(
            id = "sena_crisp",
            name = "Sena",
            characterTag = "Berita",
            genderTag = "Jernih",
            description = "Artikulasi tajam & profesional untuk presentasi bisnis.",
            defaultPitchOffset = 0.0f,
            defaultSpeedOffset = 0.03f,
            externalVoiceId = "ErXwobaYiN019PkySvjV"
        )
    )
}
