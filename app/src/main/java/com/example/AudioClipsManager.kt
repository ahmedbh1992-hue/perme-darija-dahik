package com.example

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Base64
import android.util.Log
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random

enum class AudioCategory(val key: String, val titleDarija: String) {
    RIGHT_SOUNDS("right_sounds", "تشجيع المونيتور"),
    WRONG_SOUNDS("wrong_sounds", "قصف جبهات المونيتور"),
    STREET_SOUNDS("street_sounds", "صراخ مول الكروسة والمارة"),
    SFX("sfx", "مؤثرات: كلاكسون قديم، فرامل، ضحكة ساخرة")
}

data class AudioClipEntry(
    val id: String,
    val category: AudioCategory,
    val assetPath: String,
    val phraseDarija: String
)

data class GeminiAudioTarget(
    val clipId: String,
    val category: AudioCategory,
    val voiceName: String, // "Puck" (Monitor) or "Charon" (Moul L'karrossa / Street)
    val phraseDarija: String
)

object DarijaVoiceDefaults {
    const val FALLBACK_PITCH = 0.7f
    const val FALLBACK_RATE = 0.95f
    private val MALE_VOICE_KEYWORDS = listOf("male", "hamed", "tarik", "maged", "naayf")

    private val DARIJA_REPLACEMENTS: List<Pair<Regex, String>> = listOf(
        "تبارك الله" to "تْبَارْكْ اللَّه",
        "سمح ليا" to "سْمَحْ لِيَا",
        "الكروسة" to "الْكَرُّوسَة",
        "كروسة" to "كَرُّوسَة",
        "بشوية" to "بْشْوِيَّة",
        "شوية" to "شْوِيَّة",
        "مزيان" to "مَزْيَانْ",
        "بزاف" to "بْزَّافْ",
        "حشومة" to "حْشُومَة",
        "المونيتور" to "الْمُونِيتُورْ",
        "البيرمي" to "الْبِيرْمِي",
        "البلايك" to "الْبْلَايْكْ",
        "الفران" to "الْفْرَانْ",
        "فران" to "فْرَانْ",
        "الكاز" to "الْكَازْ",
        "كلاكسون" to "كْلَاكْسُونْ",
        "واش" to "وَاشْ",
        "ديال" to "دْيَالْ",
        "فين" to "فِينْ",
        "غادي" to "غَادِي",
        "راك" to "رَاكْ",
        "شنو" to "شْنُو",
        "علاش" to "عْلَاشْ",
        "دابا" to "دَابَا",
        "دبا" to "دَابَا",
        "حاضي" to "حَاضِي",
        "دوز" to "دُوزْ",
        "وقف" to "وْقَفْ",
        "حيد" to "حَيَّدْ",
        "زير" to "زَيَّرْ",
        "سير" to "سِيرْ",
        "مبروك" to "مَبْرُوكْ",
        "راه" to "رَاهْ",
        "خاصك" to "خَاصَّكْ",
        "ماشي" to "مَاشِي",
        "هنا" to "هْنَا",
        "هادي" to "هَادِي",
        "طريق" to "طْرِيقْ",
        "ضو" to "ضَوْ",
        "حمر" to "حْمَرْ",
        "خضر" to "خْضَرْ"
    ).map { (word, vocalized) ->
        Regex("(?<![\\p{IsArabic}\\p{M}])${Regex.escape(word)}(?![\\p{IsArabic}\\p{M}])") to vocalized
    }

    private val EMOJI_AND_EXCLAMATION_REGEX = Regex(
        "[!！]+|[\\uD83C-\\uDBFF][\\uDC00-\\uDFFF]|\\u200D|\\uFE0F|[\\u2600-\\u27BF]|[✅❌⚠️🚗🚨🏁🛑🚦]"
    )
    private val MULTI_PAUSE_REGEX = Regex("(?:\\s*[،,]+\\s*)+")
    private val MULTI_SPACE_REGEX = Regex("\\s{2,}")

    enum class TtsLocaleSelection { AR_MA, AR_GENERIC, DEVICE_DEFAULT }

    private fun isArabicVoiceEntry(name: String, tag: String): Boolean {
        val lTag = tag.lowercase(Locale.ROOT)
        val lName = name.lowercase(Locale.ROOT)
        return lTag.startsWith("ar") || lName.startsWith("ar-") || lName.startsWith("ar_")
    }

    fun pickMaleArabicVoiceName(voices: List<Pair<String, String>>): String? {
        val arabic = voices.filter { (name, tag) -> isArabicVoiceEntry(name, tag) }
        return arabic.firstOrNull { (name, _) ->
            val lower = name.lowercase(Locale.ROOT)
            MALE_VOICE_KEYWORDS.any { lower.contains(it) }
        }?.first
    }

    fun resolveTtsLocaleChoice(
        arMaSupported: Boolean,
        arGenericSupported: Boolean,
        voices: List<Pair<String, String>>
    ): Pair<TtsLocaleSelection, String?> {
        val selection = when {
            arMaSupported -> TtsLocaleSelection.AR_MA
            arGenericSupported -> TtsLocaleSelection.AR_GENERIC
            else -> TtsLocaleSelection.DEVICE_DEFAULT
        }
        if (selection == TtsLocaleSelection.DEVICE_DEFAULT) {
            return selection to null
        }
        val preferredVoice = pickMaleArabicVoiceName(voices)
            ?: voices.firstOrNull { (name, tag) -> isArabicVoiceEntry(name, tag) }?.first
        return selection to preferredVoice
    }

    fun formatDarijaForSpeech(text: String): String {
        if (text.isBlank()) return ""
        var out = EMOJI_AND_EXCLAMATION_REGEX.replace(text, "، ")
        for ((pattern, vocalized) in DARIJA_REPLACEMENTS) {
            out = pattern.replace(out, vocalized)
        }
        out = MULTI_PAUSE_REGEX.replace(out, "، ")
        out = MULTI_SPACE_REGEX.replace(out, " ")
        return out.trim().trim('،', ',', ' ')
    }
}

object AudioClipCatalog {
    val rightSounds: List<AudioClipEntry> = listOf(
        AudioClipEntry(
            id = "right_bravo",
            category = AudioCategory.RIGHT_SOUNDS,
            assetPath = "audio/right_sounds/monitor_bravo.wav",
            phraseDarija = "تبارك الله عليك! سياقة ديال المعلمين، البيرمي فالجيب."
        ),
        AudioClipEntry(
            id = "right_stop_nadi",
            category = AudioCategory.RIGHT_SOUNDS,
            assetPath = "audio/right_sounds/monitor_stop_nadi.wav",
            phraseDarija = "وقوف ناضي فـ STOP، المونيتور فرحان بيك!"
        ),
        AudioClipEntry(
            id = "right_maallem",
            category = AudioCategory.RIGHT_SOUNDS,
            assetPath = "audio/right_sounds/monitor_maallem.wav",
            phraseDarija = "برافو! دزتي بأدب واحترام بحال شي شيفور محترف."
        )
    )

    val wrongSounds: List<AudioClipEntry> = listOf(
        AudioClipEntry(
            id = "wrong_gendarme",
            category = AudioCategory.WRONG_SOUNDS,
            assetPath = "audio/wrong_sounds/monitor_qasf_gendarme.wav",
            phraseDarija = "حرقتي علامة قف! واش باغي تجيب لينا الجدارمي؟"
        ),
        AudioClipEntry(
            id = "wrong_boutagaz",
            category = AudioCategory.WRONG_SOUNDS,
            assetPath = "audio/wrong_sounds/monitor_qasf_boutagaz.wav",
            phraseDarija = "علاش كطير؟ هذي ماشي حلبة سباق، عندك بوطاغاز فالسطح!"
        ),
        AudioClipEntry(
            id = "wrong_suqut",
            category = AudioCategory.WRONG_SOUNDS,
            assetPath = "audio/wrong_sounds/monitor_qasf_suqut.wav",
            phraseDarija = "المونيتور شد راسو بيديه! هادي مخالفة قاصحة نهار الامتحان."
        )
    )

    val streetSounds: List<AudioClipEntry> = listOf(
        AudioClipEntry(
            id = "street_dellah",
            category = AudioCategory.STREET_SOUNDS,
            assetPath = "audio/street_sounds/karrossa_dellah.wav",
            phraseDarija = "شوية بشوية أولدي را الدلاح ومطيشة غاليين هاد العام!"
        ),
        AudioClipEntry(
            id = "street_bid",
            category = AudioCategory.STREET_SOUNDS,
            assetPath = "audio/street_sounds/karrossa_bid.wav",
            phraseDarija = "عنداك آ صاحبي را البيض غيتهرس وسط الشانطي!"
        ),
        AudioClipEntry(
            id = "street_pedestrian",
            category = AudioCategory.STREET_SOUNDS,
            assetPath = "audio/street_sounds/pedestrian_warning.wav",
            phraseDarija = "علاش الزربة آ خويا، خلينا نقطعوا ممر الراجلين!"
        )
    )

    val sfxSounds: List<AudioClipEntry> = listOf(
        AudioClipEntry(
            id = "sfx_vintage_horn",
            category = AudioCategory.SFX,
            assetPath = "audio/sfx/vintage_horn.wav",
            phraseDarija = "كلاكسون قديم (طوووت طوووت)"
        ),
        AudioClipEntry(
            id = "sfx_brakes",
            category = AudioCategory.SFX,
            assetPath = "audio/sfx/brakes_screech.wav",
            phraseDarija = "فرامل قوية (سككككك)"
        ),
        AudioClipEntry(
            id = "sfx_sarcastic_laugh",
            category = AudioCategory.SFX,
            assetPath = "audio/sfx/sarcastic_laugh.wav",
            phraseDarija = "هههههه! واش هادي سياقة ولا كاتجري فـ الفورمولا وان؟"
        )
    )

    val categorizedMap: Map<AudioCategory, List<AudioClipEntry>> = mapOf(
        AudioCategory.RIGHT_SOUNDS to rightSounds,
        AudioCategory.WRONG_SOUNDS to wrongSounds,
        AudioCategory.STREET_SOUNDS to streetSounds,
        AudioCategory.SFX to sfxSounds
    )

    val allClips: List<AudioClipEntry> = rightSounds + wrongSounds + streetSounds + sfxSounds

    /**
     * Top 15 iconic Moroccan Darija sentences generated by gemini-2.5-flash (AUDIO / Puck & Charon)
     * and cached locally as Base64 Audio.
     */
    val geminiSignatureClips: List<GeminiAudioTarget> = listOf(
        GeminiAudioTarget("prompt_stop", AudioCategory.WRONG_SOUNDS, "Puck", "علامة قف قدامك! فراني ووقف الطوموبيل زيرو قبل الخط."),
        GeminiAudioTarget("prompt_karrossa", AudioCategory.STREET_SOUNDS, "Puck", "مول الكروسة قاطع بدلاح ومطيشة! فراني وخليه يدوز."),
        GeminiAudioTarget("prompt_speed", AudioCategory.WRONG_SOUNDS, "Puck", "بلاكة السرعة قدامك! نقص من الكاز وخلي السرعة قانونية."),
        GeminiAudioTarget("prompt_overtake", AudioCategory.RIGHT_SOUNDS, "Puck", "الخط متقطع قدامك: دوز لليسار ودوبلي بأدب!"),
        GeminiAudioTarget("prompt_lights", AudioCategory.RIGHT_SOUNDS, "Puck", "الطريق مظلمة ولا ضباب: شعل الضو المناسب دابا!"),
        GeminiAudioTarget("right_bravo", AudioCategory.RIGHT_SOUNDS, "Puck", rightSounds[0].phraseDarija),
        GeminiAudioTarget("right_stop_nadi", AudioCategory.RIGHT_SOUNDS, "Puck", rightSounds[1].phraseDarija),
        GeminiAudioTarget("right_maallem", AudioCategory.RIGHT_SOUNDS, "Puck", rightSounds[2].phraseDarija),
        GeminiAudioTarget("wrong_gendarme", AudioCategory.WRONG_SOUNDS, "Puck", wrongSounds[0].phraseDarija),
        GeminiAudioTarget("wrong_boutagaz", AudioCategory.WRONG_SOUNDS, "Puck", wrongSounds[1].phraseDarija),
        GeminiAudioTarget("wrong_suqut", AudioCategory.WRONG_SOUNDS, "Puck", wrongSounds[2].phraseDarija),
        GeminiAudioTarget("street_dellah", AudioCategory.STREET_SOUNDS, "Charon", streetSounds[0].phraseDarija),
        GeminiAudioTarget("street_bid", AudioCategory.STREET_SOUNDS, "Charon", streetSounds[1].phraseDarija),
        GeminiAudioTarget("street_pedestrian", AudioCategory.STREET_SOUNDS, "Charon", streetSounds[2].phraseDarija),
        GeminiAudioTarget("sfx_sarcastic_laugh", AudioCategory.SFX, "Charon", sfxSounds[2].phraseDarija)
    )

    fun promptClipIdForScenario(sc: DrivingScenario): String = when {
        sc.type == "stop" && (sc.subtype == "karrossa" || sc.subtype == "pedestrian") -> "prompt_karrossa"
        sc.type == "stop" -> "prompt_stop"
        sc.type == "speed" -> "prompt_speed"
        sc.type == "overtake" -> "prompt_overtake"
        sc.type == "lights" -> "prompt_lights"
        else -> "prompt_stop"
    }

    fun pickClip(
        category: AudioCategory,
        recordedClips: Map<String, String> = emptyMap(),
        geminiClips: Map<String, GeminiAudioPayload> = emptyMap(),
        preferredClipId: String? = null,
        random: Random = Random.Default
    ): Pair<AudioClipEntry, String?> {
        val pool = categorizedMap[category].orEmpty()
        if (preferredClipId != null) {
            val exact = pool.firstOrNull { it.id == preferredClipId }
            if (exact != null) {
                return exact to recordedClips[exact.id]
            }
        }
        val recordedPool = pool.filter { recordedClips.containsKey(it.id) }
        if (recordedPool.isNotEmpty()) {
            val chosen = recordedPool[random.nextInt(recordedPool.size)]
            return chosen to recordedClips[chosen.id]
        }
        val geminiPool = pool.filter { geminiClips.containsKey(it.id) }
        if (geminiPool.isNotEmpty()) {
            val chosen = geminiPool[random.nextInt(geminiPool.size)]
            return chosen to null
        }
        val chosen = pool[random.nextInt(pool.size)]
        return chosen to null
    }
}

sealed class MonitorSpeechPlan {
    data class Immediate(val utteranceId: String, val rawText: String) : MonitorSpeechPlan()
    data class QueuedAsPending(val queuedText: String) : MonitorSpeechPlan()
}

class TtsFallbackEngine(context: Context) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext ?: context
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var tts: TextToSpeech? = TextToSpeech(appContext, this)
    private var isReady = false
    @Volatile private var hasArabicLanguage = true
    private val lock = Any()
    private val seq = AtomicLong(0L)
    private val pendingQueue = ArrayDeque<String>()

    @Volatile var isMonitorSpeaking: Boolean = false
        private set
    @Volatile private var activeMonitorId: String? = null
    @Volatile private var lastStreetAtMs: Long = 0L

    private val speechAudioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    @Suppress("DEPRECATION")
    private val focusRequest: AudioFocusRequest? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(speechAudioAttributes)
            .setAcceptsDelayedFocusGain(false)
            .build()
    } else null

    fun requestSpeechFocus() {
        try {
            val am = audioManager ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.requestAudioFocus(it) }
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(null, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            }
        } catch (_: Exception) {}
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        val engine = tts ?: return

        try {
            engine.setAudioAttributes(speechAudioAttributes)
        } catch (_: Exception) {}

        val maLocale = Locale.forLanguageTag("ar-MA")
        val arLocale = Locale.forLanguageTag("ar")
        val maRes = try { engine.isLanguageAvailable(maLocale) } catch (_: Exception) { TextToSpeech.LANG_NOT_SUPPORTED }
        val arRes = try { engine.isLanguageAvailable(arLocale) } catch (_: Exception) { TextToSpeech.LANG_NOT_SUPPORTED }
        val maSupported = maRes >= TextToSpeech.LANG_AVAILABLE
        val arSupported = arRes >= TextToSpeech.LANG_AVAILABLE

        val voices = try {
            engine.voices.orEmpty().map { it.name.orEmpty() to (it.locale?.toLanguageTag().orEmpty()) }
        } catch (_: Exception) {
            emptyList()
        }

        val (selection, chosenVoiceName) = DarijaVoiceDefaults.resolveTtsLocaleChoice(
            arMaSupported = maSupported,
            arGenericSupported = arSupported,
            voices = voices
        )

        when (selection) {
            DarijaVoiceDefaults.TtsLocaleSelection.AR_MA -> {
                val res = engine.setLanguage(maLocale)
                hasArabicLanguage = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
            }
            DarijaVoiceDefaults.TtsLocaleSelection.AR_GENERIC -> {
                val res = engine.setLanguage(arLocale)
                hasArabicLanguage = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
            }
            DarijaVoiceDefaults.TtsLocaleSelection.DEVICE_DEFAULT -> {
                hasArabicLanguage = false
            }
        }

        if (hasArabicLanguage && chosenVoiceName != null) {
            try {
                engine.voices.orEmpty().firstOrNull { it.name == chosenVoiceName }?.let { engine.voice = it }
            } catch (_: Exception) {}
        } else if (!hasArabicLanguage) {
            try {
                engine.setLanguage(Locale.getDefault())
                engine.defaultVoice?.let { engine.voice = it }
            } catch (_: Exception) {}
        }

        engine.setPitch(DarijaVoiceDefaults.FALLBACK_PITCH)
        engine.setSpeechRate(DarijaVoiceDefaults.FALLBACK_RATE)
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) { onCompleted(utteranceId) }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) { onCompleted(utteranceId) }
            override fun onError(utteranceId: String?, errorCode: Int) { onCompleted(utteranceId) }
            override fun onStop(utteranceId: String?, interrupted: Boolean) { onCompleted(utteranceId) }
        })

        val initialToSpeak: Pair<String, String>? = synchronized(lock) {
            isReady = true
            if (!isMonitorSpeaking && pendingQueue.isNotEmpty()) {
                val nextText = pendingQueue.removeFirst()
                val nextId = "mon_${seq.incrementAndGet()}"
                activeMonitorId = nextId
                isMonitorSpeaking = true
                nextId to nextText
            } else null
        }

        if (initialToSpeak != null) {
            dispatchSpeak(initialToSpeak.first, initialToSpeak.second, flush = true)
        }
    }

    private fun enqueuePendingLocked(rawText: String) {
        if (pendingQueue.size >= 2) {
            pendingQueue.removeLast()
        }
        pendingQueue.addLast(rawText)
    }

    private fun onCompleted(utteranceId: String?) {
        val next = synchronized(lock) {
            if (utteranceId != null && utteranceId == activeMonitorId) {
                if (pendingQueue.isNotEmpty()) {
                    val queued = pendingQueue.removeFirst()
                    val nextId = "mon_${seq.incrementAndGet()}"
                    activeMonitorId = nextId
                    isMonitorSpeaking = true
                    nextId to queued
                } else {
                    isMonitorSpeaking = false
                    activeMonitorId = null
                    null
                }
            } else {
                null
            }
        } ?: return

        if (!isReady) return
        dispatchSpeak(next.first, next.second, flush = false)
    }

    private fun dispatchSpeak(utteranceId: String, rawText: String, flush: Boolean) {
        val engine = tts ?: return
        val formatted = DarijaVoiceDefaults.formatDarijaForSpeech(rawText).ifBlank { rawText.trim() }
        if (formatted.isBlank()) {
            synchronized(lock) {
                isMonitorSpeaking = false
                activeMonitorId = null
            }
            return
        }
        requestSpeechFocus()
        val params = Bundle().apply {
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }
        if (flush) {
            try { engine.stop() } catch (_: Exception) {}
        }
        val queueMode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        var res = try {
            engine.speak(formatted, queueMode, params, utteranceId)
        } catch (_: Exception) {
            TextToSpeech.ERROR
        }

        if (res != TextToSpeech.SUCCESS) {
            // Fallback explicitly to device default locale & voice so speech never stays silently blocked
            try {
                engine.setLanguage(Locale.getDefault())
                engine.defaultVoice?.let { engine.voice = it }
                res = engine.speak(formatted, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
            } catch (_: Exception) {
                res = TextToSpeech.ERROR
            }
        }

        if (res != TextToSpeech.SUCCESS) {
            synchronized(lock) {
                isMonitorSpeaking = false
                activeMonitorId = null
            }
        }
    }

    fun speakMonitor(rawText: String, interruptCurrent: Boolean = false) {
        val trimmed = rawText.trim()
        if (trimmed.isBlank()) return
        val plan = synchronized(lock) {
            if (!isReady || tts == null) {
                if (interruptCurrent) pendingQueue.clear()
                enqueuePendingLocked(trimmed)
                MonitorSpeechPlan.QueuedAsPending(trimmed)
            } else if (isMonitorSpeaking && !interruptCurrent) {
                enqueuePendingLocked(trimmed)
                MonitorSpeechPlan.QueuedAsPending(trimmed)
            } else {
                val id = "mon_${seq.incrementAndGet()}"
                activeMonitorId = id
                isMonitorSpeaking = true
                if (interruptCurrent) pendingQueue.clear()
                MonitorSpeechPlan.Immediate(id, trimmed)
            }
        }
        if (plan is MonitorSpeechPlan.Immediate) {
            dispatchSpeak(plan.utteranceId, plan.rawText, flush = interruptCurrent)
        }
    }

    fun speakStreet(rawText: String): Boolean {
        if (!isReady || rawText.isBlank()) return false
        val formatted = DarijaVoiceDefaults.formatDarijaForSpeech(rawText)
        if (formatted.isBlank()) return false
        val engine = tts ?: return false
        val now = System.currentTimeMillis()
        val id = synchronized(lock) {
            val engineBusy = try { engine.isSpeaking } catch (_: Exception) { false }
            if (isMonitorSpeaking || pendingQueue.isNotEmpty() || engineBusy) return@synchronized null
            if (lastStreetAtMs > 0L && (now - lastStreetAtMs) < 5_000L) return@synchronized null
            lastStreetAtMs = now
            "str_${seq.incrementAndGet()}"
        } ?: return false
        requestSpeechFocus()
        val params = Bundle().apply {
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 0.95f)
        }
        return try {
            engine.speak(formatted, TextToSpeech.QUEUE_ADD, params, id) == TextToSpeech.SUCCESS
        } catch (_: Exception) {
            false
        }
    }

    internal fun pendingCountForTest(): Int = synchronized(lock) { pendingQueue.size }

    fun stop() {
        synchronized(lock) {
            isMonitorSpeaking = false
            activeMonitorId = null
            pendingQueue.clear()
        }
        try { tts?.stop() } catch (_: Exception) {}
    }

    fun shutdown() {
        stop()
        try { tts?.shutdown() } catch (_: Exception) {}
        tts = null
        isReady = false
    }
}

class RealAudioClipsPlayer(context: Context) {
    private val appContext = context.applicationContext ?: context
    private val cacheDir = File(appContext.filesDir, "gemini_audio_cache").apply { mkdirs() }
    private val voiceLock = Any()
    private val sfxLock = Any()

    private var voicePlayer: MediaPlayer? = null
    private var voiceCategory: AudioCategory? = null
    private var pendingTtsAfterMedia: String? = null
    private var sfxPlayer: MediaPlayer? = null
    private var lastStreetAtMs: Long = 0L

    private val ttsFallback = TtsFallbackEngine(appContext)

    @Volatile var recordedClips: Map<String, String> = emptyMap()
    @Volatile var geminiAudioClips: Map<String, GeminiAudioPayload> = emptyMap()

    /**
     * Unlocks Android AudioFocus immediately on Start / Series tap and speaks welcome Darija line.
     */
    fun unlockAudioAndGreet(muted: Boolean) {
        ttsFallback.requestSpeechFocus()
        if (muted) return
        SoundEffectsHelper.playPass(muted = false)
        ttsFallback.speakMonitor("مرحبا بيك في مدرسة السياقة", interruptCurrent = true)
    }

    /**
     * Immediate one-tap audio diagnostic test from top bar.
     */
    fun testSound() {
        ttsFallback.requestSpeechFocus()
        synchronized(voiceLock) {
            pendingTtsAfterMedia = null
            if (voiceCategory == AudioCategory.STREET_SOUNDS) {
                stopVoicePlayerLocked()
            }
        }
        SoundEffectsHelper.playPass(muted = false)
        ttsFallback.speakMonitor("الصوت خدام ناضي!", interruptCurrent = true)
    }

    /**
     * Plays Monitor speech (prompt / pass / roast / verdict):
     * 1. Custom recorded voice clip in [recordedClips] (highest priority)
     * 2. Gemini-generated Base64 Darija human voice clip in [geminiAudioClips]
     * 3. Immediate deep male TextToSpeech fallback (pitch = 0.7f) so the game is NEVER silent.
     */
    fun playMonitorSpeech(
        category: AudioCategory,
        textForFallback: String,
        muted: Boolean,
        preferredClipId: String? = null,
        allowCategoryFallback: Boolean = true,
        interruptCurrent: Boolean = false
    ) {
        if (muted) return

        val customFile = preferredClipId?.let { recordedClips[it] }?.takeIf { File(it).exists() }
            ?: if (allowCategoryFallback) {
                val pool = AudioClipCatalog.categorizedMap[category].orEmpty().filter { recordedClips.containsKey(it.id) }
                if (pool.isNotEmpty()) recordedClips[pool[Random.nextInt(pool.size)].id]?.takeIf { File(it).exists() } else null
            } else null

        if (customFile != null) {
            ttsFallback.stop()
            synchronized(voiceLock) {
                pendingTtsAfterMedia = null
                playFileOnVoiceChannelLocked(File(customFile), category)
            }
            return
        }

        val geminiClipId = when {
            preferredClipId != null && geminiAudioClips.containsKey(preferredClipId) -> preferredClipId
            allowCategoryFallback -> {
                val pool = AudioClipCatalog.categorizedMap[category].orEmpty().filter { geminiAudioClips.containsKey(it.id) }
                if (pool.isNotEmpty()) pool[Random.nextInt(pool.size)].id else null
            }
            else -> null
        }
        val geminiPayload = geminiClipId?.let { geminiAudioClips[it] }
        if (geminiClipId != null && geminiPayload != null) {
            val cached = materializeGeminiClip(geminiClipId, geminiPayload)
            if (cached != null) {
                ttsFallback.stop()
                synchronized(voiceLock) {
                    pendingTtsAfterMedia = null
                    playFileOnVoiceChannelLocked(cached, category)
                }
                return
            }
        }

        // Monitor Priority: silence street audio if playing, otherwise queue after active Monitor clip
        val deferredToCompletion = synchronized(voiceLock) {
            val isPlaying = voicePlayer?.isPlaying == true
            if (isPlaying && voiceCategory == AudioCategory.STREET_SOUNDS) {
                stopVoicePlayerLocked()
                false
            } else if (isPlaying && !interruptCurrent) {
                pendingTtsAfterMedia = textForFallback
                true
            } else {
                if (isPlaying) stopVoicePlayerLocked()
                pendingTtsAfterMedia = null
                false
            }
        }
        if (!deferredToCompletion) {
            ttsFallback.speakMonitor(textForFallback, interruptCurrent = interruptCurrent)
        }
    }

    /**
     * Plays Street / Moul L'Karrossa line:
     * Never interrupts active Monitor audio/TTS and enforces >= 5s cooldown.
     * Uses custom recording -> Gemini Charon audio -> immediate deep-male TTS fallback.
     */
    fun playStreetSpeech(textForFallback: String, muted: Boolean) {
        if (muted || textForFallback.isBlank()) return
        val now = System.currentTimeMillis()
        synchronized(voiceLock) {
            if (voicePlayer?.isPlaying == true || ttsFallback.isMonitorSpeaking) return
            if (lastStreetAtMs > 0L && (now - lastStreetAtMs) < 5_000L) return
        }

        val recordedPool = AudioClipCatalog.streetSounds.filter { recordedClips.containsKey(it.id) }
        if (recordedPool.isNotEmpty()) {
            val chosen = recordedPool[Random.nextInt(recordedPool.size)]
            val f = recordedClips[chosen.id]?.let { File(it) }
            if (f != null && f.exists()) {
                synchronized(voiceLock) {
                    lastStreetAtMs = now
                    playFileOnVoiceChannelLocked(f, AudioCategory.STREET_SOUNDS)
                }
                return
            }
        }

        val geminiPool = AudioClipCatalog.streetSounds.filter { geminiAudioClips.containsKey(it.id) }
        if (geminiPool.isNotEmpty()) {
            val chosen = geminiPool[Random.nextInt(geminiPool.size)]
            val payload = geminiAudioClips[chosen.id]
            if (payload != null) {
                val cached = materializeGeminiClip(chosen.id, payload)
                if (cached != null) {
                    synchronized(voiceLock) {
                        lastStreetAtMs = now
                        playFileOnVoiceChannelLocked(cached, AudioCategory.STREET_SOUNDS)
                    }
                    return
                }
            }
        }

        if (ttsFallback.speakStreet(textForFallback)) {
            synchronized(voiceLock) { lastStreetAtMs = now }
        }
    }

    fun playCategory(
        category: AudioCategory,
        muted: Boolean,
        preferredClipId: String? = null
    ): AudioClipEntry? {
        if (muted) return null
        val (entry, customPath) = AudioClipCatalog.pickClip(
            category = category,
            recordedClips = recordedClips,
            geminiClips = geminiAudioClips,
            preferredClipId = preferredClipId
        )

        val geminiFile = if (customPath == null) {
            geminiAudioClips[entry.id]?.let { materializeGeminiClip(entry.id, it) }
        } else null

        if (category == AudioCategory.SFX) {
            playOnSfxChannel(entry, customPath, geminiFile)
            return entry
        }

        playMonitorSpeech(category, entry.phraseDarija, muted = false, preferredClipId = entry.id)
        return entry
    }

    fun playPreview(entry: AudioClipEntry, customPath: String?) {
        val customFile = customPath?.let { File(it) }?.takeIf { it.exists() }
        if (customFile != null) {
            ttsFallback.stop()
            synchronized(voiceLock) {
                pendingTtsAfterMedia = null
                playFileOnVoiceChannelLocked(customFile, entry.category)
            }
            return
        }
        val geminiPayload = geminiAudioClips[entry.id]
        if (geminiPayload != null) {
            val cached = materializeGeminiClip(entry.id, geminiPayload)
            if (cached != null) {
                ttsFallback.stop()
                synchronized(voiceLock) {
                    pendingTtsAfterMedia = null
                    playFileOnVoiceChannelLocked(cached, entry.category)
                }
                return
            }
        }
        if (entry.category == AudioCategory.SFX) {
            playOnSfxChannel(entry, null, null)
        } else {
            ttsFallback.speakMonitor(entry.phraseDarija, interruptCurrent = true)
        }
    }

    private fun materializeGeminiClip(clipId: String, payload: GeminiAudioPayload): File? {
        return try {
            cacheDir.mkdirs()
            val ext = when {
                payload.mimeType.contains("mp3", ignoreCase = true) || payload.mimeType.contains("mpeg", ignoreCase = true) -> "mp3"
                payload.mimeType.contains("ogg", ignoreCase = true) -> "ogg"
                else -> "wav"
            }
            val target = File(cacheDir, "${clipId}.$ext")
            val bytes = Base64.decode(payload.base64Data, Base64.DEFAULT)
            if (!target.exists() || target.length() != bytes.size.toLong()) {
                target.writeBytes(bytes)
            }
            target
        } catch (e: Exception) {
            Log.w("RealAudioClipsPlayer", "Failed decoding Gemini Base64 audio for $clipId", e)
            null
        }
    }

    private fun stopVoicePlayerLocked() {
        voicePlayer?.runCatching {
            if (isPlaying) stop()
            release()
        }
        voicePlayer = null
        voiceCategory = null
    }

    private fun playFileOnVoiceChannelLocked(file: File, category: AudioCategory) {
        try {
            ttsFallback.requestSpeechFocus()
            stopVoicePlayerLocked()
            voiceCategory = category

            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                prepare()
            }
            voicePlayer = mp
            mp.setOnCompletionListener { player ->
                val nextTts = synchronized(voiceLock) {
                    if (voicePlayer === player) {
                        voicePlayer = null
                        voiceCategory = null
                    }
                    pendingTtsAfterMedia?.also { pendingTtsAfterMedia = null }
                }
                player.runCatching { release() }
                if (!nextTts.isNullOrBlank()) {
                    ttsFallback.speakMonitor(nextTts, interruptCurrent = false)
                }
            }
            mp.setOnErrorListener { player, _, _ ->
                synchronized(voiceLock) {
                    if (voicePlayer === player) {
                        voicePlayer = null
                        voiceCategory = null
                    }
                    pendingTtsAfterMedia = null
                }
                player.runCatching { release() }
                true
            }
            mp.start()
        } catch (e: Exception) {
            Log.w("RealAudioClipsPlayer", "Voice file playback failed", e)
        }
    }

    private fun playOnSfxChannel(entry: AudioClipEntry, customPath: String?, geminiFile: File?) {
        synchronized(sfxLock) {
            try {
                sfxPlayer?.runCatching {
                    if (isPlaying) stop()
                    release()
                }
                sfxPlayer = null

                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                }
                val customFile = customPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 0L }
                when {
                    customFile != null -> mp.setDataSource(customFile.absolutePath)
                    geminiFile != null && geminiFile.exists() -> mp.setDataSource(geminiFile.absolutePath)
                    else -> appContext.assets.openFd(entry.assetPath).use { afd ->
                        mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                    }
                }
                mp.prepare()
                sfxPlayer = mp
                mp.setOnCompletionListener { player ->
                    synchronized(sfxLock) {
                        if (sfxPlayer === player) sfxPlayer = null
                    }
                    player.runCatching { release() }
                }
                mp.setOnErrorListener { player, _, _ ->
                    synchronized(sfxLock) {
                        if (sfxPlayer === player) sfxPlayer = null
                    }
                    player.runCatching { release() }
                    true
                }
                mp.start()
            } catch (e: Exception) {
                Log.w("RealAudioClipsPlayer", "SFX playback failed for ${entry.id}", e)
            }
        }
    }

    fun stopAll() {
        ttsFallback.stop()
        synchronized(voiceLock) {
            pendingTtsAfterMedia = null
            stopVoicePlayerLocked()
        }
        synchronized(sfxLock) {
            sfxPlayer?.runCatching {
                if (isPlaying) stop()
                release()
            }
            sfxPlayer = null
        }
    }

    fun release() {
        stopAll()
        ttsFallback.shutdown()
    }
}

class VoiceStudioRecorder(context: Context) {
    private val appContext = context.applicationContext ?: context
    private val studioDir = File(appContext.filesDir, "voice_studio").apply { mkdirs() }
    private var recorder: MediaRecorder? = null
    private var activeClipId: String? = null
    private var activeFile: File? = null

    fun startRecording(clipId: String): Result<File> {
        cancelRecording()
        return try {
            studioDir.mkdirs()
            val outFile = File(studioDir, "${clipId}.m4a")
            if (outFile.exists()) outFile.delete()

            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appContext)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioSamplingRate(44100)
            mr.setAudioEncodingBitRate(96000)
            mr.setOutputFile(outFile.absolutePath)
            mr.prepare()
            mr.start()

            recorder = mr
            activeClipId = clipId
            activeFile = outFile
            Result.success(outFile)
        } catch (e: Exception) {
            cancelRecording()
            Result.failure(e)
        }
    }

    fun stopAndSave(): Result<Pair<String, String>> {
        val mr = recorder ?: return Result.failure(IllegalStateException("لا يوجد تسجيل نشط"))
        val clipId = activeClipId ?: return Result.failure(IllegalStateException("معرف المقطع غير متوفر"))
        val outFile = activeFile ?: return Result.failure(IllegalStateException("ملف التسجيل غير متوفر"))
        return try {
            mr.stop()
            mr.release()
            recorder = null
            activeClipId = null
            activeFile = null
            if (!outFile.exists() || outFile.length() == 0L) {
                Result.failure(IllegalStateException("التسجيل فارغ، حاول التحدث قرب الميكروفون."))
            } else {
                Result.success(clipId to outFile.absolutePath)
            }
        } catch (e: Exception) {
            mr.runCatching { release() }
            recorder = null
            activeClipId = null
            activeFile = null
            outFile.runCatching { delete() }
            Result.failure(e)
        }
    }

    fun cancelRecording() {
        recorder?.runCatching {
            stop()
        }
        recorder?.runCatching { release() }
        recorder = null
        activeFile?.runCatching { delete() }
        activeClipId = null
        activeFile = null
    }

    fun deleteSavedClip(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching { File(path).delete() }
    }
}
