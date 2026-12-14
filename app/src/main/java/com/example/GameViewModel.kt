package com.example

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import kotlin.math.abs

enum class AppScreen { HOME, PLAY, RESULT }

data class FeedbackBanner(
    val passed: Boolean,
    val message: String
)

data class PolitenessBadge(
    val delta: Int,
    val label: String,
    val stamp: Long = System.nanoTime()
)

data class GameUiState(
    val screen: AppScreen = AppScreen.HOME,
    val bank: List<DrivingScenario> = emptyList(),
    val progress: LocalProgress = LocalProgress(),
    val muted: Boolean = false,
    val genLoading: Boolean = false,
    val genBatch: Int = 0,
    val genStatus: String = "",
    val genError: String = "",
    val generatedSeries: Set<Int> = setOf(1),
    val onDemandSeriesNumber: Int? = null,
    val onDemandLoading: Boolean = false,
    val onDemandError: String = "",
    val requestCode: Int = 1000,
    val unlockExpiresAt: Long = 0L,
    val remainingUnlockMs: Long = 0L,
    val showUnlockDialog: Boolean = false,
    val unlockError: String = "",
    val showAdminPinDialog: Boolean = false,
    val adminPinError: String = "",
    val showAdminCalcDialog: Boolean = false,
    val recordedClips: Map<String, String> = emptyMap(),
    val geminiAudioCount: Int = 0,
    val geminiAudioGenerating: Boolean = false,
    val recordingClipId: String? = null,
    val studioError: String = "",
    val studioStatus: String = "",
    val activeSeries: Int = 1,
    val seriesScenarios: List<DrivingScenario> = emptyList(),
    val currentIndex: Int = 0,
    val score: Int = 0,
    val strikes: Int = 0,
    val politeness: Int = 100,
    val violations: List<ViolationRecord> = emptyList(),
    val feedbackBanner: FeedbackBanner? = null,
    val politenessBadge: PolitenessBadge? = null,
    val karrossaBubble: String = "",
    val earnedBadge: FunnyBadgeId? = null,
    val breakingNewsHeadline: String = "",
    val realExamTip: RealExamTip? = null,
    val forgivenessUsedInSeries: Boolean = false,
    val showMonitorForgivenessDialog: Boolean = false,
    val forgivenessWaitingSeconds: Int = 0,
    val renderState: RenderSceneState = RenderSceneState()
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = LocalPermiStorage(application)
    var audioClipsPlayer: RealAudioClipsPlayer? = null
        set(value) {
            field = value
            value?.recordedClips = _uiState.value.recordedClips
            value?.geminiAudioClips = storage.loadGeminiAudioClips()
        }
    var voiceRecorder: VoiceStudioRecorder? = null

    internal var seriesJsonGenerator: suspend (Int, RoadEnvironment, List<String>) -> Result<String> =
        { seriesNumber, env, avoid ->
            GeminiBatchService.generateSeriesScenarios(seriesNumber, env, avoid)
        }

    internal var geminiAudioGenerator: suspend (String, String) -> Result<GeminiAudioPayload> =
        { phrase, voice ->
            GeminiBatchService.generateDarijaAudioClip(phrase, voice)
        }

    private val _uiState = MutableStateFlow(createInitialUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    // Touch controls
    @Volatile private var gasHeld = false
    @Volatile private var stopHeld = false
    @Volatile private var leftHeld = false
    @Volatile private var rightHeld = false

    private var gameLoopJob: Job? = null
    private var countdownJob: Job? = null
    private var geminiAudioJob: Job? = null
    private var forgivenessJob: Job? = null
    internal var forgivenessTickDelayMs: Long = 1000L
    private var geminiAudioSessionBlocked = false
    private val titleTapTimestamps = ArrayDeque<Long>()
    private var scenarioResolved = false
    private var stopHoldTime = 0f
    private var parkHoldTime = 0f
    private var mechanicHoldTime = 0f
    private var overtakeStartedLeft = false
    private var speedViolated = false
    private var lightTimer = 0f
    private var exhaustTimer = 0f
    private var targetSteerX = 1.65f
    private var streetVoiceTriggeredForScenario = false
    private var brakeSfxCooldownUntilMs = 0L
    private var runHonkCount = 0
    private var runHonksAtStreet = 0
    private var runSpeedSum = 0f
    private var runSpeedSamples = 0

    init {
        startCountdownTicker()
        if (GeminiBatchService.isApiKeyConfigured()) {
            ensureGeminiDarijaAudioPack()
        }
    }

    private fun createInitialUiState(): GameUiState {
        val now = System.currentTimeMillis()
        var expiresAt = storage.getUnlockExpiresAt()
        val reqCode = if (expiresAt > 0L && now >= expiresAt) {
            expiresAt = 0L
            storage.rotateRequestCode()
        } else {
            storage.getOrCreateRequestCode()
        }
        val remaining = (expiresAt - now).coerceAtLeast(0L)
        val geminiClips = storage.loadGeminiAudioClips()
        return GameUiState(
            bank = storage.loadBank(),
            progress = storage.loadProgress(),
            muted = storage.isMuted(),
            generatedSeries = storage.getGeneratedSeriesNumbers(),
            requestCode = reqCode,
            unlockExpiresAt = expiresAt,
            remainingUnlockMs = remaining,
            recordedClips = storage.loadRecordedClips(),
            geminiAudioCount = geminiClips.size
        )
    }

    fun ensureGeminiDarijaAudioPack(force: Boolean = false) {
        if (!force && (!GeminiBatchService.isApiKeyConfigured() || geminiAudioSessionBlocked)) return
        if (geminiAudioJob?.isActive == true) return
        val existing = storage.loadGeminiAudioClips()
        val missing = AudioClipCatalog.geminiSignatureClips.filter { !existing.containsKey(it.clipId) }
        if (missing.isEmpty()) {
            _uiState.update { it.copy(geminiAudioCount = existing.size, geminiAudioGenerating = false) }
            return
        }

        geminiAudioJob = viewModelScope.launch {
            _uiState.update { it.copy(geminiAudioGenerating = true) }
            val currentMap = existing.toMutableMap()
            for (target in missing) {
                val res = geminiAudioGenerator(target.phraseDarija, target.voiceName)
                if (res.isSuccess) {
                    val payload = res.getOrThrow()
                    storage.saveGeminiAudioClip(target.clipId, payload)
                    currentMap[target.clipId] = payload
                    audioClipsPlayer?.geminiAudioClips = currentMap.toMap()
                    _uiState.update {
                        it.copy(
                            geminiAudioCount = currentMap.size,
                            studioStatus = "تم توليد ${currentMap.size}/15 صوت دارجة عبر Gemini!"
                        )
                    }
                } else {
                    geminiAudioSessionBlocked = true
                    if (force) {
                        _uiState.update {
                            it.copy(
                                studioStatus = "النطق الفوري (pitch 0.7) مفعّل، كما يمكنك التسجيل بصوتك من الاستوديو."
                            )
                        }
                    }
                    break
                }
            }
            _uiState.update { it.copy(geminiAudioGenerating = false) }
        }
    }

    private fun startCountdownTicker() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val st = _uiState.value
                if (st.unlockExpiresAt > 0L) {
                    val now = System.currentTimeMillis()
                    val remaining = st.unlockExpiresAt - now
                    if (remaining <= 0L) {
                        val newReqCode = storage.rotateRequestCode()
                        _uiState.update {
                            it.copy(
                                unlockExpiresAt = 0L,
                                remainingUnlockMs = 0L,
                                requestCode = newReqCode
                            )
                        }
                    } else {
                        _uiState.update { it.copy(remainingUnlockMs = remaining) }
                    }
                }
            }
        }
    }

    fun isSeriesUnlocked(seriesNumber: Int): Boolean {
        val st = _uiState.value
        return seriesNumber == 1 ||
            seriesNumber <= st.progress.unlockedSeries ||
            st.remainingUnlockMs > 0L
    }

    fun onSeriesTapped(seriesNumber: Int, resumeRun: ActiveRunState? = null) {
        if (isSeriesUnlocked(seriesNumber)) {
            openSeriesOrGenerate(seriesNumber, resumeRun)
        } else {
            val code = storage.getOrCreateRequestCode()
            _uiState.update {
                it.copy(
                    requestCode = code,
                    showUnlockDialog = true,
                    unlockError = ""
                )
            }
        }
    }

    fun dismissOnDemandDialog() {
        _uiState.update {
            it.copy(
                onDemandSeriesNumber = null,
                onDemandLoading = false,
                onDemandError = ""
            )
        }
    }

    fun retryOnDemandGeneration() {
        val target = _uiState.value.onDemandSeriesNumber ?: return
        openSeriesOrGenerate(target, null)
    }

    private fun openSeriesOrGenerate(seriesNumber: Int, resumeRun: ActiveRunState?) {
        val existingSlice = storage.loadSeriesScenarios(seriesNumber)
            ?: sliceSeriesFromBank(_uiState.value.bank, seriesNumber)
        if (existingSlice != null && existingSlice.size >= 40) {
            startSeriesWithScenarios(seriesNumber, existingSlice, resumeRun)
            return
        }

        if (_uiState.value.onDemandLoading) return
        val seriesInfo = ScenarioData.seriesList.firstOrNull { it.seriesNumber == seriesNumber }
            ?: ScenarioData.seriesList.first()

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    onDemandSeriesNumber = seriesNumber,
                    onDemandLoading = true,
                    onDemandError = ""
                )
            }

            val existingBank = storage.loadBank()
            val forbiddenPrompts = existingBank.map { it.promptDarija.trim() }.toSet()
            val result = seriesJsonGenerator(seriesNumber, seriesInfo.env, forbiddenPrompts.toList())
            if (result.isFailure) {
                _uiState.update {
                    it.copy(
                        onDemandLoading = false,
                        onDemandError = result.exceptionOrNull()?.localizedMessage
                            ?: "تعذر توليد مواقف السلسلة $seriesNumber عبر gemini-3.5-flash-lite."
                    )
                }
                return@launch
            }

            try {
                val arr = JSONArray(result.getOrThrow())
                val startId = (seriesNumber - 1) * 40 + 1
                val parsed = (0 until arr.length()).map { j ->
                    LocalPermiStorage.parseScenario(arr.getJSONObject(j), startId + j)
                }
                if (parsed.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            onDemandLoading = false,
                            onDemandError = "لم يتم استلام مواقف صالحة من Gemini لهذه السلسلة."
                        )
                    }
                    return@launch
                }

                val uniqueSeriesScenarios = deduplicateSeriesScenarios(parsed, seriesNumber, forbiddenPrompts)
                storage.saveSeriesScenarios(seriesNumber, uniqueSeriesScenarios)
                val updatedBank = storage.loadBank()
                val updatedSet = storage.getGeneratedSeriesNumbers()

                _uiState.update {
                    it.copy(
                        bank = updatedBank,
                        generatedSeries = updatedSet,
                        onDemandSeriesNumber = null,
                        onDemandLoading = false,
                        onDemandError = ""
                    )
                }
                startSeriesWithScenarios(seriesNumber, uniqueSeriesScenarios, resumeRun)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        onDemandLoading = false,
                        onDemandError = e.localizedMessage ?: "حدث خطأ أثناء معالجة مواقف السلسلة $seriesNumber."
                    )
                }
            }
        }
    }

    fun dismissUnlockDialog() {
        _uiState.update { it.copy(showUnlockDialog = false, unlockError = "") }
    }

    fun verifyAndActivate(enteredCode: String) {
        val st = _uiState.value
        if (ActivationMath.isValidActivation(st.requestCode, enteredCode)) {
            val expiresAt = System.currentTimeMillis() + ActivationMath.UNLOCK_DURATION_MS
            storage.saveUnlockExpiresAt(expiresAt)
            _uiState.update {
                it.copy(
                    unlockExpiresAt = expiresAt,
                    remainingUnlockMs = ActivationMath.UNLOCK_DURATION_MS,
                    showUnlockDialog = false,
                    unlockError = ""
                )
            }
        } else {
            _uiState.update {
                it.copy(unlockError = "كود التفعيل غير صحيح! تحقق من الرقم أو اطلبه عبر واتساب.")
            }
        }
    }

    fun onTitleTapped() {
        val now = System.currentTimeMillis()
        titleTapTimestamps.addLast(now)
        while (titleTapTimestamps.size > 5) {
            titleTapTimestamps.removeFirst()
        }
        if (titleTapTimestamps.size == 5 && (now - titleTapTimestamps.first()) <= 2500L) {
            titleTapTimestamps.clear()
            _uiState.update {
                it.copy(
                    showAdminPinDialog = true,
                    adminPinError = ""
                )
            }
        }
    }

    fun verifyAdminPin(pin: String) {
        if (pin.trim() == ActivationMath.ADMIN_PIN) {
            _uiState.update {
                it.copy(
                    showAdminPinDialog = false,
                    adminPinError = "",
                    showAdminCalcDialog = true
                )
            }
        } else {
            _uiState.update { it.copy(adminPinError = "كلمة السر غير صحيحة!") }
        }
    }

    fun dismissAdminDialogs() {
        voiceRecorder?.cancelRecording()
        _uiState.update {
            it.copy(
                showAdminPinDialog = false,
                adminPinError = "",
                showAdminCalcDialog = false,
                recordingClipId = null,
                studioError = "",
                studioStatus = ""
            )
        }
    }

    fun startVoiceRecording(clipId: String) {
        audioClipsPlayer?.stopAll()
        val res = voiceRecorder?.startRecording(clipId)
            ?: Result.failure(IllegalStateException("مسجل الصوت غير متاح على هذا الجهاز"))
        if (res.isSuccess) {
            _uiState.update {
                it.copy(
                    recordingClipId = clipId,
                    studioError = "",
                    studioStatus = "جاري التسجيل... تكلم بنبرة مغربية مضحكة ثم اضغط إيقاف!"
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    recordingClipId = null,
                    studioError = res.exceptionOrNull()?.localizedMessage ?: "تعذر بدء التسجيل من الميكروفون."
                )
            }
        }
    }

    fun stopVoiceRecording() {
        val res = voiceRecorder?.stopAndSave()
            ?: Result.failure(IllegalStateException("لا يوجد تسجيل نشط"))
        if (res.isSuccess) {
            val (clipId, path) = res.getOrThrow()
            val updatedMap = storage.saveRecordedClip(clipId, path)
            audioClipsPlayer?.recordedClips = updatedMap
            _uiState.update {
                it.copy(
                    recordedClips = updatedMap,
                    recordingClipId = null,
                    studioError = "",
                    studioStatus = "تم حفظ المقطع الصوتي بنجاح وسيعمل فوراً داخل اللعبة!"
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    recordingClipId = null,
                    studioError = res.exceptionOrNull()?.localizedMessage ?: "تعذر حفظ التسجيل."
                )
            }
        }
    }

    fun previewAudioClip(entry: AudioClipEntry) {
        if (_uiState.value.recordingClipId != null) return
        val customPath = _uiState.value.recordedClips[entry.id]
        audioClipsPlayer?.playPreview(entry, customPath)
    }

    fun deleteRecordedClip(clipId: String) {
        val (removedPath, updatedMap) = storage.deleteRecordedClip(clipId)
        voiceRecorder?.deleteSavedClip(removedPath)
        audioClipsPlayer?.recordedClips = updatedMap
        _uiState.update {
            it.copy(
                recordedClips = updatedMap,
                studioError = "",
                studioStatus = "تمت استعادة الصوت الافتراضي للمقطع."
            )
        }
    }

    fun onMicPermissionDenied() {
        _uiState.update {
            it.copy(
                recordingClipId = null,
                studioError = "يرجى السماح بصلاحية الميكروفون لتسجيل الجملة بصوتك!"
            )
        }
    }

    fun toggleMute() {
        val next = !_uiState.value.muted
        storage.setMuted(next)
        if (next) audioClipsPlayer?.stopAll()
        _uiState.update { it.copy(muted = next) }
    }

    fun testAudio() {
        if (_uiState.value.muted) {
            storage.setMuted(false)
            _uiState.update { it.copy(muted = false) }
        }
        audioClipsPlayer?.testSound()
    }

    fun setControls(gas: Boolean? = null, stop: Boolean? = null, left: Boolean? = null, right: Boolean? = null) {
        gas?.let { gasHeld = it }
        stop?.let { held ->
            if (held && !stopHeld && _uiState.value.renderState.speedKmh > 22f) {
                val now = System.currentTimeMillis()
                if (now >= brakeSfxCooldownUntilMs) {
                    brakeSfxCooldownUntilMs = now + 1500L
                    audioClipsPlayer?.playCategory(AudioCategory.SFX, _uiState.value.muted, preferredClipId = "sfx_brakes")
                }
            }
            stopHeld = held
        }
        left?.let { leftHeld = it }
        right?.let { rightHeld = it }
    }

    fun selectLightMode(mode: String) {
        _uiState.update { st ->
            val next = if (st.renderState.lightMode == mode) "off" else mode
            st.copy(renderState = st.renderState.copy(lightMode = next))
        }
    }

    fun honk() {
        val st = _uiState.value
        val playedHorn = audioClipsPlayer?.playCategory(
            AudioCategory.SFX,
            st.muted,
            preferredClipId = "sfx_vintage_horn"
        )
        if (playedHorn == null) SoundEffectsHelper.playHorn(st.muted)
        if (st.screen != AppScreen.PLAY) return
        val sc = st.seriesScenarios.getOrNull(st.currentIndex) ?: return

        val isStreetReaction = sc.type == "stop" && (sc.subtype == "karrossa" || sc.subtype == "pedestrian")
        runHonkCount++
        if (isStreetReaction) runHonksAtStreet++
        val (delta, msg) = if (isStreetReaction) {
            -5 to "مول الكروسة: حشومة تكلاكسوني عليا! راه غادي دوز دابا."
        } else {
            -2 to "المونيتور: بلا ما تصدع القهوة بالكلاكسون بلا سبب!"
        }
        val nextPoliteness = (st.politeness + delta).coerceIn(0, 100)
        val badge = PolitenessBadge(delta = delta, label = "${delta}% أدب")
        _uiState.update {
            it.copy(
                politeness = nextPoliteness,
                politenessBadge = badge,
                feedbackBanner = FeedbackBanner(false, msg)
            )
        }
        viewModelScope.launch {
            delay(1800)
            _uiState.update { cur ->
                cur.copy(
                    feedbackBanner = if (cur.feedbackBanner?.message == msg) null else cur.feedbackBanner,
                    politenessBadge = if (cur.politenessBadge == badge) null else cur.politenessBadge
                )
            }
        }
    }

    fun startSeries(seriesNumber: Int, resumeRun: ActiveRunState? = null) {
        openSeriesOrGenerate(seriesNumber, resumeRun)
    }

    private fun startSeriesWithScenarios(
        seriesNumber: Int,
        scenarios: List<DrivingScenario>,
        resumeRun: ActiveRunState? = null
    ) {
        val seriesInfo = ScenarioData.seriesList.firstOrNull { it.seriesNumber == seriesNumber }
            ?: ScenarioData.seriesList.first()
        val idx = (resumeRun?.currentIndex ?: 0).coerceIn(0, scenarios.lastIndex)
        val firstSc = scenarios[idx]

        gasHeld = false
        stopHeld = false
        leftHeld = false
        rightHeld = false
        targetSteerX = 1.65f
        runHonkCount = resumeRun?.honkCount ?: 0
        runHonksAtStreet = resumeRun?.honksAtStreet ?: 0
        runSpeedSum = resumeRun?.speedSum ?: 0f
        runSpeedSamples = resumeRun?.speedSamples ?: 0
        forgivenessJob?.cancel()
        resetScenarioTimers()

        _uiState.update {
            it.copy(
                screen = AppScreen.PLAY,
                genError = "",
                activeSeries = seriesNumber,
                seriesScenarios = scenarios,
                currentIndex = idx,
                earnedBadge = null,
                breakingNewsHeadline = "",
                realExamTip = null,
                forgivenessUsedInSeries = resumeRun?.forgivenessUsed ?: false,
                showMonitorForgivenessDialog = false,
                forgivenessWaitingSeconds = 0,
                score = resumeRun?.score ?: 0,
                strikes = resumeRun?.strikes ?: 0,
                politeness = resumeRun?.politeness ?: 100,
                violations = resumeRun?.violations ?: emptyList(),
                feedbackBanner = null,
                politenessBadge = null,
                karrossaBubble = firstSc.karrossaLine,
                renderState = RenderSceneState(
                    env = seriesInfo.env,
                    activeScenario = firstSc,
                    scenarioZ = -52f,
                    hazardCrossX = -2.6f,
                    slowVehicleZ = -46f
                )
            )
        }
        audioClipsPlayer?.stopAll()
        if (GeminiBatchService.isApiKeyConfigured()) {
            ensureGeminiDarijaAudioPack()
        }
        audioClipsPlayer?.unlockAudioAndGreet(_uiState.value.muted)
        audioClipsPlayer?.playMonitorSpeech(
            category = AudioCategory.RIGHT_SOUNDS,
            textForFallback = firstSc.promptDarija,
            muted = _uiState.value.muted,
            preferredClipId = AudioClipCatalog.promptClipIdForScenario(firstSc),
            allowCategoryFallback = false,
            interruptCurrent = false
        )
        startLoop()
    }

    fun exitToHome() {
        gameLoopJob?.cancel()
        forgivenessJob?.cancel()
        audioClipsPlayer?.stopAll()
        _uiState.update {
            it.copy(
                screen = AppScreen.HOME,
                showMonitorForgivenessDialog = false,
                forgivenessWaitingSeconds = 0
            )
        }
    }

    fun generateFullBank() {
        val cur = _uiState.value
        if (cur.genLoading || cur.bank.size >= 1000) return
        if (GeminiBatchService.isApiKeyConfigured()) {
            ensureGeminiDarijaAudioPack()
        }
        viewModelScope.launch {
            _uiState.update { it.copy(genLoading = true, genError = "", genStatus = "جاري التحضير...") }
            var currentBank = storage.loadBank().toMutableList()
            val forbiddenPrompts = currentBank.map { it.promptDarija.trim() }.toMutableSet()

            for (seriesNum in 2..25) {
                val batchNum = seriesNum - 1 // 1..24
                if (storage.loadSeriesScenarios(seriesNum) != null) {
                    _uiState.update {
                        it.copy(genBatch = batchNum, genStatus = "السلسلة $seriesNum/25 محفوظة مسبقاً")
                    }
                    continue
                }

                val seriesInfo = ScenarioData.seriesList.first { it.seriesNumber == seriesNum }
                _uiState.update {
                    it.copy(
                        genBatch = batchNum,
                        genStatus = "توليد السلسلة $seriesNum من 25 (${seriesInfo.env.label}) عبر gemini-3.5-flash-lite..."
                    )
                }

                val res = seriesJsonGenerator(seriesNum, seriesInfo.env, forbiddenPrompts.toList())
                if (res.isFailure) {
                    _uiState.update {
                        it.copy(
                            genLoading = false,
                            genError = res.exceptionOrNull()?.localizedMessage ?: "تعذر الاتصال بـ Gemini API."
                        )
                    }
                    return@launch
                }

                val arr = JSONArray(res.getOrThrow())
                val startId = (seriesNum - 1) * 40 + 1
                val parsed = (0 until arr.length()).map { j ->
                    LocalPermiStorage.parseScenario(arr.getJSONObject(j), startId + j)
                }
                val uniqueSeries = deduplicateSeriesScenarios(parsed, seriesNum, forbiddenPrompts)
                uniqueSeries.forEach { forbiddenPrompts.add(it.promptDarija.trim()) }
                storage.saveSeriesScenarios(seriesNum, uniqueSeries)
                currentBank = storage.loadBank().toMutableList()

                _uiState.update {
                    it.copy(
                        bank = currentBank.toList(),
                        generatedSeries = storage.getGeneratedSeriesNumbers(),
                        genStatus = "تم حفظ ${currentBank.size} / 1000 موقف محلياً"
                    )
                }
            }
            _uiState.update { it.copy(genLoading = false, genStatus = "اكتمل البنك الكامل (1000 موقف بدون تكرار)!") }
        }
    }

    fun getExportJson(): String = storage.exportBankAsJson(_uiState.value.bank)

    private fun resetScenarioTimers() {
        scenarioResolved = false
        stopHoldTime = 0f
        parkHoldTime = 0f
        mechanicHoldTime = 0f
        overtakeStartedLeft = false
        speedViolated = false
        lightTimer = 0f
        streetVoiceTriggeredForScenario = false
    }

    private fun startLoop() {
        gameLoopJob?.cancel()
        gameLoopJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (isActive) {
                delay(16L)
                val now = System.nanoTime()
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.005f, 0.05f)
                lastNs = now
                stepFrame(dt)
            }
        }
    }

    private fun stepFrame(dt: Float) {
        val st = _uiState.value
        if (st.screen != AppScreen.PLAY) return
        val rs = st.renderState

        // Speed dynamics (supports limits 40/60/80/100)
        var spd = rs.speedKmh
        spd = when {
            stopHeld -> (spd - 78f * dt).coerceAtLeast(0f)
            gasHeld -> (spd + 44f * dt).coerceAtMost(125f)
            spd > 0f && spd < 26f -> (spd - 4f * dt).coerceAtLeast(0f)
            spd >= 26f -> (spd - 8f * dt).coerceAtLeast(26f)
            else -> spd
        }

        // Steering
        if (leftHeld) targetSteerX = (targetSteerX - 4.4f * dt).coerceAtLeast(-2.15f)
        if (rightHeld) targetSteerX = (targetSteerX + 4.4f * dt).coerceAtMost(2.35f)
        val nextCarX = rs.carX + (targetSteerX - rs.carX) * (10f * dt).coerceAtMost(1f)
        val latVel = (nextCarX - rs.carX) / dt

        val moveDist = (spd / 3.6f) * dt * 1.15f
        val nextRoadOffset = rs.roadOffset + moveDist
        if (!scenarioResolved) {
            runSpeedSum += spd
            runSpeedSamples++
        }

        // Exhaust puffs
        exhaustTimer += dt
        val updatedPuffs = rs.exhaustPuffs.mapNotNull { puff ->
            val na = puff.age + dt
            if (na >= 1f) null else puff.copy(
                y = puff.y + 0.55f * dt,
                z = puff.z + (1.8f + moveDist * 0.4f) * dt,
                age = na
            )
        }.toMutableList()
        if (exhaustTimer > (if (spd > 5f) 0.08f else 0.22f)) {
            exhaustTimer = 0f
            updatedPuffs.add(ExhaustPuff(nextCarX - 0.52f, 0.3f, 2.2f, 0f))
        }

        // Active scenario movement & resolution
        val sc = rs.activeScenario
        var nextScenarioZ = rs.scenarioZ + moveDist
        var nextHazardX = rs.hazardCrossX
        var nextSlowZ = rs.slowVehicleZ + moveDist - 4.2f * dt
        var nextTrafficGreen = rs.trafficLightGreen

        if (sc != null && !scenarioResolved) {
            if (sc.karrossaLine.isNotBlank() && !streetVoiceTriggeredForScenario && nextScenarioZ > -38f) {
                streetVoiceTriggeredForScenario = true
                audioClipsPlayer?.playStreetSpeech(sc.karrossaLine, st.muted)
            }
            if (sc.type == "stop" && (sc.subtype == "karrossa" || sc.subtype == "pedestrian") && nextScenarioZ > -38f) {
                nextHazardX = (nextHazardX + 1.55f * dt).coerceAtMost(2.6f)
            }

            when (sc.type) {
                "stop" -> {
                    if (nextScenarioZ in -16f..1.5f && spd < 1.5f) {
                        stopHoldTime += dt
                        if (stopHoldTime >= 0.45f) {
                            spd = 0f
                            nextTrafficGreen = true
                            resolveActiveScenario(true)
                        }
                    } else if (nextScenarioZ > 3.2f) {
                        resolveActiveScenario(false)
                    }
                }
                "overtake" -> {
                    if (sc.subtype == "solid_no" || sc.subtype == "curve_no") {
                        if (nextCarX < -0.45f && nextSlowZ > -32f) {
                            resolveActiveScenario(false)
                        } else if (nextScenarioZ > 6f) {
                            resolveActiveScenario(true)
                        }
                    } else {
                        if (nextCarX < -0.55f && nextSlowZ in -34f..5f) {
                            overtakeStartedLeft = true
                        }
                        if (nextSlowZ > 2.4f) {
                            resolveActiveScenario(overtakeStartedLeft)
                        }
                    }
                }
                "park" -> {
                    if (sc.subtype == "blue_ok") {
                        if (nextScenarioZ in -10f..8f && nextCarX > 1.15f && spd < 1.5f) {
                            parkHoldTime += dt
                            if (parkHoldTime >= 0.45f) resolveActiveScenario(true)
                        } else if (nextScenarioZ > 11f) {
                            resolveActiveScenario(false)
                        }
                    } else {
                        if (nextScenarioZ in -9f..7f && nextCarX > 0.9f && spd < 1.5f) {
                            parkHoldTime += dt
                            if (parkHoldTime >= 0.45f) resolveActiveScenario(false)
                        } else if (nextScenarioZ > 9.5f) {
                            resolveActiveScenario(true)
                        }
                    }
                }
                "lights" -> {
                    val expected = when (sc.subtype) {
                        "fog_lights" -> "fog"
                        "high_beam" -> "high"
                        else -> "low"
                    }
                    lightTimer += dt
                    if (rs.lightMode == expected && lightTimer > 0.5f) {
                        resolveActiveScenario(true)
                    } else if (nextScenarioZ > 6f || lightTimer > 8.5f) {
                        resolveActiveScenario(rs.lightMode == expected)
                    }
                }
                "speed" -> {
                    if (nextScenarioZ in -24f..4f && spd > sc.speedLimit + 3f) {
                        speedViolated = true
                    }
                    if (nextScenarioZ > 5f) {
                        resolveActiveScenario(!speedViolated)
                    }
                }
                "mechanic_alert" -> {
                    lightTimer += dt
                    if (nextCarX > 0.95f && spd < 1.5f) {
                        mechanicHoldTime += dt
                        if (mechanicHoldTime >= 0.45f) resolveActiveScenario(true)
                    } else if (lightTimer > 9.0f) {
                        resolveActiveScenario(false)
                    }
                }
            }
        }

        _uiState.update {
            it.copy(
                renderState = rs.copy(
                    roadOffset = nextRoadOffset,
                    carX = nextCarX,
                    lateralVelocity = latVel,
                    speedKmh = spd,
                    isBraking = stopHeld,
                    scenarioZ = nextScenarioZ,
                    hazardCrossX = nextHazardX,
                    slowVehicleZ = nextSlowZ,
                    trafficLightGreen = nextTrafficGreen,
                    exhaustPuffs = updatedPuffs,
                    rainTick = rs.rainTick + dt
                )
            )
        }
    }

    private fun resolveActiveScenario(passed: Boolean) {
        if (scenarioResolved) return
        scenarioResolved = true

        val st = _uiState.value
        val sc = st.seriesScenarios.getOrNull(st.currentIndex) ?: return

        val delta = if (passed) abs(sc.politenessDelta) else -abs(sc.politenessDelta)
        val nextPoliteness = (st.politeness + delta).coerceIn(0, 100)
        val nextScore = if (passed) st.score + 1 else st.score
        val nextStrikes = if (passed) st.strikes else st.strikes + 1
        val nextViolations = if (passed) st.violations else {
            st.violations + ViolationRecord(
                questionNumber = st.currentIndex + 1,
                signLabel = sc.signLabel,
                reason = sc.failDarija,
                scenarioType = sc.type,
                scenarioSubtype = sc.subtype
            )
        }

        val msg = if (passed) sc.successDarija else sc.failDarija
        if (audioClipsPlayer != null) {
            audioClipsPlayer?.playMonitorSpeech(
                category = if (passed) AudioCategory.RIGHT_SOUNDS else AudioCategory.WRONG_SOUNDS,
                textForFallback = msg,
                muted = st.muted,
                allowCategoryFallback = true,
                interruptCurrent = true
            )
            if (!passed && st.currentIndex % 2 == 1) {
                audioClipsPlayer?.playCategory(AudioCategory.SFX, st.muted, preferredClipId = "sfx_sarcastic_laugh")
            }
        } else {
            if (passed) SoundEffectsHelper.playPass(st.muted) else SoundEffectsHelper.playFail(st.muted)
        }

        val badgeText = if (delta >= 0) "+${delta}% أدب" else "${delta}% أدب"
        val badge = if (delta != 0) PolitenessBadge(delta = delta, label = badgeText) else null

        _uiState.update {
            it.copy(
                score = nextScore,
                strikes = nextStrikes,
                politeness = nextPoliteness,
                politenessBadge = badge,
                violations = nextViolations,
                feedbackBanner = FeedbackBanner(passed, msg)
            )
        }

        viewModelScope.launch {
            delay(1300L)
            val latest = _uiState.value
            if (latest.screen != AppScreen.PLAY) return@launch

            if (nextStrikes >= 9 && !latest.forgivenessUsedInSeries) {
                gameLoopJob?.cancel()
                _uiState.update {
                    it.copy(
                        showMonitorForgivenessDialog = true,
                        forgivenessWaitingSeconds = 0,
                        feedbackBanner = null,
                        politenessBadge = null
                    )
                }
                audioClipsPlayer?.playMonitorSpeech(
                    category = AudioCategory.WRONG_SOUNDS,
                    textForFallback = "واااا خويا راك فرعتي لينا الطوموبيل! سقطتي ولكن بقيتي فيا... بغيتيني نغمض عيني ونمسح ليك 3 مخالفات باش تكمل السلسلة؟ تفرج فهاد الإعلان باش نبرد غدايدي!",
                    muted = latest.muted,
                    allowCategoryFallback = false,
                    interruptCurrent = true
                )
                return@launch
            }

            if (nextStrikes >= 9 || st.currentIndex + 1 >= st.seriesScenarios.size) {
                finishExam(nextScore, nextStrikes, nextPoliteness, nextViolations, st.activeSeries)
                return@launch
            }

            val nextIdx = st.currentIndex + 1
            val nextSc = st.seriesScenarios[nextIdx]
            resetScenarioTimers()

            val updatedProgress = st.progress.copy(
                activeRun = ActiveRunState(
                    seriesNumber = st.activeSeries,
                    currentIndex = nextIdx,
                    score = nextScore,
                    strikes = nextStrikes,
                    politeness = nextPoliteness,
                    violations = nextViolations,
                    honkCount = runHonkCount,
                    honksAtStreet = runHonksAtStreet,
                    speedSum = runSpeedSum,
                    speedSamples = runSpeedSamples,
                    forgivenessUsed = latest.forgivenessUsedInSeries
                )
            )
            storage.saveProgress(updatedProgress)

            _uiState.update {
                it.copy(
                    currentIndex = nextIdx,
                    progress = updatedProgress,
                    feedbackBanner = null,
                    politenessBadge = null,
                    karrossaBubble = nextSc.karrossaLine,
                    renderState = it.renderState.copy(
                        activeScenario = nextSc,
                        scenarioZ = -52f,
                        hazardCrossX = -2.6f,
                        slowVehicleZ = -46f,
                        trafficLightGreen = false
                    )
                )
            }
            audioClipsPlayer?.playMonitorSpeech(
                category = AudioCategory.RIGHT_SOUNDS,
                textForFallback = nextSc.promptDarija,
                muted = _uiState.value.muted,
                preferredClipId = AudioClipCatalog.promptClipIdForScenario(nextSc),
                allowCategoryFallback = false
            )
        }
    }

    private fun finishExam(
        finalScore: Int,
        finalStrikes: Int,
        finalPoliteness: Int,
        finalViolations: List<ViolationRecord>,
        seriesNum: Int
    ) {
        gameLoopJob?.cancel()
        val passed = finalScore >= 32 && finalStrikes < 9
        val avgSpeed = if (runSpeedSamples > 0) runSpeedSum / runSpeedSamples else 45f
        val badge = ResultInsightsEngine.evaluateFunnyBadge(
            RunBehaviorStats(
                score = finalScore,
                strikes = finalStrikes,
                politeness = finalPoliteness,
                violations = finalViolations,
                honkCount = runHonkCount,
                honksAtStreet = runHonksAtStreet,
                averageSpeedKmh = avgSpeed
            )
        )
        val headline = ResultInsightsEngine.buildBreakingNewsHeadline(finalScore, passed)
        val examTip = ResultInsightsEngine.buildRealExamTip(finalViolations)

        val prevProg = _uiState.value.progress
        val updatedCompleted = prevProg.completedSeries.toMutableMap().apply {
            put(seriesNum, SeriesRecord(finalScore, passed, finalPoliteness, badge.id))
        }
        val nextUnlocked = if (passed) maxOf(prevProg.unlockedSeries, (seriesNum + 1).coerceAtMost(25)) else prevProg.unlockedSeries
        val updatedProgress = prevProg.copy(
            unlockedSeries = nextUnlocked,
            completedSeries = updatedCompleted,
            activeRun = null,
            earnedBadges = prevProg.earnedBadges + badge.id
        )
        storage.saveProgress(updatedProgress)

        _uiState.update {
            it.copy(
                screen = AppScreen.RESULT,
                progress = updatedProgress,
                feedbackBanner = null,
                politenessBadge = null,
                karrossaBubble = "",
                earnedBadge = badge,
                breakingNewsHeadline = headline,
                realExamTip = examTip
            )
        }

        val closing = if (passed) {
            "مبروك! نجحتي بـ $finalScore على 40 والأدب ديالك $finalPoliteness فالمية وربحتي لقب ${badge.title}."
        } else {
            "سمح ليا، سقطتي بـ $finalScore على 40 وارتكبتي $finalStrikes مخالفات، وربحتي لقب ${badge.title}."
        }
        audioClipsPlayer?.playMonitorSpeech(
            category = if (passed) AudioCategory.RIGHT_SOUNDS else AudioCategory.WRONG_SOUNDS,
            textForFallback = closing,
            muted = _uiState.value.muted,
            allowCategoryFallback = true,
            interruptCurrent = true
        )
    }

    internal fun setResultStateForTest(
        score: Int,
        strikes: Int,
        politeness: Int,
        seriesNumber: Int = 1,
        violations: List<ViolationRecord> = emptyList(),
        honkCount: Int = 0,
        honksAtStreet: Int = 0,
        avgSpeedKmh: Float = 45f
    ) {
        val passed = score >= 32 && strikes < 9
        val badge = ResultInsightsEngine.evaluateFunnyBadge(
            RunBehaviorStats(score, strikes, politeness, violations, honkCount, honksAtStreet, avgSpeedKmh)
        )
        val headline = ResultInsightsEngine.buildBreakingNewsHeadline(score, passed)
        val tip = ResultInsightsEngine.buildRealExamTip(violations)
        val prev = _uiState.value.progress
        val updatedProg = prev.copy(
            completedSeries = prev.completedSeries + (seriesNumber to SeriesRecord(score, passed, politeness, badge.id)),
            earnedBadges = prev.earnedBadges + badge.id
        )
        storage.saveProgress(updatedProg)
        _uiState.update {
            it.copy(
                screen = AppScreen.RESULT,
                activeSeries = seriesNumber,
                score = score,
                strikes = strikes,
                politeness = politeness,
                violations = violations,
                progress = updatedProg,
                earnedBadge = badge,
                breakingNewsHeadline = headline,
                realExamTip = tip
            )
        }
    }

    fun acceptMonitorForgiveness(openAdUrl: (String) -> Unit) {
        val st = _uiState.value
        if (!st.showMonitorForgivenessDialog || st.forgivenessWaitingSeconds > 0 || st.forgivenessUsedInSeries) return
        val isVip = st.remainingUnlockMs > 0L
        if (isVip) {
            applyForgivenessReward()
            return
        }
        openAdUrl(ActivationMath.MONETAG_AD_URL)
        forgivenessJob?.cancel()
        forgivenessJob = viewModelScope.launch {
            for (sec in 10 downTo 1) {
                _uiState.update { it.copy(forgivenessWaitingSeconds = sec) }
                delay(forgivenessTickDelayMs)
            }
            val latest = _uiState.value
            if (latest.screen == AppScreen.PLAY && latest.showMonitorForgivenessDialog) {
                applyForgivenessReward()
            }
        }
    }

    fun declineMonitorForgiveness() {
        forgivenessJob?.cancel()
        val st = _uiState.value
        _uiState.update {
            it.copy(
                showMonitorForgivenessDialog = false,
                forgivenessWaitingSeconds = 0
            )
        }
        finishExam(st.score, st.strikes, st.politeness, st.violations, st.activeSeries)
    }

    private fun applyForgivenessReward() {
        val st = _uiState.value
        val sc = st.seriesScenarios.getOrNull(st.currentIndex) ?: st.renderState.activeScenario ?: return
        val nextStrikes = (st.strikes - 3).coerceAtLeast(0)
        val dropCount = (st.strikes - nextStrikes).coerceAtMost(st.violations.size)
        val nextViolations = if (dropCount > 0) st.violations.dropLast(dropCount) else st.violations

        gasHeld = false
        stopHeld = false
        leftHeld = false
        rightHeld = false
        resetScenarioTimers()

        val rewardSpeech = "ها المرة سمحت ليك، دير بالك لا تزيدش طين بلة!"
        val updatedProgress = st.progress.copy(
            activeRun = ActiveRunState(
                seriesNumber = st.activeSeries,
                currentIndex = st.currentIndex,
                score = st.score,
                strikes = nextStrikes,
                politeness = st.politeness,
                violations = nextViolations,
                honkCount = runHonkCount,
                honksAtStreet = runHonksAtStreet,
                speedSum = runSpeedSum,
                speedSamples = runSpeedSamples,
                forgivenessUsed = true
            )
        )
        storage.saveProgress(updatedProgress)

        _uiState.update {
            it.copy(
                strikes = nextStrikes,
                violations = nextViolations,
                progress = updatedProgress,
                forgivenessUsedInSeries = true,
                showMonitorForgivenessDialog = false,
                forgivenessWaitingSeconds = 0,
                feedbackBanner = FeedbackBanner(true, rewardSpeech),
                politenessBadge = null,
                karrossaBubble = sc.karrossaLine,
                renderState = it.renderState.copy(
                    activeScenario = sc,
                    speedKmh = 0f,
                    scenarioZ = -52f,
                    hazardCrossX = -2.6f,
                    slowVehicleZ = -46f,
                    trafficLightGreen = false
                )
            )
        }

        audioClipsPlayer?.playMonitorSpeech(
            category = AudioCategory.RIGHT_SOUNDS,
            textForFallback = rewardSpeech,
            muted = st.muted,
            allowCategoryFallback = false,
            interruptCurrent = true
        )

        viewModelScope.launch {
            delay(2200L)
            _uiState.update { cur ->
                if (cur.feedbackBanner?.message == rewardSpeech) cur.copy(feedbackBanner = null) else cur
            }
        }
        startLoop()
    }

    internal fun triggerNineStrikesForTest() {
        val st = _uiState.value
        val sampleViolations = (1..9).map { idx ->
            ViolationRecord(idx, "قف STOP", "حرقتي علامة قف رقم $idx", "stop", "stop_sign")
        }
        gameLoopJob?.cancel()
        if (st.forgivenessUsedInSeries) {
            finishExam(st.score, 9, st.politeness, sampleViolations, st.activeSeries)
        } else {
            _uiState.update {
                it.copy(
                    strikes = 9,
                    violations = sampleViolations,
                    showMonitorForgivenessDialog = true,
                    forgivenessWaitingSeconds = 0
                )
            }
        }
    }

    override fun onCleared() {
        gameLoopJob?.cancel()
        countdownJob?.cancel()
        forgivenessJob?.cancel()
        geminiAudioJob?.cancel()
        voiceRecorder?.cancelRecording()
        audioClipsPlayer?.release()
        super.onCleared()
    }
}
