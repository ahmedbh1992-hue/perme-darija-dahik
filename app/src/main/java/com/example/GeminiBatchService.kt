package com.example

import android.util.Base64
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit

data class GeminiAudioPayload(
    val base64Data: String,
    val mimeType: String
)

object GeminiBatchService {
    private const val TAG = "GeminiBatchService"
    private const val MODEL_ID = "gemini-3.5-flash-lite"
    private val AUDIO_MODEL_CANDIDATES = listOf(
        "gemini-3.5-flash-lite"
    )

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    fun isApiKeyConfigured(): Boolean {
        val key = BuildConfig.GEMINI_API_KEY
        return key.isNotBlank() && key != "MY_GEMINI_API_KEY"
    }

    suspend fun generateDarijaAudioClip(
        phraseDarija: String,
        voiceName: String = "Puck"
    ): Result<GeminiAudioPayload> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (!isApiKeyConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("مفتاح GEMINI_API_KEY غير مُفعّل في لوحة Secrets.")
            )
        }

        val requestJson = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(
                            JSONObject().put(
                                "text",
                                "انطق الجملة التالية بالدارجة المغربية بصوت رجل مغربي كوميدي وطبيعي دون أي كلام إضافي:\n$phraseDarija"
                            )
                        )
                    )
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("responseModalities", JSONArray().put("AUDIO"))
                    put(
                        "speechConfig",
                        JSONObject().put(
                            "voiceConfig",
                            JSONObject().put(
                                "prebuiltVoiceConfig",
                                JSONObject().put("voiceName", voiceName)
                            )
                        )
                    )
                }
            )
        }

        var lastErrorMsg = "تعذر توليد الصوت عبر Gemini API."

        for (modelId in AUDIO_MODEL_CANDIDATES) {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent?key=$apiKey"
            val body = requestJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder().url(url).post(body).build()

            try {
                client.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        Log.d(TAG, "Audio output skipped on $modelId (HTTP ${response.code}); using TTS fallback.")
                        lastErrorMsg = extractErrorMessage(raw) ?: "خطأ في توليد الصوت (${response.code})"
                        return@withContext Result.failure(IllegalStateException(lastErrorMsg))
                    }

                    val root = JSONObject(raw)
                    val candidates = root.optJSONArray("candidates")
                    if (candidates == null || candidates.length() == 0) {
                        lastErrorMsg = "لم يرجع Gemini أي بيانات صوتية."
                        return@use
                    }
                    val parts = candidates.getJSONObject(0)
                        .getJSONObject("content")
                        .getJSONArray("parts")

                    for (i in 0 until parts.length()) {
                        val part = parts.getJSONObject(i)
                        val inlineData = part.optJSONObject("inlineData") ?: part.optJSONObject("inline_data")
                        if (inlineData != null) {
                            val b64 = inlineData.optString("data", "")
                            val mime = inlineData.optString("mimeType", inlineData.optString("mime_type", "audio/L16;rate=24000"))
                            if (b64.isNotBlank()) {
                                return@withContext Result.success(normalizeAudioToPlayablePayload(b64, mime))
                            }
                        }
                    }
                    lastErrorMsg = "الرد الصوتي من Gemini لا يحتوي على بيانات AUDIO."
                }
            } catch (e: Exception) {
                Log.w(TAG, "Gemini audio request failed for $modelId: ${e.message}")
                return@withContext Result.failure(e)
            }
        }
        Result.failure(IllegalStateException(lastErrorMsg))
    }

    internal fun normalizeAudioToPlayablePayload(rawBase64: String, mimeType: String): GeminiAudioPayload {
        val lowerMime = mimeType.lowercase()
        val isRawPcm = lowerMime.contains("pcm") || lowerMime.contains("l16")
        if (!isRawPcm) {
            return GeminiAudioPayload(base64Data = rawBase64.trim(), mimeType = mimeType.ifBlank { "audio/wav" })
        }

        val sampleRate = Regex("rate=(\\d+)").find(lowerMime)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 24000
        val pcmBytes = Base64.decode(rawBase64, Base64.DEFAULT)
        val wavBytes = wrapPcm16InWavHeader(pcmBytes, sampleRate = sampleRate)
        val wavBase64 = Base64.encodeToString(wavBytes, Base64.NO_WRAP)
        return GeminiAudioPayload(base64Data = wavBase64, mimeType = "audio/wav")
    }

    internal fun wrapPcm16InWavHeader(pcmBytes: ByteArray, sampleRate: Int = 24000): ByteArray {
        val channels = 1
        val bitsPerSample = 16
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val totalDataLen = pcmBytes.size + 36

        val out = ByteArrayOutputStream(44 + pcmBytes.size)
        out.write("RIFF".toByteArray(Charsets.US_ASCII))
        out.write(intToLittleEndian(totalDataLen))
        out.write("WAVEfmt ".toByteArray(Charsets.US_ASCII))
        out.write(intToLittleEndian(16)) // PCM chunk size
        out.write(shortToLittleEndian(1)) // PCM audio format
        out.write(shortToLittleEndian(channels.toShort()))
        out.write(intToLittleEndian(sampleRate))
        out.write(intToLittleEndian(byteRate))
        out.write(shortToLittleEndian(blockAlign.toShort()))
        out.write(shortToLittleEndian(bitsPerSample.toShort()))
        out.write("data".toByteArray(Charsets.US_ASCII))
        out.write(intToLittleEndian(pcmBytes.size))
        out.write(pcmBytes)
        return out.toByteArray()
    }

    private fun intToLittleEndian(value: Int): ByteArray =
        ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(value).array()

    private fun shortToLittleEndian(value: Short): ByteArray =
        ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN).putShort(value).array()

    suspend fun generateSeriesScenarios(
        seriesNumber: Int,
        env: RoadEnvironment,
        avoidPromptsSample: List<String> = emptyList()
    ): Result<String> {
        val startId = (seriesNumber - 1) * 40 + 1
        val theme = seriesThemeFor(seriesNumber, env)
        return generateScenarioBatch(
            batchIndex = seriesNumber - 1,
            startId = startId,
            count = 40,
            seriesRangeLabel = "السلسلة $seriesNumber: ${env.label}",
            themeDescription = theme,
            avoidPromptsSample = avoidPromptsSample
        )
    }

    fun seriesThemeFor(seriesNumber: Int, env: RoadEnvironment): String = when (env) {
        RoadEnvironment.RESIDENTIAL ->
            "السلسلة $seriesNumber في الحي السكني والمدارس والمقاهي الشعبية: علامات قف جديدة، ممرات الراجلين، مول الكروسة، سرعات 40 و 60، رصيف أزرق/أحمر وأبيض، وأعطال طارئة"
        RoadEnvironment.SOUK ->
            "السلسلة $seriesNumber في الأسواق والزحام الشديد: عربات الخضر والفواكه، طاكسيات، تجاوز بحذر أو المنع فـ المنعرج، سرعة 40/60، أعطال الفرامل والحرارة ومواقف طارئة"
        RoadEnvironment.HIGHWAY ->
            "السلسلة $seriesNumber في الطريق الوطنية والجدارمية: نقاط مراقبة الجدارمية، رادارات السرعة 60 و 80 و 100، دوبلاج الشاحنات في المنعرجات والخط المتصل/المتقطع، وأعطال المحرك والبطارية والعجلات"
        RoadEnvironment.NIGHT_FOG ->
            "السلسلة $seriesNumber في الليل والضباب الكثيف والأمطار: أضواء التقابل والطريق والضباب، رؤية ضعيفة، منعرجات خطيرة، جدارمية ليليين، ومواقف طارئة مع مول الكروسة"
    }

    suspend fun generateScenarioBatch(
        batchIndex: Int,
        startId: Int,
        count: Int,
        seriesRangeLabel: String,
        themeDescription: String,
        avoidPromptsSample: List<String> = emptyList()
    ): Result<String> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (!isApiKeyConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("مفتاح GEMINI_API_KEY غير مُفعّل في لوحة Secrets. أضفه ثم أعد المحاولة.")
            )
        }

        val prompt = buildPrompt(batchIndex, startId, count, seriesRangeLabel, themeDescription, avoidPromptsSample)

        val requestJson = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put(
                            "parts",
                            JSONArray().put(
                                JSONObject().put("text", prompt)
                            )
                        )
                    }
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.75)
                    put("maxOutputTokens", 16384)
                    put("responseMimeType", "application/json")
                    put("responseSchema", buildResponseSchema())
                }
            )
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_ID:generateContent?key=$apiKey"
        val body = requestJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType())
        val request = Request.Builder()
            .url(url)
            .post(body)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    Log.e(TAG, "Gemini HTTP ${response.code}: $raw")
                    val msg = extractErrorMessage(raw) ?: "خطأ في الاتصال بـ Gemini (${response.code})"
                    return@withContext Result.failure(IllegalStateException(msg))
                }

                val root = JSONObject(raw)
                val candidates = root.optJSONArray("candidates")
                if (candidates == null || candidates.length() == 0) {
                    return@withContext Result.failure(IllegalStateException("لم يرجع Gemini أي نتائج لهذه الدفعة."))
                }
                val text = candidates.getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                    .trim()

                val normalized = normalizeJsonArrayString(text)
                Result.success(normalized)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Gemini batch request failed", e)
            Result.failure(e)
        }
    }

    private fun buildResponseSchema(): JSONObject {
        val props = JSONObject().apply {
            put("id", JSONObject().put("type", "INTEGER"))
            put(
                "type",
                JSONObject().apply {
                    put("type", "STRING")
                    put("enum", JSONArray(listOf("stop", "overtake", "park", "lights", "speed", "mechanic_alert")))
                }
            )
            put("subtype", JSONObject().put("type", "STRING"))
            put("signLabel", JSONObject().put("type", "STRING"))
            put("promptDarija", JSONObject().put("type", "STRING"))
            put("successDarija", JSONObject().put("type", "STRING"))
            put("failDarija", JSONObject().put("type", "STRING"))
            put("karrossaLine", JSONObject().put("type", "STRING"))
            put("speedLimit", JSONObject().put("type", "INTEGER"))
            put("politenessDelta", JSONObject().put("type", "INTEGER"))
        }
        val itemSchema = JSONObject().apply {
            put("type", "OBJECT")
            put("properties", props)
            put(
                "required",
                JSONArray(
                    listOf(
                        "id",
                        "type",
                        "subtype",
                        "signLabel",
                        "promptDarija",
                        "successDarija",
                        "failDarija",
                        "karrossaLine",
                        "speedLimit",
                        "politenessDelta"
                    )
                )
            )
        }
        return JSONObject().apply {
            put("type", "ARRAY")
            put("items", itemSchema)
        }
    }

    private fun extractErrorMessage(raw: String): String? {
        return try {
            JSONObject(raw).optJSONObject("error")?.optString("message")
        } catch (_: Exception) {
            null
        }
    }

    internal fun normalizeJsonArrayString(text: String): String {
        val cleaned = text
            .replace("```json", "", ignoreCase = true)
            .replace("```", "")
            .trim()
        try {
            val parsed = if (cleaned.startsWith("{")) {
                JSONObject(cleaned).optJSONArray("scenarios") ?: JSONArray()
            } else {
                val arrStart = cleaned.indexOf('[')
                val slice = if (arrStart >= 0) cleaned.substring(arrStart) else cleaned
                JSONArray(slice)
            }
            if (parsed.length() > 0) return parsed.toString()
        } catch (_: Exception) {
            // Fall through to resilient object-by-object salvage
        }

        val salvaged = salvageJsonObjects(cleaned)
        if (salvaged.length() > 0) {
            return salvaged.toString()
        }
        throw IllegalStateException("تعذر قراءة صيغة JSON المستلمة من Gemini. أعد المحاولة.")
    }

    private fun salvageJsonObjects(raw: String): JSONArray {
        val out = JSONArray()
        var inString = false
        var escaped = false
        var depth = 0
        var objStart = -1

        for (i in raw.indices) {
            val ch = raw[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
                continue
            }
            when (ch) {
                '"' -> inString = true
                '{' -> {
                    if (depth == 0) objStart = i
                    depth++
                }
                '}' -> {
                    if (depth > 0) {
                        depth--
                        if (depth == 0 && objStart >= 0) {
                            val candidate = raw.substring(objStart, i + 1)
                            try {
                                val obj = JSONObject(candidate)
                                if (obj.has("promptDarija") || obj.has("type")) {
                                    out.put(obj)
                                }
                            } catch (_: Exception) {
                                // Skip single corrupted object without dropping the valid ones
                            }
                            objStart = -1
                        }
                    }
                }
            }
        }
        return out
    }

    private fun buildPrompt(
        batchIndex: Int,
        startId: Int,
        count: Int,
        seriesRangeLabel: String,
        themeDescription: String,
        avoidPromptsSample: List<String>
    ): String {
        val avoidBlock = if (avoidPromptsSample.isNotEmpty()) {
            "\nتجنب تكرار هذه الصياغات الموجودة سابقاً:\n- " + avoidPromptsSample.take(12).joinToString("\n- ")
        } else ""

        return """
أنت مصمم لعبة "البيرمي المغربي المضحك - 1000 موقف عملي" (Code de la route Maroc).
ولّد بالضبط $count موقف قيادة عملي جديد ومختلف كلياً 100% بالدارجة المغربية الفكاهية الواقعية (بدون أسئلة كتابية أو اختيارات متعددة).
هذه الحزمة رقم ${batchIndex + 1} (المعرفات من $startId إلى ${startId + count - 1})، البيئة: $seriesRangeLabel.
التفاصيل المطلوبة: $themeDescription.

شروط التنويع الصارمة داخل هذه السلسلة (ممنوع التكرار نهائياً):
1. نوّع بين جميع المواقف الـ $count: بلايك جديدة مختلفة، سرعات متنوعة (40 و 60 و 80 و 100)، تجاوز في المنعرجات، أضواء الضباب والليل، أعطال مختلفة في الطابلو (سخونية، زيت، فرامل، بطارية، ضغط العجلات)، ومواقف طارئة مع مول الكروسة والجدارمية.
2. لا تكرر أي جملة `promptDarija` أو نفس الموقف داخل هذه السلسلة ولا تكرر مواقف السلسلة 1!$avoidBlock

أرجع JSON Array فقط يحتوي على $count كائنات فريدة، كل كائن بهذه الحقول الدقيقة:
- "id": رقم صحيح متسلسل بدءاً من $startId
- "type": واحد من هذه الأنواع الستة بالتناوب المتوازن: "stop" | "overtake" | "park" | "lights" | "speed" | "mechanic_alert"
- "subtype":
  - لـ "stop": واحد من "stop_sign" | "red_light" | "pedestrian" | "karrossa" | "gendarme_check"
  - لـ "overtake": واحد من "dashed_ok" | "solid_no" | "curve_no"
  - لـ "park": واحد من "blue_ok" | "red_white_no"
  - لـ "lights": واحد من "low_beam" | "high_beam" | "fog_lights"
  - لـ "speed": واحد من "limit_40" | "limit_60" | "limit_80" | "limit_100"
  - لـ "mechanic_alert": واحد من "engine_heat" | "oil_pressure" | "brake_fault" | "battery_fault" | "tire_pressure"
- "signLabel": نص قصير ومختلف للبلاكة (مثل "حاجز الجدارمية"، "السرعة 80"، "السرعة 100"، "منعرج خطير"، "ضباب كثيف"، "عطل بطارية"، "ضغط العجلات")
- "promptDarija": جملة جديدة قصيرة ومضحكة من المونيتور بالدارجة توجه اللاعب عملياً (أقل من 14 كلمة)
- "successDarija": تعليق المونيتور المضحك عند النجاح بالدارجة
- "failDarija": تعليق المونيتور أو الجدارمي أو مول الكروسة عند المخالفة بالدارجة
- "karrossaLine": جملة طريفة لمول الكروسة أو الجدارمي أو الراجلين إذا كان هناك تفاعل (أو "" إذا لم يكن)
- "speedLimit": رقم (40 أو 60 أو 80 أو 100 لنوع speed، أو 50 لغيرها)
- "politenessDelta": رقم صحيح بين 3 و 7

أرجع JSON Array صالح فقط بدون أي نص إضافي.
        """.trimIndent()
    }
}
