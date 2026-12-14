package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private val gameViewModel: GameViewModel by viewModels()
    private lateinit var audioClipsPlayer: RealAudioClipsPlayer
    private lateinit var voiceRecorder: VoiceStudioRecorder
    private var pendingExportJson: String? = null

    private val createJsonDocumentLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val content = pendingExportJson
        pendingExportJson = null
        if (uri != null && content != null) {
            try {
                contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(content.toByteArray(Charsets.UTF_8))
                }
                Toast.makeText(this, "تم حفظ ملف المواقف بنجاح!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Log.e("MainActivity", "Failed to save JSON", e)
                Toast.makeText(this, "تعذر حفظ الملف: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private var startupErrorState: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        try {
            audioClipsPlayer = RealAudioClipsPlayer(this)
            voiceRecorder = VoiceStudioRecorder(this)
            gameViewModel.audioClipsPlayer = audioClipsPlayer
            gameViewModel.voiceRecorder = voiceRecorder
        } catch (e: Throwable) {
            Log.e("MainActivity", "Startup init error", e)
            startupErrorState = e.stackTraceToString()
        }

        setContent {
            MyApplicationTheme {
                val initErr = startupErrorState
                if (initErr != null) {
                    ErrorFallbackScreen(errorMessage = initErr)
                } else {
                    val uiState by gameViewModel.uiState.collectAsStateWithLifecycle()

                    BackHandler(enabled = uiState.screen != AppScreen.HOME) {
                        gameViewModel.exitToHome()
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF020617))
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        PermiMarocRoot(
                            uiState = uiState,
                            onStartSeries = { num, resume -> gameViewModel.startSeries(num, resume) },
                            onSeriesTapped = { num -> gameViewModel.onSeriesTapped(num) },
                            onTitleTapped = { gameViewModel.onTitleTapped() },
                            onDismissUnlockDialog = { gameViewModel.dismissUnlockDialog() },
                            onVerifyActivationCode = { code -> gameViewModel.verifyAndActivate(code) },
                            onVerifyAdminPin = { pin -> gameViewModel.verifyAdminPin(pin) },
                            onDismissAdminDialogs = { gameViewModel.dismissAdminDialogs() },
                            onStartVoiceRecording = { id -> gameViewModel.startVoiceRecording(id) },
                            onStopVoiceRecording = { gameViewModel.stopVoiceRecording() },
                            onPreviewAudioClip = { entry -> gameViewModel.previewAudioClip(entry) },
                            onDeleteRecordedClip = { id -> gameViewModel.deleteRecordedClip(id) },
                            onMicPermissionDenied = { gameViewModel.onMicPermissionDenied() },
                            onGenerateGeminiAudio = { gameViewModel.ensureGeminiDarijaAudioPack(force = true) },
                            onDismissOnDemand = { gameViewModel.dismissOnDemandDialog() },
                            onRetryOnDemand = { gameViewModel.retryOnDemandGeneration() },
                            onGenerateBank = { gameViewModel.generateFullBank() },
                            onExportJson = {
                                pendingExportJson = gameViewModel.getExportJson()
                                createJsonDocumentLauncher.launch("permi_maroc_${uiState.bank.size}_scenarios.json")
                            },
                            onToggleMute = { gameViewModel.toggleMute() },
                            onTestAudio = { gameViewModel.testAudio() },
                            onExitToHome = { gameViewModel.exitToHome() },
                            onControlsChanged = { gas, stop, left, right ->
                                gameViewModel.setControls(gas, stop, left, right)
                            },
                            onSelectLight = { mode -> gameViewModel.selectLightMode(mode) },
                            onHonk = { gameViewModel.honk() },
                            onAcceptMonitorForgiveness = {
                                gameViewModel.acceptMonitorForgiveness { adUrl ->
                                    try {
                                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(adUrl)))
                                    } catch (_: Exception) {
                                        Toast.makeText(this@MainActivity, "جاري تجهيز المكافأة...", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onDeclineMonitorForgiveness = { gameViewModel.declineMonitorForgiveness() }
                        )
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        if (::voiceRecorder.isInitialized) voiceRecorder.cancelRecording()
        if (::audioClipsPlayer.isInitialized) audioClipsPlayer.stopAll()
    }

    override fun onDestroy() {
        if (::voiceRecorder.isInitialized) voiceRecorder.cancelRecording()
        if (::audioClipsPlayer.isInitialized) audioClipsPlayer.release()
        super.onDestroy()
    }
}
