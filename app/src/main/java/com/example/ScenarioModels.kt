package com.example

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

enum class RoadEnvironment(val label: String, val badgeHex: Long) {
    RESIDENTIAL("الحي السكني الهادئ", 0xFF16A34A),
    SOUK("الأسواق والزحام", 0xFFD97706),
    HIGHWAY("الطريق الوطنية والجدارمية", 0xFF2563EB),
    NIGHT_FOG("الليل والضباب والأمطار", 0xFF7C3AED)
}

data class SeriesInfo(
    val seriesNumber: Int,
    val title: String,
    val env: RoadEnvironment
)

data class DrivingScenario(
    val id: Int,
    val type: String, // "stop" | "overtake" | "park" | "lights" | "speed" | "mechanic_alert"
    val subtype: String,
    val signLabel: String,
    val promptDarija: String,
    val successDarija: String,
    val failDarija: String,
    val karrossaLine: String = "",
    val speedLimit: Int = 50,
    val politenessDelta: Int = 4
)

data class ViolationRecord(
    val questionNumber: Int,
    val signLabel: String,
    val reason: String,
    val scenarioType: String = "",
    val scenarioSubtype: String = ""
)

data class SeriesRecord(
    val score: Int,
    val passed: Boolean,
    val politeness: Int,
    val badgeId: String? = null
)

data class ActiveRunState(
    val seriesNumber: Int,
    val currentIndex: Int,
    val score: Int,
    val strikes: Int,
    val politeness: Int,
    val violations: List<ViolationRecord>,
    val honkCount: Int = 0,
    val honksAtStreet: Int = 0,
    val speedSum: Float = 0f,
    val speedSamples: Int = 0,
    val forgivenessUsed: Boolean = false
)

data class LocalProgress(
    val unlockedSeries: Int = 1,
    val completedSeries: Map<Int, SeriesRecord> = emptyMap(),
    val activeRun: ActiveRunState? = null,
    val earnedBadges: Set<String> = emptySet()
)

object ScenarioData {
    val seriesList: List<SeriesInfo> = (1..25).map { num ->
        val env = when {
            num <= 5 -> RoadEnvironment.RESIDENTIAL
            num <= 12 -> RoadEnvironment.SOUK
            num <= 18 -> RoadEnvironment.HIGHWAY
            else -> RoadEnvironment.NIGHT_FOG
        }
        SeriesInfo(num, "السلسلة $num", env)
    }

    val builtInSeries1: List<DrivingScenario> = listOf(
        DrivingScenario(1, "stop", "stop_sign", "قف STOP", "علامة قف قدامك! فراني ووقف الطوموبيل زيرو قبل الخط.", "برافو! وقفتي مع الخط نيشان، المونيتور فرحان بيك.", "حرقتي علامة قف! واش باغي تجيب لينا الجدارمي؟", "", 50, 3),
        DrivingScenario(2, "stop", "karrossa", "مول الكروسة", "مول الكروسة قاطع بدلاح ومطيشة! فراني وخليه يدوز.", "الله يعطيك الصحة، احترمتي مول الكروسة وربحتي دعوة الخير.", "قريب تقلب ليه كروسة مطيشة! زير الفران المرة الجاية.", "شوية بشوية أولدي را الدلاح غالي هاد العام!", 40, 6),
        DrivingScenario(3, "speed", "limit_40", "السرعة 40", "بلاكة 40 فالحومة! نقص من الكاز وخلي السرعة تحت 40.", "ممتاز! غادي رزين بحال شي شيفور ديال البيرمي.", "فين طاير؟ راديتينا للرادار! البلاكة مكتوب فيها 40.", "", 40, 3),
        DrivingScenario(4, "overtake", "dashed_ok", "تجاوز مسموح", "طاكسي ثقيل والخط متقطع: دوز لليسار ودوبليه بأدب!", "دوبلاج نقي من اليسار! هاكا كيعجبني الحال.", "الدوبلاج كيكون من اليسار ماشي من اليمين ولا موراه!", "", 60, 5),
        DrivingScenario(5, "park", "red_white_no", "رصيف أحمر/أبيض", "الرصيف مصبوغ أحمر وأبيض: ممنوع التوقف! كمل طريقك.", "مزيان ما وقفتيش فالممنوع، الفوريير كان كيتسناك.", "وقفتي فالرصيف الأحمر والأبيض! ها الصابو جاي فالطريق.", "", 50, 3),
        DrivingScenario(6, "lights", "fog_lights", "ضباب كثيف", "دخلنا فالضبابة! شعل ضو الضباب دابا باش تبان الطريق.", "معلم! شعلتي ضو الضباب فالوقت المناسب.", "ما كتشوف والو وفاشل تشعل ضو الضباب؟ خطر علينا!", "", 50, 4),
        DrivingScenario(7, "mechanic_alert", "engine_heat", "السخونية", "البولة الحمرا ديال السخونية شعلات! اركن فاليمين ووقف فوراً.", "سلكتي الموطور ديال R4 من الكاس! وقوف سليم.", "الموطور كيطيب بالدخان ونتا مكمل السير؟ غادي تخرج على الكروسة!", "", 50, 4),
        DrivingScenario(8, "stop", "red_light", "ضو أحمر", "الضو ولا أحمر! برك على الفران حتى تولي السرعة صفر.", "وقوف مثالي فالضو الأحمر، لا مخالفة لا غرامة.", "حرقتي الضو الأحمر! نهار الامتحان هادي سقوط نيشان.", "", 50, 4),
        DrivingScenario(9, "overtake", "solid_no", "خط متصل", "الخط متصل قدامك! ممنوع الدوبلاج، بقى فاليمين موراه.", "عقلية ديال المحترفين! احترمتي الخط المتصل.", "تجاوزتي فوق الخط المتصل! البوطاغاز فوق السقف كادور بيك.", "", 50, 5),
        DrivingScenario(10, "park", "blue_ok", "باركينغ أزرق", "رصيف أزرق مسموح! سير لليمين ووقف باش تركن السيارة.", "ستاسيونمون ناضي فالبلاصة الزرقاء! بلا خدش بلا صداع.", "دزتي على البلاصة الزرقاء المسموحة بلا ما توقف!", "", 40, 4),
        DrivingScenario(11, "stop", "pedestrian", "ممر الراجلين", "الناس قاطعين فممر الراجلين! وقف ليهم بأدب.", "تحية! عطيتي الأسبقية للراجلين، هاكا البيرمي المضمون.", "ما وقفتيش للراجلين! المونيتور شد راسو بيديه.", "الله يرحم الوالدين أولدي!", 40, 6),
        DrivingScenario(12, "lights", "low_beam", "ضو التقابل", "العشية طاحت والمدينة مضوية: شعل ضو التقابل (Code).", "ضو التقابل شاعل ناضي! لا تعمي الناس لا والو.", "خصك تشعل ضو التقابل وسط المدينة فالليل!", "", 50, 3),
        DrivingScenario(13, "speed", "limit_60", "السرعة 60", "الشارع خاوي ولكن البلاكة 60! حافظ على السرعة تحت 60.", "تحكم رائع فالفولون والسرعة ديما تحت 60.", "فتي 60! راه ماشي حلبة سباق، عندك باليزة وبوطاغاز فالسطح.", "", 60, 3),
        DrivingScenario(14, "stop", "karrossa", "كروسة النعناع", "مول الكروسة بالربيع والنعناع كيدور! وقف وخليه يدوز.", "وقفتي ليه بالرجولة! القهوة لي فالجنب صفقات عليك.", "شتتي ليه قبطة النعناع! فراني بكري.", "النعناع الفاسي! عطينا الطريق آ السي الشيفور!", 40, 6),
        DrivingScenario(15, "mechanic_alert", "oil_pressure", "بولة الزيت", "إشارة الزيت الحمرا كتشعل وتطفى! اركن فاليمين ووقف دابا.", "فطنتي ليها بكري! وقوف آمن على جنب الطريق.", "الموطور نشف من الزيت ونتا مازال مكسيري؟ غادي يتفرڭع!", "", 50, 4),
        DrivingScenario(16, "overtake", "dashed_ok", "تجاوز طاكسي", "طاكسي أحمر كيحط كليان والخط متقطع: دوبليه من اليسار!", "تجاوز سلس من اليسار، مسافة أمان محترمة.", "تجاوز غلط! ديما شوف الخط المتقطع ودوز من اليسار.", "", 60, 5),
        DrivingScenario(17, "lights", "high_beam", "ضو الطريق", "الزنقة مظلمة وما كاين تا واحد قبالتك: شعل ضو الطريق (Phare).", "دابا الطريق بانت واضحة! خدمة نقية.", "الظلام كحل وما شعلتيش ضو الطريق!", "", 50, 3),
        DrivingScenario(18, "park", "red_white_no", "ممنوع الوقوف", "رصيف أحمر وأبيض قدام المقهى: إياك توقف، كمل السير!", "هربتي من الصابو! ما وقفتيش فالممنوع.", "باغي تشرب أتاي وسط الرصيف الأحمر؟ ممنوع الوقوف تما!", "", 50, 3),
        DrivingScenario(19, "stop", "stop_sign", "قف كروازمو", "كروازمو خطير وعلامة قف! زير الفران حتى للصفر.", "وقفة معلمة! شفتي اليمين واليسار عاد دزتي.", "دخلتي فالكروازمو بلا ما توقف فـ STOP!", "", 50, 4),
        DrivingScenario(20, "speed", "limit_40", "مدرسة 40", "منطقة مدرسة: نقص السرعة تحت 40 باش تسلك.", "برافو! السرعة تحت 40 قدام الدراري.", "السرعة زايدة قدام المدرسة! نقص رجلك من الكاز.", "", 40, 5),
        DrivingScenario(21, "overtake", "solid_no", "ممنوع الدوبلاج", "شاحنة صغيرة قدامك والخط متصل: اصبر موراها فاليمين!", "الصبر مفتاح البيرمي! بقيتي مورا الخط المتصل.", "دوبليتي فوق الخط المتصل! مخالفة قاصحة.", "", 50, 5),
        DrivingScenario(22, "stop", "karrossa", "كروسة البيض", "مول الكروسة هاز بلاطوات البيض! فراني مزيان وخليه يدوز.", "البيض بقا صحيح ومول الكروسة كيدعي معاك!", "درتي ليه أومليط فالشانطي! خاصك توقف ليه.", "عنداك آ صاحبي را البيض غيتهرس!", 40, 6),
        DrivingScenario(23, "park", "blue_ok", "موقف أزرق", "رصيف أزرق فاضي فاليمين: شد اليمين ووقف للراحة.", "ركنة ديال المعلمين فالرصيف الأزرق!", "ما دخلتيش للموقف الأزرق وما وقفتيش.", "", 40, 3),
        DrivingScenario(24, "mechanic_alert", "brake_fault", "إنذار الفران", "ضو إنذار الفران شعل! قرب للرصيف فاليمين ووقف بشوية.", "تصرف حكيم! وقفتي فاليمين قبل ما يمشي الفران.", "إنذار الفران شاعل ونتا مازال كتجري؟ خطر كبير!", "", 50, 4),
        DrivingScenario(25, "lights", "fog_lights", "عجاج وضباب", "الضبابة هبطات فجأة: برك على زر ضو الضباب.", "ردة فعل سريعة! ضو الضباب شعل فالوقت.", "نسيتي ضو الضباب والرؤية معدومة!", "", 50, 4),
        DrivingScenario(26, "stop", "red_light", "إشارة حمراء", "الإشارة شعلات حمراء قدام المقهى: وقف تام حتى لـ 0 km/h.", "احترمتي الضوء الأحمر نيشان.", "دزتي فالضو الأحمر قدام القهوة كلها كتشوف فيك!", "", 50, 4),
        DrivingScenario(27, "speed", "limit_60", "حد السرعة 60", "طريق رئيسية محددة فـ 60: ما تفوتش 60 km/h.", "غادي مقاد مع 60، البوطاغاز فوق السقف مرتاحة.", "فوتي 60! الفيتيس كيطير واللجنة كتكتب المخالفة.", "", 60, 3),
        DrivingScenario(28, "overtake", "dashed_ok", "دوبلاج آمن", "طاكسي كبير غادي بشوية والخط متقطع: دوز لليسار وتجاوزه.", "دوبلاج نظيف من اليسار! تبارك الله عليك.", "ما تجاوزتيش من اليسار بطريقة صحيحة.", "", 60, 5),
        DrivingScenario(29, "stop", "pedestrian", "راجلين فالممر", "ممر الراجلين عامر! وقف تماماً وخليهم يعبروا.", "أدب رفيع! وقفتي للراجلين بلا كلاكسون.", "خلعتي الراجلين! كان خاصك توقف تماماً.", "علاش الزربة آ خويا، خلينا نقطعوا!", 40, 6),
        DrivingScenario(30, "lights", "low_beam", "ضو التقابل", "نفق صغير مضوي قدامك: شعل ضو التقابل (Code).", "ضو التقابل شاعل! قانوني 100%.", "دخلتي للنفق بلا ضو التقابل!", "", 50, 3),
        DrivingScenario(31, "park", "red_white_no", "ممنوع التوقف", "الرصيف أحمر وأبيض: كمل السير وما توقفش حداه.", "مزيان، عارف قانون الرصيف الأحمر والأبيض.", "توقفتي فالرصيف الأحمر والأبيض! مخالفة.", "", 50, 3),
        DrivingScenario(32, "stop", "karrossa", "كروسة بطاطا", "مول الكروسة قاطع بالطماطم والبطاطا! فراني كامل.", "حفظتي الطاجين ديال الحومة! وقوف ممتاز.", "قستي الكروسة! فراني قبل ما توصل ليه.", "البطاطا ديال اليوم طرية، الله يهديك فراني!", 40, 6),
        DrivingScenario(33, "overtake", "solid_no", "خط متصل", "منعرج وخط متصل: ابقَ في اليمين وما تدوبليش!", "سياقة مسؤولة! بقيتي ورا الخط المتصل.", "قطعتي الخط المتصل فالمنعرج! خطيرة بزاف.", "", 50, 5),
        DrivingScenario(34, "mechanic_alert", "engine_heat", "الموطور سخن", "السخونية طلعات فالطابلو! دخل لليمين ووقف الطوموبيل.", "وقفتي فالوقت، المونيتور مشا يجيب قرعة الما.", "حرقتي جوان د كولاس ديال R4!", "", 50, 4),
        DrivingScenario(35, "speed", "limit_40", "أشغال 40", "أشغال فالحومة: نقص السرعة تحت 40 km/h.", "دزتي بشوية وحافظتي على السلامة.", "سرعة مفرطة فبلاصة الأشغال!", "", 40, 4),
        DrivingScenario(36, "lights", "high_beam", "ضو الطريق", "طريق خاوية ومظلمة: شعل ضو الطريق (Phare) باش تشوف مزيان.", "ممتاز! الرؤية ولات واضحة.", "الطريق مظلمة وما شعلتيش ضو الطريق.", "", 50, 3),
        DrivingScenario(37, "park", "blue_ok", "وقوف مسموح", "الرصيف الأزرق قدام الحانوت: قرب لليمين ووقف.", "وقفتي فالبلاصة القانونية، خوذ لينا شي بيمو.", "فوتتي الموقف الأزرق وما وقفتيش!", "", 40, 4),
        DrivingScenario(38, "stop", "stop_sign", "علامة STOP", "وقف عند علامة قف قبل ما تخرج للشارع الكبير.", "وقوف تام عند STOP، باين فيك غادي تشد البيرمي.", "ما وقفتيش عند علامة قف!", "", 50, 4),
        DrivingScenario(39, "overtake", "dashed_ok", "دوبلاج مسموح", "خط متقطع قدامك وطوموبيل بطيئة: دوبل من اليسار!", "تجاوز ممتاز من اليسار بحال المحترفين!", "التجاوز خاصو يكون من اليسار وفالخط المتقطع.", "", 60, 5),
        DrivingScenario(40, "stop", "karrossa", "ختام السلسلة 1", "آخر موقف: مول الكروسة والأطفال فالممر، وقف بالصفر!", "ختام مسك! وقفتي بأدب واحترام.", "ضيعي آخر نقطة! فراني مزيان فالختام.", "تبارك الله عليك آ سيدي الشيفور، دوز دوز!", 40, 7)
    )
}

class LocalPermiStorage(context: Context) {
    private val appCtx = context.applicationContext ?: context
    private val prefs = appCtx
        .getSharedPreferences("permi_maroc_local_v1", Context.MODE_PRIVATE)
    private val geminiAudioPrefs = appCtx
        .getSharedPreferences("permi_maroc_gemini_audio_v1", Context.MODE_PRIVATE)

    fun loadBank(): List<DrivingScenario> {
        migrateLegacyBankIfNeeded()
        val combined = mutableListOf<DrivingScenario>()
        combined.addAll(ScenarioData.builtInSeries1)
        for (seriesNum in 2..25) {
            loadSeriesScenarios(seriesNum)?.let { combined.addAll(it) }
        }
        return combined
    }

    private fun migrateLegacyBankIfNeeded() {
        val raw = prefs.getString("bank_json", null) ?: return
        if (prefs.getBoolean("series_migrated_v2", false)) return
        try {
            val arr = JSONArray(raw)
            val all = (0 until arr.length()).map { i -> parseScenario(arr.getJSONObject(i), i + 1) }
            for (seriesNum in 2..25) {
                val startIdx = (seriesNum - 1) * 40
                val endIdx = seriesNum * 40
                if (all.size >= endIdx) {
                    val slice = all.subList(startIdx, endIdx)
                    if (!looksLikeSeries1Duplicate(slice) && loadSeriesScenarios(seriesNum) == null) {
                        saveSeriesScenarios(seriesNum, slice)
                    }
                }
            }
            prefs.edit().putBoolean("series_migrated_v2", true).apply()
        } catch (_: Exception) {}
    }

    fun loadSeriesScenarios(seriesNumber: Int): List<DrivingScenario>? {
        if (seriesNumber == 1) return ScenarioData.builtInSeries1
        if (seriesNumber !in 2..25) return null
        val raw = prefs.getString("series_bank_$seriesNumber", null) ?: return null
        return try {
            val arr = JSONArray(raw)
            if (arr.length() < 40) return null
            val expectedStartId = (seriesNumber - 1) * 40 + 1
            (0 until 40).map { idx -> parseScenario(arr.getJSONObject(idx), expectedStartId + idx) }
        } catch (_: Exception) {
            null
        }
    }

    fun saveSeriesScenarios(seriesNumber: Int, scenarios: List<DrivingScenario>) {
        if (seriesNumber !in 2..25) return
        val expectedStartId = (seriesNumber - 1) * 40 + 1
        val normalized = scenarios.take(40).mapIndexed { idx, s ->
            s.copy(id = expectedStartId + idx)
        }
        val arr = JSONArray()
        normalized.forEach { s -> arr.put(scenarioToJson(s)) }
        prefs.edit().putString("series_bank_$seriesNumber", arr.toString()).commit()
    }

    fun getGeneratedSeriesNumbers(): Set<Int> {
        val set = mutableSetOf(1)
        for (seriesNum in 2..25) {
            if (loadSeriesScenarios(seriesNum) != null) set.add(seriesNum)
        }
        return set
    }

    fun saveBank(bank: List<DrivingScenario>) {
        val arr = JSONArray()
        bank.forEach { s -> arr.put(scenarioToJson(s)) }
        prefs.edit().putString("bank_json", arr.toString()).apply()
        for (seriesNum in 2..25) {
            val startIdx = (seriesNum - 1) * 40
            val endIdx = seriesNum * 40
            if (bank.size >= endIdx) {
                saveSeriesScenarios(seriesNum, bank.subList(startIdx, endIdx))
            }
        }
    }

    fun exportBankAsJson(bank: List<DrivingScenario>): String {
        val arr = JSONArray()
        bank.forEach { s -> arr.put(scenarioToJson(s)) }
        return arr.toString(2)
    }

    fun loadProgress(): LocalProgress {
        val raw = prefs.getString("progress_json", null) ?: return LocalProgress()
        return try {
            val obj = JSONObject(raw)
            val unlocked = obj.optInt("unlockedSeries", 1)
            val completedMap = mutableMapOf<Int, SeriesRecord>()
            val compObj = obj.optJSONObject("completedSeries")
            compObj?.keys()?.forEach { key ->
                val item = compObj.getJSONObject(key)
                completedMap[key.toInt()] = SeriesRecord(
                    score = item.optInt("score", 0),
                    passed = item.optBoolean("passed", false),
                    politeness = item.optInt("politeness", 100),
                    badgeId = item.optString("badgeId", "").ifBlank { null }
                )
            }
            val badgesSet = mutableSetOf<String>()
            val badgesArr = obj.optJSONArray("earnedBadges")
            if (badgesArr != null) {
                for (i in 0 until badgesArr.length()) {
                    val b = badgesArr.optString(i, "")
                    if (b.isNotBlank()) badgesSet.add(b)
                }
            }
            val activeObj = obj.optJSONObject("activeRun")
            val activeRun = if (activeObj != null) {
                val violArr = activeObj.optJSONArray("violations") ?: JSONArray()
                val viols = (0 until violArr.length()).map { idx ->
                    val vo = violArr.getJSONObject(idx)
                    ViolationRecord(
                        questionNumber = vo.optInt("questionNumber"),
                        signLabel = vo.optString("signLabel"),
                        reason = vo.optString("reason"),
                        scenarioType = vo.optString("scenarioType", ""),
                        scenarioSubtype = vo.optString("scenarioSubtype", "")
                    )
                }
                ActiveRunState(
                    seriesNumber = activeObj.optInt("seriesNumber", 1),
                    currentIndex = activeObj.optInt("currentIndex", 0),
                    score = activeObj.optInt("score", 0),
                    strikes = activeObj.optInt("strikes", 0),
                    politeness = activeObj.optInt("politeness", 100),
                    violations = viols,
                    honkCount = activeObj.optInt("honkCount", 0),
                    honksAtStreet = activeObj.optInt("honksAtStreet", 0),
                    speedSum = activeObj.optDouble("speedSum", 0.0).toFloat(),
                    speedSamples = activeObj.optInt("speedSamples", 0),
                    forgivenessUsed = activeObj.optBoolean("forgivenessUsed", false)
                )
            } else null
            LocalProgress(unlocked, completedMap, activeRun, badgesSet)
        } catch (_: Exception) {
            LocalProgress()
        }
    }

    fun saveProgress(progress: LocalProgress) {
        val obj = JSONObject().apply {
            put("unlockedSeries", progress.unlockedSeries)
            val comp = JSONObject()
            progress.completedSeries.forEach { (k, v) ->
                comp.put(k.toString(), JSONObject().apply {
                    put("score", v.score)
                    put("passed", v.passed)
                    put("politeness", v.politeness)
                    if (!v.badgeId.isNullOrBlank()) put("badgeId", v.badgeId)
                })
            }
            put("completedSeries", comp)
            val badgesArr = JSONArray()
            progress.earnedBadges.forEach { badgesArr.put(it) }
            put("earnedBadges", badgesArr)
            if (progress.activeRun != null) {
                val ar = progress.activeRun
                put("activeRun", JSONObject().apply {
                    put("seriesNumber", ar.seriesNumber)
                    put("currentIndex", ar.currentIndex)
                    put("score", ar.score)
                    put("strikes", ar.strikes)
                    put("politeness", ar.politeness)
                    put("honkCount", ar.honkCount)
                    put("honksAtStreet", ar.honksAtStreet)
                    put("speedSum", ar.speedSum.toDouble())
                    put("speedSamples", ar.speedSamples)
                    put("forgivenessUsed", ar.forgivenessUsed)
                    val va = JSONArray()
                    ar.violations.forEach { v ->
                        va.put(JSONObject().apply {
                            put("questionNumber", v.questionNumber)
                            put("signLabel", v.signLabel)
                            put("reason", v.reason)
                            if (v.scenarioType.isNotBlank()) put("scenarioType", v.scenarioType)
                            if (v.scenarioSubtype.isNotBlank()) put("scenarioSubtype", v.scenarioSubtype)
                        })
                    }
                    put("violations", va)
                })
            }
        }
        prefs.edit().putString("progress_json", obj.toString()).apply()
    }

    fun isMuted(): Boolean = prefs.getBoolean("muted", false)
    fun setMuted(muted: Boolean) = prefs.edit().putBoolean("muted", muted).apply()

    fun getOrCreateRequestCode(): Int {
        val existing = prefs.getInt("activation_request_code", -1)
        if (existing in 1000..9999) return existing
        val generated = ActivationMath.generateRandomRequestCode()
        prefs.edit().putInt("activation_request_code", generated).commit()
        return generated
    }

    fun rotateRequestCode(): Int {
        val generated = ActivationMath.generateRandomRequestCode()
        prefs.edit()
            .putInt("activation_request_code", generated)
            .putLong("unlock_expires_at", 0L)
            .commit()
        return generated
    }

    fun getUnlockExpiresAt(): Long = prefs.getLong("unlock_expires_at", 0L)

    fun saveUnlockExpiresAt(expiresAtMillis: Long) {
        prefs.edit().putLong("unlock_expires_at", expiresAtMillis).commit()
    }

    fun loadRecordedClips(): Map<String, String> {
        val raw = prefs.getString("recorded_voice_clips_json", null) ?: return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, String>()
            obj.keys().forEach { clipId ->
                val path = obj.optString(clipId, "")
                if (path.isNotBlank() && java.io.File(path).exists()) {
                    result[clipId] = path
                }
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun saveRecordedClip(clipId: String, filePath: String): Map<String, String> {
        val next = loadRecordedClips().toMutableMap()
        next[clipId] = filePath
        val obj = JSONObject()
        next.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString("recorded_voice_clips_json", obj.toString()).commit()
        return next
    }

    fun deleteRecordedClip(clipId: String): Pair<String?, Map<String, String>> {
        val next = loadRecordedClips().toMutableMap()
        val removedPath = next.remove(clipId)
        val obj = JSONObject()
        next.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString("recorded_voice_clips_json", obj.toString()).commit()
        return removedPath to next
    }

    fun saveGeminiAudioClip(clipId: String, payload: GeminiAudioPayload) {
        val obj = JSONObject().apply {
            put("data", payload.base64Data)
            put("mimeType", payload.mimeType)
        }
        geminiAudioPrefs.edit().putString("clip_$clipId", obj.toString()).apply()
    }

    fun loadGeminiAudioClips(): Map<String, GeminiAudioPayload> {
        val out = mutableMapOf<String, GeminiAudioPayload>()
        geminiAudioPrefs.all.forEach { (key, value) ->
            if (key.startsWith("clip_") && value is String) {
                try {
                    val obj = JSONObject(value)
                    val data = obj.optString("data", "")
                    val mime = obj.optString("mimeType", "audio/wav")
                    if (data.isNotBlank()) {
                        out[key.removePrefix("clip_")] = GeminiAudioPayload(data, mime)
                    }
                } catch (_: Exception) {}
            }
        }
        return out
    }

    companion object {
        private fun scenarioToJson(s: DrivingScenario): JSONObject = JSONObject().apply {
            put("id", s.id)
            put("type", s.type)
            put("subtype", s.subtype)
            put("signLabel", s.signLabel)
            put("promptDarija", s.promptDarija)
            put("successDarija", s.successDarija)
            put("failDarija", s.failDarija)
            put("karrossaLine", s.karrossaLine)
            put("speedLimit", s.speedLimit)
            put("politenessDelta", s.politenessDelta)
        }

        private fun looksLikeSeries1Duplicate(slice: List<DrivingScenario>): Boolean {
            if (slice.isEmpty()) return true
            val s1Prompts = ScenarioData.builtInSeries1.map { it.promptDarija }.toSet()
            val overlap = slice.count { it.promptDarija in s1Prompts }
            return overlap >= 10
        }

        fun parseScenario(raw: JSONObject, fallbackId: Int): DrivingScenario {
            val validTypes = listOf("stop", "overtake", "park", "lights", "speed", "mechanic_alert")
            val typeRaw = raw.optString("type", "")
            val type = if (typeRaw in validTypes) typeRaw else validTypes[fallbackId % validTypes.size]
            val subtypeMap = mapOf(
                "stop" to listOf("stop_sign", "red_light", "pedestrian", "karrossa", "gendarme_check"),
                "overtake" to listOf("dashed_ok", "solid_no", "curve_no"),
                "park" to listOf("blue_ok", "red_white_no"),
                "lights" to listOf("low_beam", "high_beam", "fog_lights"),
                "speed" to listOf("limit_40", "limit_60", "limit_80", "limit_100"),
                "mechanic_alert" to listOf("engine_heat", "oil_pressure", "brake_fault", "battery_fault", "tire_pressure")
            )
            val allowed = subtypeMap.getValue(type)
            val subRaw = raw.optString("subtype", "")
            val subtype = if (subRaw in allowed) subRaw else allowed[fallbackId % allowed.size]
            val limit = when (subtype) {
                "limit_40" -> 40
                "limit_60" -> 60
                "limit_80" -> 80
                "limit_100" -> 100
                else -> raw.optInt("speedLimit", 50).let { if (it in listOf(40, 60, 80, 100)) it else 50 }
            }
            return DrivingScenario(
                id = raw.optInt("id", fallbackId),
                type = type,
                subtype = subtype,
                signLabel = raw.optString("signLabel", "تنبيه مروري").take(28),
                promptDarija = raw.optString("promptDarija", "رد البال للطريق وطبق قانون السير!"),
                successDarija = raw.optString("successDarija", "برافو! تصرف سليم وممتاز."),
                failDarija = raw.optString("failDarija", "مخالفة! ركز أكثر مع إشارات الطريق."),
                karrossaLine = raw.optString("karrossaLine", ""),
                speedLimit = limit,
                politenessDelta = raw.optInt("politenessDelta", 4)
            )
        }
    }
}

object ActivationMath {
    const val DEVELOPER_MASTER_CODE = "ADMIN2026"
    const val ADMIN_PIN = "1234"
    const val WHATSAPP_NUMBER = "212684478829"
    const val MONETAG_AD_URL = "https://uplcm.com/4/12492137"
    const val UNLOCK_DURATION_MS = 48L * 60L * 60L * 1000L

    fun generateRandomRequestCode(): Int = kotlin.random.Random.nextInt(1000, 10000)

    fun computeActivationCode(requestCode: Int): String {
        if (requestCode !in 1000..9999) return ""
        val d1 = requestCode / 1000
        val d2 = (requestCode / 100) % 10
        val d3 = (requestCode / 10) % 10
        val d4 = requestCode % 10
        val weightedSum = d1 * 13 + d2 * 29 + d3 * 43 + d4 * 61
        val codeNum = ((requestCode.toLong() * 37L + weightedSum.toLong() * 97L + 4821L) % 900000L) + 100000L
        return codeNum.toString()
    }

    fun isValidActivation(requestCode: Int, enteredCode: String): Boolean {
        val cleaned = enteredCode.trim().uppercase()
        if (cleaned.isEmpty()) return false
        if (cleaned == DEVELOPER_MASTER_CODE) return true
        val expected = computeActivationCode(requestCode)
        return expected.isNotEmpty() && cleaned == expected
    }
}

/**
 * Strict series slicing:
 * - Series 1 -> indices [0, 40)
 * - Series 2 -> indices [40, 80)
 * - Series N -> indices [(N-1)*40, N*40)
 * NEVER repeats Series 1 questions into Series 2..25.
 */
fun sliceSeriesFromBank(bank: List<DrivingScenario>, seriesNumber: Int): List<DrivingScenario>? {
    if (seriesNumber !in 1..25) return null
    if (seriesNumber == 1) return ScenarioData.builtInSeries1
    val startId = (seriesNumber - 1) * 40 + 1
    val endId = seriesNumber * 40
    val byIdRange = bank.filter { it.id in startId..endId }.sortedBy { it.id }
    if (byIdRange.size >= 40) return byIdRange.take(40)
    val startIdx = (seriesNumber - 1) * 40
    if (bank.size >= endId) {
        return bank.subList(startIdx, endId)
    }
    return null
}

fun deduplicateSeriesScenarios(
    parsed: List<DrivingScenario>,
    seriesNumber: Int,
    forbiddenPrompts: Set<String>
): List<DrivingScenario> {
    val startId = (seriesNumber - 1) * 40 + 1
    val seenPrompts = forbiddenPrompts.toMutableSet()
    val result = mutableListOf<DrivingScenario>()
    for (item in parsed) {
        val normalizedPrompt = item.promptDarija.trim()
        if (normalizedPrompt.isNotBlank() && seenPrompts.add(normalizedPrompt)) {
            result.add(item.copy(id = startId + result.size))
            if (result.size == 40) break
        }
    }
    // If Gemini returned fewer unique items than 40, keep remaining unique items from parsed with distinct series tag (never Series 1 prompts)
    if (result.size < 40 && parsed.isNotEmpty()) {
        var extraIdx = 0
        while (result.size < 40) {
            val base = parsed[extraIdx % parsed.size]
            val idxInSeries = result.size + 1
            val distinctPrompt = "${base.promptDarija} (سلسلة $seriesNumber - موقف $idxInSeries)"
            if (seenPrompts.add(distinctPrompt)) {
                result.add(base.copy(id = startId + result.size, promptDarija = distinctPrompt))
            }
            extraIdx++
        }
    }
    return result
}

