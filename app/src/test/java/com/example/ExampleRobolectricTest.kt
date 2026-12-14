package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import org.junit.After

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createAndroidComposeRule<MainActivity>()

  @After
  fun cleanUpPreferences() {
    val ctx = ApplicationProvider.getApplicationContext<Context>()
    ctx.getSharedPreferences("permi_maroc_local_v1", Context.MODE_PRIVATE).edit().clear().commit()
    ctx.getSharedPreferences("permi_maroc_gemini_audio_v1", Context.MODE_PRIVATE).edit().clear().commit()
    try {
      val vm = androidx.lifecycle.ViewModelProvider(composeTestRule.activity)[GameViewModel::class.java]
      val vmApp = vm.getApplication<android.app.Application>()
      vmApp.getSharedPreferences("permi_maroc_local_v1", Context.MODE_PRIVATE).edit().clear().commit()
      vmApp.getSharedPreferences("permi_maroc_gemini_audio_v1", Context.MODE_PRIVATE).edit().clear().commit()
    } catch (_: Exception) {}
  }

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("البيرمي المغربي", appName)
  }

  @Test
  fun `activation math validates computed code and master developer code`() {
    val requestCode = 7391
    val expected = ActivationMath.computeActivationCode(requestCode)
    assertEquals(6, expected.length)
    assertTrue(ActivationMath.isValidActivation(requestCode, expected))
    assertTrue(ActivationMath.isValidActivation(requestCode, "ADMIN2026"))
    assertTrue(ActivationMath.isValidActivation(requestCode, " admin2026 "))
    assertFalse(ActivationMath.isValidActivation(requestCode, "000000"))
    assertFalse(ActivationMath.isValidActivation(requestCode, ""))
  }

  @Test
  fun `expired 48 hour unlock resets expiry and rotates request code`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val storage = LocalPermiStorage(app)
    val initialReq = storage.getOrCreateRequestCode()
    assertTrue(initialReq in 1000..9999)

    // Simulate expired timestamp in the past
    storage.saveUnlockExpiresAt(System.currentTimeMillis() - 10_000L)

    val vm = GameViewModel(app)
    val state = vm.uiState.value
    assertEquals(0L, state.unlockExpiresAt)
    assertEquals(0L, state.remainingUnlockMs)
    assertFalse(vm.isSeriesUnlocked(2))
    assertTrue(vm.isSeriesUnlocked(1))
    assertTrue(state.requestCode in 1000..9999)
    assertEquals(state.requestCode, storage.getOrCreateRequestCode())
    assertNotEquals(-1, state.requestCode)
  }

  @Test
  fun `home screen renders immediately and launches series 1 gameplay`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("start_series_1_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("generate_bank_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("export_json_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("series_card_1").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("start_series_1_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("stop_pedal_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("gaz_pedal_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("steer_left_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("steer_right_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("horn_button").assertIsDisplayed()
  }

  @Test
  fun `strict series slicing extracts exact 40 item ranges without repeating series 1`() {
    val bank = (1..1000).map { id ->
      DrivingScenario(
        id = id,
        type = "speed",
        subtype = if (id % 2 == 0) "limit_80" else "limit_100",
        signLabel = "بلاكة $id",
        promptDarija = "موقف رقم $id مختلف تماماً",
        successDarija = "برافو $id",
        failDarija = "مخالفة $id",
        speedLimit = if (id % 2 == 0) 80 else 100
      )
    }

    val s1 = sliceSeriesFromBank(bank, 1)!!
    val s2 = sliceSeriesFromBank(bank, 2)!!
    val s15 = sliceSeriesFromBank(bank, 15)!!
    assertEquals(40, s1.size)
    assertEquals(40, s2.size)
    assertEquals(40, s15.size)
    assertEquals(1, s1.first().id)
    assertEquals(40, s1.last().id)
    assertEquals(41, s2.first().id)
    assertEquals(80, s2.last().id)
    assertEquals(561, s15.first().id)
    assertEquals(600, s15.last().id)

    // Never repeat Series 1 when Series 2..25 are missing from bank
    val onlySeries1 = ScenarioData.builtInSeries1
    assertEquals(null, sliceSeriesFromBank(onlySeries1, 2))
    assertEquals(null, sliceSeriesFromBank(onlySeries1, 15))
  }

  @Test
  fun `tapping locked series opens unlock dialog and valid code unlocks 48h countdown with on demand series 2 generation`() {
    composeTestRule.waitForIdle()
    val vm = androidx.lifecycle.ViewModelProvider(composeTestRule.activity)[GameViewModel::class.java]
    val vmSp = LocalPermiStorage(vm.getApplication()).getOrCreateRequestCode()
    val requestCode = vm.uiState.value.requestCode
    assertEquals(vmSp, requestCode)
    val validCode = ActivationMath.computeActivationCode(requestCode)

    // Stub on-demand generator with 40 diverse Series 2 items (no overlap with Series 1)
    vm.seriesJsonGenerator = { seriesNum, _, _ ->
      val arr = org.json.JSONArray()
      val subtypes = listOf(
        "stop" to "gendarme_check",
        "speed" to "limit_80",
        "speed" to "limit_100",
        "overtake" to "curve_no",
        "lights" to "fog_lights",
        "mechanic_alert" to "battery_fault",
        "mechanic_alert" to "tire_pressure"
      )
      for (i in 0 until 40) {
        val (t, sub) = subtypes[i % subtypes.size]
        arr.put(org.json.JSONObject().apply {
          put("id", (seriesNum - 1) * 40 + i + 1)
          put("type", t)
          put("subtype", sub)
          put("signLabel", "س$seriesNum علامة ${i + 1}")
          put("promptDarija", "موقف جديد خاص بالسلسلة $seriesNum رقم ${i + 1}")
          put("successDarija", "نقي بزاف ${i + 1}")
          put("failDarija", "مخالفة س$seriesNum رقم ${i + 1}")
          put("karrossaLine", "")
          put("speedLimit", if (sub == "limit_100") 100 else if (sub == "limit_80") 80 else 50)
          put("politenessDelta", 4)
        })
      }
      Result.success(arr.toString())
    }

    composeTestRule.onNodeWithTag("series_grid").performScrollToNode(hasTestTag("series_card_2"))
    composeTestRule.onNodeWithTag("series_card_2").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("unlock_request_code_text")
      .performScrollTo()
      .assertIsDisplayed()
      .assertTextEquals(requestCode.toString())
    composeTestRule.onNodeWithTag("whatsapp_send_button").performScrollTo().assertIsDisplayed()

    composeTestRule.onNodeWithTag("activation_code_input").performScrollTo().performTextInput(validCode)
    composeTestRule.onNodeWithTag("activate_now_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("series_grid").performScrollToNode(hasTestTag("unlock_countdown_banner"))
    composeTestRule.onNodeWithTag("unlock_countdown_banner").assertIsDisplayed()

    // Series 2 is empty locally -> triggers on-demand generation -> launches gameplay with IDs 41..80
    composeTestRule.onNodeWithTag("series_grid").performScrollToNode(hasTestTag("series_card_2"))
    composeTestRule.onNodeWithTag("series_card_2").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("stop_pedal_button").assertIsDisplayed()

    val playedScenarios = vm.uiState.value.seriesScenarios
    assertEquals(40, playedScenarios.size)
    assertEquals(41, playedScenarios.first().id)
    assertEquals(80, playedScenarios.last().id)
    val s1Prompts = ScenarioData.builtInSeries1.map { it.promptDarija }.toSet()
    assertTrue(playedScenarios.none { it.promptDarija in s1Prompts })
    assertEquals(80, vm.uiState.value.bank.size)
  }

  @Test
  fun `on demand generation failure shows error dialog and never falls back to series 1`() {
    composeTestRule.waitForIdle()
    val vm = androidx.lifecycle.ViewModelProvider(composeTestRule.activity)[GameViewModel::class.java]
    vm.verifyAndActivate(ActivationMath.DEVELOPER_MASTER_CODE)
    vm.seriesJsonGenerator = { _, _, _ ->
      Result.failure(IllegalStateException("تعذر الاتصال بـ Gemini"))
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("series_grid").performScrollToNode(hasTestTag("series_card_15"))
    composeTestRule.onNodeWithTag("series_card_15").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("on_demand_loading_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("on_demand_error_text").assertIsDisplayed()
    composeTestRule.onNodeWithTag("on_demand_retry_button").assertIsDisplayed()
    assertEquals(AppScreen.HOME, vm.uiState.value.screen)
  }

  @Test
  fun `tapping title 5 times opens pin prompt and developer code calculator`() {
    composeTestRule.waitForIdle()
    repeat(5) {
      composeTestRule.onNodeWithTag("game_title_header").performClick()
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("admin_pin_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("admin_pin_input").performTextInput("1234")
    composeTestRule.onNodeWithTag("admin_pin_submit_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("admin_req_code_input").assertIsDisplayed()
    composeTestRule.onNodeWithTag("admin_req_code_input").performTextInput("7391")
    composeTestRule.waitForIdle()

    val expected = ActivationMath.computeActivationCode(7391)
    composeTestRule.onNodeWithTag("admin_generated_code_text")
      .assertIsDisplayed()
      .assertTextEquals(expected)
    composeTestRule.onNodeWithTag("admin_copy_code_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("voice_studio_section").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("record_clip_right_bravo").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `gemini json normalizer salvages valid scenarios when output contains stray asterisk or truncation`() {
    val malformed = """
      ```json
      [
        {"id": 161, "type": "stop", "subtype": "stop_sign", "signLabel": "قف المدرسة", "promptDarija": "علامة قف حدا المدرسة!", "successDarija": "تبارك الله", "failDarija": "طرتي فوق قف", "karrossaLine": "", "speedLimit": 50, "politenessDelta": 4},
        {"id": 162, "type": "speed", "subtype": "limit_100", "signLabel": "السرعة 100", "promptDarija": "الطريق الوطنية السريعة 100.", "successDarija": "سرعة مثالية", "failDarija": "فتي 100", "karrossaLine": "", "speedLimit": 100, "politenessDelta": 5},
        * broken_trailing_token_without_colon
      """.trimIndent()

    val normalized = GeminiBatchService.normalizeJsonArrayString(malformed)
    val arr = org.json.JSONArray(normalized)
    assertEquals(2, arr.length())
    assertEquals(161, arr.getJSONObject(0).getInt("id"))
    assertEquals(100, arr.getJSONObject(1).getInt("speedLimit"))
  }

  @Test
  fun `honk during active scenario shows visual politeness delta badge without error`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("start_series_1_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("horn_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("politeness_delta_badge").assertIsDisplayed()
  }

  @Test
  fun `audio clip catalog provides 4 categories with valid bundled wav assets and prioritizes recorded clips`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals(4, AudioCategory.entries.size)
    assertTrue(AudioClipCatalog.rightSounds.isNotEmpty())
    assertTrue(AudioClipCatalog.wrongSounds.isNotEmpty())
    assertTrue(AudioClipCatalog.streetSounds.isNotEmpty())
    assertTrue(AudioClipCatalog.sfxSounds.isNotEmpty())

    // Verify every declared audio asset actually exists inside assets/
    AudioClipCatalog.allClips.forEach { clip ->
      context.assets.openFd(clip.assetPath).use { afd ->
        assertTrue("Expected non-empty asset ${clip.assetPath}", afd.length > 44L)
      }
    }

    // Verify custom recorded clip in a category is prioritized over bundled fallback clips
    val recorded = mapOf("wrong_boutagaz" to "/data/user/0/example/files/voice_studio/wrong_boutagaz.m4a")
    val (chosen, customPath) = AudioClipCatalog.pickClip(
      category = AudioCategory.WRONG_SOUNDS,
      recordedClips = recorded
    )
    assertEquals("wrong_boutagaz", chosen.id)
    assertEquals("/data/user/0/example/files/voice_studio/wrong_boutagaz.m4a", customPath)
  }

  @Test
  fun `local storage persists and deletes recorded voice clips`() {
    val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    val storage = LocalPermiStorage(app)
    val tempClip = java.io.File(app.filesDir, "test_custom_clip.m4a").apply {
      writeBytes(byteArrayOf(1, 2, 3, 4))
    }
    try {
      val saved = storage.saveRecordedClip("right_bravo", tempClip.absolutePath)
      assertEquals(tempClip.absolutePath, saved["right_bravo"])
      assertEquals(tempClip.absolutePath, storage.loadRecordedClips()["right_bravo"])

      val (removedPath, afterDelete) = storage.deleteRecordedClip("right_bravo")
      assertEquals(tempClip.absolutePath, removedPath)
      assertFalse(afterDelete.containsKey("right_bravo"))
    } finally {
      tempClip.delete()
    }
  }

  @Test
  fun `gemini audio normalizes raw PCM to playable Base64 WAV and generates 15 Darija clips into local storage`() {
    assertEquals(0.7f, DarijaVoiceDefaults.FALLBACK_PITCH)
    assertEquals(15, AudioClipCatalog.geminiSignatureClips.size)
    assertTrue(AudioClipCatalog.geminiSignatureClips.any { it.voiceName == "Puck" })
    assertTrue(AudioClipCatalog.geminiSignatureClips.any { it.voiceName == "Charon" })

    val rawPcm = byteArrayOf(0, 1, 2, 3, 4, 5, 6, 7)
    val rawB64 = android.util.Base64.encodeToString(rawPcm, android.util.Base64.NO_WRAP)
    val normalized = GeminiBatchService.normalizeAudioToPlayablePayload(rawB64, "audio/L16;codec=pcm;rate=24000")
    assertEquals("audio/wav", normalized.mimeType)
    val decodedWav = android.util.Base64.decode(normalized.base64Data, android.util.Base64.DEFAULT)
    assertEquals(44 + rawPcm.size, decodedWav.size)
    assertEquals('R'.code.toByte(), decodedWav[0])
    assertEquals('W'.code.toByte(), decodedWav[8])

    val vm = androidx.lifecycle.ViewModelProvider(composeTestRule.activity)[GameViewModel::class.java]
    val seenVoices = mutableSetOf<String>()
    vm.geminiAudioGenerator = { _, voice ->
      seenVoices.add(voice)
      Result.success(normalized)
    }
    vm.ensureGeminiDarijaAudioPack(force = true)
    composeTestRule.waitForIdle()

    assertEquals(15, vm.uiState.value.geminiAudioCount)
    assertTrue(seenVoices.contains("Puck"))
    assertTrue(seenVoices.contains("Charon"))
    val saved = LocalPermiStorage(vm.getApplication()).loadGeminiAudioClips()
    assertEquals(15, saved.size)
  }

  @Test
  fun `test audio button is visible in top bars, unmutes when muted, and tts resolves device default fallback cleanly`() {
    val (selMa, voiceMa) = DarijaVoiceDefaults.resolveTtsLocaleChoice(
      arMaSupported = true,
      arGenericSupported = true,
      voices = listOf("ar-ma-male-hamed" to "ar-MA", "en-us-female" to "en-US")
    )
    assertEquals(DarijaVoiceDefaults.TtsLocaleSelection.AR_MA, selMa)
    assertEquals("ar-ma-male-hamed", voiceMa)

    val (selDefault, voiceDefault) = DarijaVoiceDefaults.resolveTtsLocaleChoice(
      arMaSupported = false,
      arGenericSupported = false,
      voices = listOf("en-us-x-sfg-local" to "en-US")
    )
    assertEquals(DarijaVoiceDefaults.TtsLocaleSelection.DEVICE_DEFAULT, selDefault)
    assertEquals(null, voiceDefault)

    val ctx = ApplicationProvider.getApplicationContext<Context>()
    val ttsEngine = TtsFallbackEngine(ctx)
    ttsEngine.speakMonitor("مرحبا بيك في مدرسة السياقة")
    assertTrue(ttsEngine.pendingCountForTest() >= 1 || ttsEngine.isMonitorSpeaking)
    ttsEngine.shutdown()

    composeTestRule.waitForIdle()
    val vm = androidx.lifecycle.ViewModelProvider(composeTestRule.activity)[GameViewModel::class.java]
    vm.toggleMute()
    assertTrue(vm.uiState.value.muted)

    composeTestRule.onNodeWithTag("test_audio_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
    assertFalse(vm.uiState.value.muted)

    composeTestRule.onNodeWithTag("start_series_1_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("play_test_audio_button").assertIsDisplayed().performClick()
  }

  @Test
  fun `share challenge builds Darija win and loss messages with MediaFire link, copies to clipboard, and renders buttons on home and result screens`() {
    val winMsg = ShareChallengeHelper.buildResultShareMessage(score = 36, politeness = 92, passed = true)
    assertTrue(winMsg.contains("شديت البيرمي"))
    assertTrue(winMsg.contains("36/40"))
    assertTrue(winMsg.contains("92%"))
    assertTrue(winMsg.contains("https://www.mediafire.com/folder/6iim40zg37b5l/perme+darija"))

    val failMsg = ShareChallengeHelper.buildResultShareMessage(score = 21, politeness = 65, passed = false)
    assertTrue(failMsg.contains("سقطت في البيرمي"))
    assertTrue(failMsg.contains("21/40"))
    assertTrue(failMsg.contains("مول الدلاح"))
    assertTrue(failMsg.contains("https://www.mediafire.com/folder/6iim40zg37b5l/perme+darija"))

    val waUrl = ShareChallengeHelper.buildWhatsAppShareUrl(winMsg)
    assertTrue(waUrl.startsWith("https://wa.me/?text="))

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("home_share_button").performScrollTo().assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    val clipboard = composeTestRule.activity.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    val homeClip = clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
    assertTrue(homeClip.contains(ShareChallengeHelper.MEDIAFIRE_DOWNLOAD_URL))
    assertEquals(ShareChallengeHelper.COPIED_TOAST_TEXT, org.robolectric.shadows.ShadowToast.getTextOfLatestToast())

    val vm = androidx.lifecycle.ViewModelProvider(composeTestRule.activity)[GameViewModel::class.java]
    composeTestRule.runOnUiThread {
      vm.setResultStateForTest(score = 35, strikes = 2, politeness = 94)
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("result_share_whatsapp_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    val resultClip = clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
    assertTrue(resultClip.contains("35/40"))
    assertTrue(resultClip.contains("94%"))
    assertTrue(resultClip.contains("https://www.mediafire.com/folder/6iim40zg37b5l/perme+darija"))
  }

  @Test
  fun `result screen evaluates funny badges, breaking news, real exam tips, persists profile badges, and embeds badge in share message`() {
    // Verify all 5 funny badge evaluation rules
    assertEquals(
      FunnyBadgeId.TAXI_KBIR,
      ResultInsightsEngine.evaluateFunnyBadge(RunBehaviorStats(39, 1, 90, emptyList()))
    )
    assertEquals(
      FunnyBadgeId.OULD_NNAS,
      ResultInsightsEngine.evaluateFunnyBadge(RunBehaviorStats(35, 3, 97, emptyList()))
    )
    assertEquals(
      FunnyBadgeId.ADOU_KARROSSA,
      ResultInsightsEngine.evaluateFunnyBadge(
        RunBehaviorStats(28, 7, 70, listOf(ViolationRecord(2, "مول الكروسة", "ضربتي الكروسة", "stop", "karrossa")), honksAtStreet = 2)
      )
    )
    assertEquals(
      FunnyBadgeId.SADIQ_BOLIS,
      ResultInsightsEngine.evaluateFunnyBadge(
        RunBehaviorStats(
          24, 9, 80,
          listOf(
            ViolationRecord(1, "السرعة 40", "فتي 40", "speed", "limit_40"),
            ViolationRecord(2, "قف STOP", "حرقتي قف", "stop", "stop_sign"),
            ViolationRecord(3, "السرعة 60", "فتي 60", "speed", "limit_60"),
            ViolationRecord(4, "ضو أحمر", "حرقتي الضو", "stop", "red_light"),
            ViolationRecord(5, "السرعة 80", "فتي 80", "speed", "limit_80"),
            ViolationRecord(6, "قف STOP", "حرقتي قف", "stop", "stop_sign")
          )
        )
      )
    )
    assertEquals(
      FunnyBadgeId.SOUGAN_LHAD,
      ResultInsightsEngine.evaluateFunnyBadge(RunBehaviorStats(35, 3, 90, emptyList(), averageSpeedKmh = 24f))
    )

    // Verify Breaking News tiers
    assertTrue(ResultInsightsEngine.buildBreakingNewsHeadline(24, passed = false).contains("كروسة الدلاح"))
    assertTrue(ResultInsightsEngine.buildBreakingNewsHeadline(33, passed = true).contains("على الحافة"))
    assertTrue(ResultInsightsEngine.buildBreakingNewsHeadline(39, passed = true).contains("أسطورة الصوغان"))

    // Verify Real Exam Tip identifies most repeated violation
    val repeatedStopViolations = listOf(
      ViolationRecord(1, "قف STOP", "حرقتي قف", "stop", "stop_sign"),
      ViolationRecord(5, "قف كروازمو", "ما وقفتيش", "stop", "stop_sign"),
      ViolationRecord(8, "السرعة 40", "فتي 40", "speed", "limit_40")
    )
    val tip = ResultInsightsEngine.buildRealExamTip(repeatedStopViolations)
    assertEquals(2, tip.repeatCount)
    assertTrue(tip.adviceDarija.contains("100%"))

    // Verify full Result Screen UI + WhatsApp share embedding badge + HomeScreen profile shelf persistence
    val vm = androidx.lifecycle.ViewModelProvider(composeTestRule.activity)[GameViewModel::class.java]
    composeTestRule.runOnUiThread {
      vm.setResultStateForTest(
        score = 24,
        strikes = 9,
        politeness = 72,
        violations = listOf(
          ViolationRecord(2, "مول الكروسة", "قلبتي كروسة الدلاح", "stop", "karrossa"),
          ViolationRecord(5, "قف STOP", "حرقتي قف", "stop", "stop_sign"),
          ViolationRecord(9, "قف STOP", "حرقتي قف", "stop", "stop_sign")
        ),
        honksAtStreet = 3
      )
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("breaking_news_banner").assertIsDisplayed()
    composeTestRule.onNodeWithTag("breaking_news_text").assertIsDisplayed()
    composeTestRule.onNodeWithTag("result_insights_list").performScrollToNode(hasTestTag("earned_badge_card"))
    composeTestRule.onNodeWithTag("earned_badge_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("earned_badge_title").assertTextEquals("عدو مول الكروسة 🍉")
    composeTestRule.onNodeWithTag("result_insights_list").performScrollToNode(hasTestTag("real_exam_tip_card"))
    composeTestRule.onNodeWithTag("real_exam_tip_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("real_exam_tip_text").assertIsDisplayed()

    composeTestRule.onNodeWithTag("result_share_whatsapp_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()

    val clipboard = composeTestRule.activity.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    val clipText = clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
    assertTrue(clipText.contains("عدو مول الكروسة 🍉"))
    assertTrue(clipText.contains("24/40"))
    assertTrue(clipText.contains("https://www.mediafire.com/folder/6iim40zg37b5l/perme+darija"))

    val savedProg = LocalPermiStorage(vm.getApplication()).loadProgress()
    assertTrue(savedProg.earnedBadges.contains(FunnyBadgeId.ADOU_KARROSSA.id))

    composeTestRule.onNodeWithTag("result_home_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("series_grid").performScrollToNode(hasTestTag("profile_badges_shelf"))
    composeTestRule.onNodeWithTag("profile_badges_shelf").assertIsDisplayed()
  }

  @Test
  fun `monitor forgiveness opens monetag ad, counts down 10s, erases 3 strikes once per series, and blocks second trigger`() {
    composeTestRule.waitForIdle()
    val vm = androidx.lifecycle.ViewModelProvider(composeTestRule.activity)[GameViewModel::class.java]
    vm.forgivenessTickDelayMs = 20L

    composeTestRule.onNodeWithTag("start_series_1_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.runOnUiThread {
      vm.triggerNineStrikesForTest()
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("monitor_forgiveness_dialog").assertIsDisplayed()
    composeTestRule.onNodeWithTag("forgiveness_message_text").assertIsDisplayed()
    composeTestRule.onNodeWithTag("forgiveness_accept_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("forgiveness_decline_button").assertIsDisplayed()

    // Tap accept -> opens Monetag ad URL and starts 10s waiting screen
    composeTestRule.onNodeWithTag("forgiveness_accept_button").performClick()
    val startedIntent = org.robolectric.Shadows.shadowOf(composeTestRule.activity).nextStartedActivity
    assertEquals("https://uplcm.com/4/12492137", startedIntent?.data?.toString())

    composeTestRule.onNodeWithTag("forgiveness_waiting_text").assertIsDisplayed()
    repeat(12) {
      org.robolectric.shadows.ShadowLooper.idleMainLooper(25, java.util.concurrent.TimeUnit.MILLISECONDS)
      composeTestRule.waitForIdle()
    }
    composeTestRule.waitUntil(timeoutMillis = 3000L) {
      !vm.uiState.value.showMonitorForgivenessDialog && vm.uiState.value.forgivenessUsedInSeries
    }
    composeTestRule.waitForIdle()

    assertEquals(AppScreen.PLAY, vm.uiState.value.screen)
    assertEquals(6, vm.uiState.value.strikes)
    assertTrue(vm.uiState.value.forgivenessUsedInSeries)

    // Second 9-strike failure in the same series goes straight to RESULT without forgiveness dialog
    composeTestRule.runOnUiThread {
      vm.triggerNineStrikesForTest()
    }
    composeTestRule.waitForIdle()
    assertFalse(vm.uiState.value.showMonitorForgivenessDialog)
    assertEquals(AppScreen.RESULT, vm.uiState.value.screen)
  }

  @Test
  fun `vip 48h unlocked player receives instant monitor forgiveness without ad or countdown, and decline goes to result`() {
    composeTestRule.waitForIdle()
    val vm = androidx.lifecycle.ViewModelProvider(composeTestRule.activity)[GameViewModel::class.java]
    vm.verifyAndActivate(ActivationMath.DEVELOPER_MASTER_CODE)

    composeTestRule.onNodeWithTag("start_series_1_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.runOnUiThread {
      vm.triggerNineStrikesForTest()
    }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("forgiveness_accept_button")
      .assertIsDisplayed()
      .assertTextEquals("👑 مسامحة المونيتور مجاناً (بدون إعلان VIP)")
      .performClick()
    composeTestRule.waitForIdle()

    // Instant forgiveness: no waiting countdown, no ad intent launched
    assertFalse(vm.uiState.value.showMonitorForgivenessDialog)
    assertEquals(0, vm.uiState.value.forgivenessWaitingSeconds)
    assertEquals(6, vm.uiState.value.strikes)
    assertEquals(AppScreen.PLAY, vm.uiState.value.screen)
    assertEquals(null, org.robolectric.Shadows.shadowOf(composeTestRule.activity).nextStartedActivity)

    // Verify decline flow on a fresh series goes directly to ExamResultScreen
    composeTestRule.onNodeWithTag("play_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("start_series_1_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.runOnUiThread {
      vm.triggerNineStrikesForTest()
    }
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("forgiveness_decline_button").performClick()
    composeTestRule.waitForIdle()
    assertEquals(AppScreen.RESULT, vm.uiState.value.screen)
  }
}
