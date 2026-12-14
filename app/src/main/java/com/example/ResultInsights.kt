package com.example

enum class FunnyBadgeId(
    val id: String,
    val title: String,
    val icon: String,
    val funnySubtitle: String
) {
    TAXI_KBIR(
        id = "taxi_kbir",
        title = "شيفور طاكسي كبير",
        icon = "🏅",
        funnySubtitle = "38/40 فأكثر وبلا حتى مخالفة تجاوز! محطة أولاد زيان كتسناك."
    ),
    OULD_NNAS(
        id = "ould_nnas",
        title = "شيفور ولد الناس",
        icon = "🎩",
        funnySubtitle = "الأدب 95%+ واحترام كامل للراجلين! المونيتور بغى يزوجك بنتو."
    ),
    ADOU_KARROSSA(
        id = "adou_karrossa",
        title = "عدو مول الكروسة",
        icon = "🍉",
        funnySubtitle = "كلاكصونيتي أو خوفتي مول الدلاح! سوق الحومة كامل كيدعي عليك."
    ),
    SADIQ_BOLIS(
        id = "sadiq_bolis",
        title = "صديق البوليس المفضل",
        icon = "💸",
        funnySubtitle = "أكثر من 5 مخالفات سرعة أو حرق قف! كرني البروصيات عامر بسميتك."
    ),
    SOUGAN_LHAD(
        id = "sougan_lhad",
        title = "سياقة نهار الحد فالعشية",
        icon = "🐢",
        funnySubtitle = "غادي بشوية بحال يلا خارج تفرج فالبحر! البسكليتات كيدوبليوك."
    );

    val displayWithIcon: String get() = "$title $icon"

    companion object {
        fun fromId(id: String?): FunnyBadgeId? = entries.firstOrNull { it.id == id }
    }
}

data class RunBehaviorStats(
    val score: Int,
    val strikes: Int,
    val politeness: Int,
    val violations: List<ViolationRecord>,
    val honkCount: Int = 0,
    val honksAtStreet: Int = 0,
    val averageSpeedKmh: Float = 45f
)

data class RealExamTip(
    val repeatedViolationLabel: String,
    val repeatCount: Int,
    val adviceDarija: String
)

object ResultInsightsEngine {

    fun evaluateFunnyBadge(stats: RunBehaviorStats): FunnyBadgeId {
        val passed = stats.score >= 32 && stats.strikes < 9
        val overtakeViolations = stats.violations.count { it.scenarioType == "overtake" }
        val pedestrianViolations = stats.violations.count {
            it.scenarioType == "stop" && it.scenarioSubtype == "pedestrian"
        }
        val karrossaViolations = stats.violations.count {
            it.scenarioType == "stop" && it.scenarioSubtype == "karrossa"
        }
        val speedViolations = stats.violations.count { it.scenarioType == "speed" }
        val stopSignViolations = stats.violations.count {
            it.scenarioType == "stop" &&
                (it.scenarioSubtype == "stop_sign" || it.scenarioSubtype == "red_light")
        }

        // Priority checks matching user-specified funny badge criteria
        if (passed && stats.score >= 38 && overtakeViolations == 0) {
            return FunnyBadgeId.TAXI_KBIR
        }
        if (stats.honksAtStreet >= 2 || karrossaViolations >= 1 || stats.honkCount >= 4) {
            return FunnyBadgeId.ADOU_KARROSSA
        }
        if (speedViolations + stopSignViolations > 5) {
            return FunnyBadgeId.SADIQ_BOLIS
        }
        if (stats.politeness >= 95 && pedestrianViolations == 0) {
            return FunnyBadgeId.OULD_NNAS
        }
        if (stats.averageSpeedKmh in 0.1f..31.9f) {
            return FunnyBadgeId.SOUGAN_LHAD
        }

        // Graceful fallback so every finished series unlocks a meaningful funny badge
        return when {
            !passed && (karrossaViolations > 0 || stats.honkCount > 0) -> FunnyBadgeId.ADOU_KARROSSA
            !passed -> FunnyBadgeId.SADIQ_BOLIS
            stats.politeness >= 90 -> FunnyBadgeId.OULD_NNAS
            stats.averageSpeedKmh < 42f -> FunnyBadgeId.SOUGAN_LHAD
            else -> FunnyBadgeId.TAXI_KBIR
        }
    }

    fun buildBreakingNewsHeadline(score: Int, passed: Boolean): String {
        return when {
            !passed ->
                "عاجل: شيفور يزرع الرعب في الحي السكني ويدخل في كروسة الدلاح، والمونيتور يطلب التقاعد المبكر!"
            score in 32..34 ->
                "عاجل: نجح على الحافة! لجنة الامتحان تعطيه البيرمي وتطلب من المواطنين ملازمة البيوت!"
            else ->
                "عاجل: ظهور أسطورة الصوغان بالمغرب، والطاكسيات يطالبون بتوظيفه فوراً!"
        }
    }

    fun buildRealExamTip(violations: List<ViolationRecord>): RealExamTip {
        if (violations.isEmpty()) {
            return RealExamTip(
                repeatedViolationLabel = "سياقة مثالية بدون مخالفات",
                repeatCount = 0,
                adviceDarija = "فالامتحان التطبيقي الحقيقي، حافظ على نفس الانضباط: توقف 100% عند خط سطوب لمدة ثانيتين، راقب المرايات قبل أي تغيير للمسار، وحافظ على مسافة الأمان."
            )
        }

        val grouped = violations.groupBy { classifyViolationCategory(it) }
        val topEntry = grouped.maxByOrNull { it.value.size } ?: return RealExamTip(
            repeatedViolationLabel = violations.first().signLabel,
            repeatCount = 1,
            adviceDarija = "فالامتحان التطبيقي، ركز مزيان مع البلايك وعلامات الأرض قبل ما تتصرف ووازن بين الفران والكاز."
        )

        val category = topEntry.key
        val sampleLabel = topEntry.value.first().signLabel
        val count = topEntry.value.size

        val advice = when (category) {
            "stop_sign" ->
                "فالامتحان التطبيقي، الرويضة خاصها توقف 100% عند خط سطوب لمدة ثانيتين (العداد 0 km/h)، ماشي غير تنقص السرعة. شوف اليمين واليسار عاد دوز."
            "red_light" ->
                "الضو الأحمر كيتطلب وقوف تام قبل خط التوقف. تجاوز الضو الأحمر وخا فالخطفة كيعني السقوط الفوري قدام الممتحن."
            "pedestrian_karrossa" ->
                "فـ ممر الراجلين ومع مول الكروسة، الأولوية المطلقة للراجلين! وقف تماماً وبلا ما تكلاكسوني عليهم حتى يخوى الممر بالكامل."
            "speed" ->
                "نهار الامتحان، المراقب كيتابع العداد مباشرة. بمجرد تشوف بلاكة السرعة (40 أو 60 أو 80)، نقص من الكاز قبل العلامة وما تفوتش الحد القانوني."
            "overtake_no" ->
                "ممنوع الدوبلاج فوق الخط المتصل أو فالمنعرجات. بقى فاليمين ديالك وحافظ على مسافة الأمان حتى يولي الخط متقطع وتبان الطريق واضحة."
            "overtake_ok" ->
                "باش تنجح فالتجاوز المسموح: راقب المراية الجانبية، دير السينيال لليسار، دوبلي بوضوح من اليسار، وما ترجعش لليمين حتى تشوف العربة فالمراية الوسطى."
            "park" ->
                "الرصيف الأحمر والأبيض ممنوع فيه التوقف والوقوف (خطر الفوريير والصابو)، بينما الرصيف الأزرق مسموح فيه الركن داخل الخطوط المرسومة."
            "lights" ->
                "فالمغرب، ضو التقابل (Code) إجباري وسط المدينة فالليل ومع السيارات، ضو الضباب كيتشعل فالضباب والمطر، وضو الطريق (Phare) فقط خارج المدينة فاش تكون الطريق خاوية."
            "mechanic_alert" ->
                "إلى شعلت بولة حمرا فالطابلو (السخونية، الزيت، أو الفران)، شعل أضواء النجدة وتوجه فوراً لليمين ووقف الطوموبيل بأمان لتفادي الحوادث أو عطب المحرك."
            else ->
                "فالامتحان التطبيقي، كل إشارة عندها إجراء محدد: اقرأ البلاكة بكري، استعمل الفران بتدرج، واحترم الأسبقية والخطوط الأرضية."
        }

        return RealExamTip(
            repeatedViolationLabel = sampleLabel,
            repeatCount = count,
            adviceDarija = advice
        )
    }

    private fun classifyViolationCategory(v: ViolationRecord): String {
        val type = v.scenarioType
        val sub = v.scenarioSubtype
        return when {
            type == "stop" && sub == "stop_sign" -> "stop_sign"
            type == "stop" && sub == "red_light" -> "red_light"
            type == "stop" && (sub == "pedestrian" || sub == "karrossa") -> "pedestrian_karrossa"
            type == "stop" -> "stop_sign"
            type == "speed" -> "speed"
            type == "overtake" && (sub == "solid_no" || sub == "curve_no") -> "overtake_no"
            type == "overtake" -> "overtake_ok"
            type == "park" -> "park"
            type == "lights" -> "lights"
            type == "mechanic_alert" -> "mechanic_alert"
            v.signLabel.contains("قف") || v.reason.contains("STOP") -> "stop_sign"
            v.signLabel.contains("الضو") || v.reason.contains("الأحمر") -> "red_light"
            v.signLabel.contains("الراجلين") || v.signLabel.contains("الكروسة") -> "pedestrian_karrossa"
            v.signLabel.contains("السرعة") || v.reason.contains("الرادار") -> "speed"
            v.signLabel.contains("متصل") || v.reason.contains("المتصل") -> "overtake_no"
            v.signLabel.contains("تجاوز") || v.signLabel.contains("دوبلاج") -> "overtake_ok"
            v.signLabel.contains("رصيف") || v.signLabel.contains("باركينغ") -> "park"
            v.signLabel.contains("ضباب") || v.signLabel.contains("ضو") -> "lights"
            else -> "general"
        }
    }
}
