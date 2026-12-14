package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbCloudy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PermiMarocRoot(
    uiState: GameUiState,
    onStartSeries: (Int, ActiveRunState?) -> Unit,
    onSeriesTapped: (Int) -> Unit,
    onTitleTapped: () -> Unit,
    onDismissUnlockDialog: () -> Unit,
    onVerifyActivationCode: (String) -> Unit,
    onVerifyAdminPin: (String) -> Unit,
    onDismissAdminDialogs: () -> Unit,
    onStartVoiceRecording: (String) -> Unit,
    onStopVoiceRecording: () -> Unit,
    onPreviewAudioClip: (AudioClipEntry) -> Unit,
    onDeleteRecordedClip: (String) -> Unit,
    onMicPermissionDenied: () -> Unit,
    onGenerateGeminiAudio: () -> Unit,
    onDismissOnDemand: () -> Unit,
    onRetryOnDemand: () -> Unit,
    onGenerateBank: () -> Unit,
    onExportJson: () -> Unit,
    onToggleMute: () -> Unit,
    onTestAudio: () -> Unit,
    onExitToHome: () -> Unit,
    onControlsChanged: (Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
    onSelectLight: (String) -> Unit,
    onHonk: () -> Unit,
    onAcceptMonitorForgiveness: () -> Unit,
    onDeclineMonitorForgiveness: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        when (uiState.screen) {
            AppScreen.HOME -> HomeScreen(
                uiState = uiState,
                onStartSeries = onStartSeries,
                onSeriesTapped = onSeriesTapped,
                onTitleTapped = onTitleTapped,
                onDismissUnlockDialog = onDismissUnlockDialog,
                onVerifyActivationCode = onVerifyActivationCode,
                onVerifyAdminPin = onVerifyAdminPin,
                onDismissAdminDialogs = onDismissAdminDialogs,
                onStartVoiceRecording = onStartVoiceRecording,
                onStopVoiceRecording = onStopVoiceRecording,
                onPreviewAudioClip = onPreviewAudioClip,
                onDeleteRecordedClip = onDeleteRecordedClip,
                onMicPermissionDenied = onMicPermissionDenied,
                onGenerateGeminiAudio = onGenerateGeminiAudio,
                onGenerateBank = onGenerateBank,
                onExportJson = onExportJson,
                onToggleMute = onToggleMute,
                onTestAudio = onTestAudio
            )
            AppScreen.PLAY -> PlayScreen(
                uiState = uiState,
                onToggleMute = onToggleMute,
                onTestAudio = onTestAudio,
                onExitToHome = onExitToHome,
                onControlsChanged = onControlsChanged,
                onSelectLight = onSelectLight,
                onHonk = onHonk
            )
            AppScreen.RESULT -> ExamResultScreen(
                uiState = uiState,
                onRetry = { onStartSeries(uiState.activeSeries, null) },
                onNextSeries = { onSeriesTapped(uiState.activeSeries + 1) },
                onHome = onExitToHome
            )
        }

        uiState.onDemandSeriesNumber?.let { targetSeries ->
            OnDemandGenerationDialog(
                seriesNumber = targetSeries,
                loading = uiState.onDemandLoading,
                errorMessage = uiState.onDemandError,
                onRetry = onRetryOnDemand,
                onDismiss = onDismissOnDemand
            )
        }

        if (uiState.showMonitorForgivenessDialog) {
            MonitorForgivenessDialog(
                isVip = uiState.remainingUnlockMs > 0L,
                waitingSeconds = uiState.forgivenessWaitingSeconds,
                onAccept = onAcceptMonitorForgiveness,
                onDecline = onDeclineMonitorForgiveness
            )
        }
    }
}

@Composable
fun ErrorFallbackScreen(errorMessage: String) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0F172A))
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                border = BorderStroke(1.dp, Color(0xFFEF4444))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "تعذر تحميل التطبيق",
                        color = Color(0xFFFCA5A5),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        errorMessage,
                        color = Color.White,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    uiState: GameUiState,
    onStartSeries: (Int, ActiveRunState?) -> Unit,
    onSeriesTapped: (Int) -> Unit,
    onTitleTapped: () -> Unit,
    onDismissUnlockDialog: () -> Unit,
    onVerifyActivationCode: (String) -> Unit,
    onVerifyAdminPin: (String) -> Unit,
    onDismissAdminDialogs: () -> Unit,
    onStartVoiceRecording: (String) -> Unit,
    onStopVoiceRecording: () -> Unit,
    onPreviewAudioClip: (AudioClipEntry) -> Unit,
    onDeleteRecordedClip: (String) -> Unit,
    onMicPermissionDenied: () -> Unit,
    onGenerateGeminiAudio: () -> Unit,
    onGenerateBank: () -> Unit,
    onExportJson: () -> Unit,
    onToggleMute: () -> Unit,
    onTestAudio: () -> Unit
) {
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF020617), Color(0xFF0F172A), Color(0xFF450A0A))
                )
            )
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize().testTag("series_grid")
        ) {
            item(span = { GridItemSpan(2) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("game_title_header")
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onTitleTapped() }
                    ) {
                        Surface(
                            modifier = Modifier.size(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFC1272D),
                            border = BorderStroke(2.dp, Color(0xFFFACC15))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("L", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color(0xFFFDE047))
                            }
                        }
                        Column {
                            Text(
                                "البيرمي المغربي المضحك",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "Code de la route Maroc • 1000 موقف عملي",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFFCD34D),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                onTestAudio()
                                Toast.makeText(context, "الصوت خدام ناضي!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("test_audio_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFFACC15)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "اختبار الصوت",
                                tint = Color(0xFFFACC15),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("اختبار الصوت", color = Color(0xFFFDE047), fontSize = 11.sp, fontWeight = FontWeight.Black)
                        }

                        OutlinedButton(
                            onClick = onToggleMute,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("mute_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFF475569)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "تبديل الصوت",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (uiState.muted) "صامت" else "الصوت", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (uiState.remainingUnlockMs > 0L) {
                item(span = { GridItemSpan(2) }) {
                    val totalSecs = uiState.remainingUnlockMs / 1000L
                    val hrs = totalSecs / 3600L
                    val mins = (totalSecs % 3600L) / 60L
                    val secs = totalSecs % 60L
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF064E3B),
                        border = BorderStroke(1.dp, Color(0xFF34D399)),
                        modifier = Modifier.fillMaxWidth().testTag("unlock_countdown_banner")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Timer, contentDescription = "الوقت المتبقي", tint = Color(0xFF6EE7B7), modifier = Modifier.size(18.dp))
                                Text("تم فتح جميع السلاسل (48 ساعة)", color = Color(0xFFD1FAE5), fontSize = 12.sp, fontWeight = FontWeight.Black)
                            }
                            Text(
                                String.format("%02d:%02d:%02d", hrs, mins, secs),
                                color = Color(0xFFFDE047),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }

            item(span = { GridItemSpan(2) }) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A).copy(alpha = 0.92f)),
                    border = BorderStroke(1.dp, Color(0xFF334155))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("بنك المواقف العملية (حفظ محلي)", color = Color(0xFFE2E8F0), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xFF10B981).copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.5f))
                            ) {
                                Text(
                                    "${uiState.bank.size} / 1000 موقف",
                                    color = Color(0xFF6EE7B7),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (uiState.bank.size / 1000f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                            color = Color(0xFF34D399),
                            trackColor = Color(0xFF1E293B)
                        )

                        if (uiState.genLoading && uiState.genStatus.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "${uiState.genStatus} (${uiState.genBatch}/24)",
                                color = Color(0xFFFDE68A),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (uiState.genError.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFEF4444).copy(alpha = 0.2f),
                                border = BorderStroke(1.dp, Color(0xFFF87171).copy(alpha = 0.4f))
                            ) {
                                Text(
                                    uiState.genError,
                                    color = Color(0xFFFECACA),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onGenerateBank,
                                enabled = !uiState.genLoading && uiState.bank.size < 1000,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("generate_bank_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (uiState.bank.size >= 1000) Color(0xFF047857) else Color(0xFFF59E0B),
                                    contentColor = if (uiState.bank.size >= 1000) Color.White else Color(0xFF020617)
                                )
                            ) {
                                Text(
                                    when {
                                        uiState.bank.size >= 1000 -> "البنك الكامل جاهز (1000)"
                                        uiState.genLoading -> "جاري التوليد..."
                                        else -> "توليد البنك الكامل (1000 موقف)"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = onExportJson,
                                modifier = Modifier.height(48.dp).testTag("export_json_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFF475569))
                            ) {
                                Icon(Icons.Default.Download, contentDescription = "Export JSON", tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Export JSON", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            uiState.progress.activeRun?.let { active ->
                item(span = { GridItemSpan(2) }) {
                    Button(
                        onClick = { onStartSeries(active.seriesNumber, active) },
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("resume_run_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = "استئناف", tint = Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "استئناف الامتحان (السلسلة ${active.seriesNumber} • الموقف ${active.currentIndex + 1}/40)",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White
                        )
                    }
                }
            }

            item(span = { GridItemSpan(2) }) {
                Button(
                    onClick = { onStartSeries(1, null) },
                    modifier = Modifier.fillMaxWidth().height(58.dp).testTag("start_series_1_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Icon(Icons.Default.DirectionsCar, contentDescription = "ابدأ القيادة", tint = Color(0xFFFDE047))
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ابدأ القيادة العملية فوراً (السلسلة 1)", fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color.White)
                        Text("40 موقف عملي مدمج • بدون اختيارات كتابية!", fontSize = 11.sp, color = Color(0xFFFEF9C3))
                    }
                }
            }

            if (uiState.progress.earnedBadges.isNotEmpty()) {
                item(span = { GridItemSpan(2) }) {
                    val unlockedBadges = FunnyBadgeId.entries.filter { it.id in uiState.progress.earnedBadges }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF0F172A).copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, Color(0x66FACC15)),
                        modifier = Modifier.fillMaxWidth().testTag("profile_badges_shelf")
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                "ألقابك المحصلة في ملفك (${unlockedBadges.size}/${FunnyBadgeId.entries.size})",
                                color = Color(0xFFFDE047),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(unlockedBadges) { b ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color(0xFF1E293B),
                                        border = BorderStroke(1.dp, Color(0xFFF59E0B))
                                    ) {
                                        Text(
                                            "${b.icon} ${b.title}",
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(span = { GridItemSpan(2) }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "السلاسل التدريبية (25 سلسلة × 40 موقفاً)",
                        color = Color(0xFFCBD5E1),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val bestRecord = uiState.progress.completedSeries.values.maxByOrNull { it.score }
                            val msg = ShareChallengeHelper.buildHomeShareMessage(bestRecord)
                            ShareChallengeHelper.shareChallenge(context, msg)
                        },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("home_share_button"),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF25D366),
                            contentColor = Color(0xFF022C22)
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "مشاركة التحدي", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("تحدّى صحابك", fontSize = 11.sp, fontWeight = FontWeight.Black)
                    }
                }
            }

            items(ScenarioData.seriesList, key = { it.seriesNumber }) { s ->
                val isUnlocked = s.seriesNumber == 1 ||
                    s.seriesNumber <= uiState.progress.unlockedSeries ||
                    uiState.remainingUnlockMs > 0L
                val record = uiState.progress.completedSeries[s.seriesNumber]
                Card(
                    onClick = { onSeriesTapped(s.seriesNumber) },
                    modifier = Modifier.fillMaxWidth().testTag("series_card_${s.seriesNumber}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isUnlocked) Color(0xFF1E293B) else Color(0xFF0F172A).copy(alpha = 0.6f)
                    ),
                    border = BorderStroke(1.dp, if (isUnlocked) Color(0xFF475569) else Color(0xFF1E293B))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(s.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                            if (record != null) {
                                Text(
                                    "${record.score}/40",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = if (record.passed) Color(0xFF6EE7B7) else Color(0xFFFCA5A5)
                                )
                            } else if (!isUnlocked) {
                                Icon(Icons.Default.Lock, contentDescription = "مقفل", tint = Color(0xFF64748B), modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            s.env.label,
                            color = Color(s.env.badgeHex),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    if (uiState.showUnlockDialog) {
        UnlockSeriesDialog(
            requestCode = uiState.requestCode,
            errorMessage = uiState.unlockError,
            onSendWhatsApp = {
                val msg = "السلام عليكم، أريد كود تفعيل لعبة البيرمي لمدة 48 ساعة. رقم الطلب: ${uiState.requestCode}"
                val url = "https://wa.me/${ActivationMath.WHATSAPP_NUMBER}?text=${Uri.encode(msg)}"
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                } catch (_: Exception) {
                    Toast.makeText(context, "تعذر فتح واتساب على هذا الجهاز", Toast.LENGTH_SHORT).show()
                }
            },
            onActivate = onVerifyActivationCode,
            onDismiss = onDismissUnlockDialog
        )
    }

    if (uiState.showAdminPinDialog) {
        AdminPinDialog(
            errorMessage = uiState.adminPinError,
            onVerifyPin = onVerifyAdminPin,
            onDismiss = onDismissAdminDialogs
        )
    }

    if (uiState.showAdminCalcDialog) {
        AdminCalculatorDialog(
            uiState = uiState,
            onStartVoiceRecording = onStartVoiceRecording,
            onStopVoiceRecording = onStopVoiceRecording,
            onPreviewAudioClip = onPreviewAudioClip,
            onDeleteRecordedClip = onDeleteRecordedClip,
            onMicPermissionDenied = onMicPermissionDenied,
            onGenerateGeminiAudio = onGenerateGeminiAudio,
            onDismiss = onDismissAdminDialogs
        )
    }
}

@Composable
private fun OnDemandGenerationDialog(
    seriesNumber: Int,
    loading: Boolean,
    errorMessage: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    val seriesInfo = ScenarioData.seriesList.firstOrNull { it.seriesNumber == seriesNumber }
        ?: ScenarioData.seriesList.first()

    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        containerColor = Color(0xFF0F172A),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFE2E8F0),
        modifier = Modifier.testTag("on_demand_loading_dialog"),
        title = {
            Text(
                "تحضير السلسلة $seriesNumber",
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (loading) {
                    CircularProgressIndicator(
                        color = Color(0xFFFACC15),
                        modifier = Modifier.size(42.dp)
                    )
                    Text(
                        "جاري توليد 40 موقفاً عملياً جديداً خاصاً بالسلسلة $seriesNumber (${seriesInfo.env.label})...",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "يتم الحفظ تلقائياً في الذاكرة المحلية بدون أي تكرار مع السلسلة 1.",
                        fontSize = 11.sp,
                        color = Color(0xFF94A3B8),
                        textAlign = TextAlign.Center
                    )
                } else if (errorMessage.isNotBlank()) {
                    Text(
                        errorMessage,
                        color = Color(0xFFFCA5A5),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("on_demand_error_text")
                    )
                }
            }
        },
        confirmButton = {
            if (!loading && errorMessage.isNotBlank()) {
                Button(
                    onClick = onRetry,
                    modifier = Modifier.height(48.dp).testTag("on_demand_retry_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B), contentColor = Color(0xFF020617))
                ) {
                    Text("إعادة المحاولة", fontWeight = FontWeight.Black)
                }
            }
        },
        dismissButton = {
            if (!loading) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("on_demand_close_button")
                ) {
                    Text("إغلاق", color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                }
            }
        }
    )
}

@Composable
private fun UnlockSeriesDialog(
    requestCode: Int,
    errorMessage: String,
    onSendWhatsApp: () -> Unit,
    onActivate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var codeInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F172A),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFE2E8F0),
        title = {
            Text(
                "فتح جميع السلاسل لمدة 48 ساعة",
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "أرسل رقم الطلب التالي عبر واتساب للحصول على كود التفعيل الخاص بجهازك:",
                    fontSize = 12.sp,
                    color = Color(0xFFCBD5E1),
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF1E293B),
                    border = BorderStroke(1.5.dp, Color(0xFFFACC15)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("رقم الطلب", fontSize = 11.sp, color = Color(0xFFFCD34D), fontWeight = FontWeight.Bold)
                        Text(
                            requestCode.toString(),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().testTag("unlock_request_code_text")
                        )
                    }
                }

                Button(
                    onClick = onSendWhatsApp,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("whatsapp_send_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A), contentColor = Color.White)
                ) {
                    Text("إرسال رقم الطلب عبر واتساب", fontSize = 13.sp, fontWeight = FontWeight.Black)
                }

                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it },
                    label = { Text("أدخل كود التفعيل", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("activation_code_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFFFACC15),
                        unfocusedBorderColor = Color(0xFF475569),
                        focusedLabelColor = Color(0xFFFACC15),
                        unfocusedLabelColor = Color(0xFF94A3B8)
                    )
                )

                if (errorMessage.isNotBlank()) {
                    Text(
                        errorMessage,
                        color = Color(0xFFFCA5A5),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onActivate(codeInput) },
                modifier = Modifier.height(48.dp).testTag("activate_now_button"),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B), contentColor = Color(0xFF020617))
            ) {
                Text("تفعيل الآن", fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text("إغلاق", color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun AdminPinDialog(
    errorMessage: String,
    onVerifyPin: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F172A),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFE2E8F0),
        title = {
            Text("حاسبة المطور السرية", fontSize = 16.sp, fontWeight = FontWeight.Black)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { pinInput = it },
                    label = { Text("كلمة السر", fontSize = 12.sp) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth().testTag("admin_pin_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFFFACC15),
                        unfocusedBorderColor = Color(0xFF475569)
                    )
                )
                if (errorMessage.isNotBlank()) {
                    Text(errorMessage, color = Color(0xFFFCA5A5), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onVerifyPin(pinInput) },
                modifier = Modifier.height(48.dp).testTag("admin_pin_submit_button"),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B), contentColor = Color(0xFF020617))
            ) {
                Text("دخول", fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text("إلغاء", color = Color(0xFF94A3B8))
            }
        }
    )
}

@Composable
private fun AdminCalculatorDialog(
    uiState: GameUiState,
    onStartVoiceRecording: (String) -> Unit,
    onStopVoiceRecording: () -> Unit,
    onPreviewAudioClip: (AudioClipEntry) -> Unit,
    onDeleteRecordedClip: (String) -> Unit,
    onMicPermissionDenied: () -> Unit,
    onGenerateGeminiAudio: () -> Unit,
    onDismiss: () -> Unit
) {
    var reqInput by remember { mutableStateOf("") }
    var pendingRecordClipId by remember { mutableStateOf<String?>(null) }
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val parsedReq = reqInput.trim().toIntOrNull()
    val generatedCode = if (parsedReq != null && parsedReq in 1000..9999) {
        ActivationMath.computeActivationCode(parsedReq)
    } else ""

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val target = pendingRecordClipId
        pendingRecordClipId = null
        if (granted && target != null) {
            onStartVoiceRecording(target)
        } else if (!granted) {
            onMicPermissionDenied()
        }
    }

    fun requestRecordForClip(clipId: String) {
        if (uiState.recordingClipId == clipId) {
            onStopVoiceRecording()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            onStartVoiceRecording(clipId)
        } else {
            pendingRecordClipId = clipId
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0F172A),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFE2E8F0),
        title = {
            Text("لوحة المطور السرية", fontSize = 16.sp, fontWeight = FontWeight.Black)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "حاسبة الأكواد (48 ساعة)",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFFFACC15),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reqInput,
                    onValueChange = { if (it.length <= 4) reqInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("رقم طلب الزبون (4 أرقام)", fontSize = 12.sp) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().testTag("admin_req_code_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF34D399),
                        unfocusedBorderColor = Color(0xFF475569)
                    )
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF1E293B),
                    border = BorderStroke(1.dp, Color(0xFF34D399)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("كود التفعيل الناتج", fontSize = 11.sp, color = Color(0xFF6EE7B7))
                        Text(
                            generatedCode.ifBlank { "------" },
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            modifier = Modifier.testTag("admin_generated_code_text")
                        )
                    }
                }

                Button(
                    onClick = {
                        if (generatedCode.isNotBlank()) {
                            clipboard.setText(AnnotatedString(generatedCode))
                            Toast.makeText(context, "تم نسخ الكود: $generatedCode", Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = generatedCode.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_copy_code_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669), contentColor = Color.White)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "نسخ الكود", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("نسخ الكود", fontWeight = FontWeight.Black)
                }

                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF1E293B),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                    modifier = Modifier.fillMaxWidth().testTag("voice_studio_section")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "استوديو تسجيل الأصوات السريع",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFFFDE047)
                        )
                        Text(
                            "سجل الجمل بصوتك المغربي أو بصوت صديقك ليتم تشغيلها فوراً مكان المؤثرات الافتراضية!",
                            fontSize = 11.sp,
                            color = Color(0xFFCBD5E1)
                        )
                        Button(
                            onClick = onGenerateGeminiAudio,
                            enabled = !uiState.geminiAudioGenerating && uiState.geminiAudioCount < 15,
                            modifier = Modifier.fillMaxWidth().height(42.dp).testTag("generate_gemini_audio_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7), contentColor = Color.White)
                        ) {
                            Text(
                                when {
                                    uiState.geminiAudioCount >= 15 -> "أصوات Gemini المغربية جاهزة (15/15) ✅"
                                    uiState.geminiAudioGenerating -> "جاري توليد أصوات Gemini (${uiState.geminiAudioCount}/15)..."
                                    else -> "✨ توليد 15 صوت دارجة (Gemini: ${uiState.geminiAudioCount}/15)"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            )
                        }

                        if (uiState.studioStatus.isNotBlank()) {
                            Text(
                                uiState.studioStatus,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF6EE7B7)
                            )
                        }
                        if (uiState.studioError.isNotBlank()) {
                            Text(
                                uiState.studioError,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFCA5A5)
                            )
                        }

                        AudioCategory.entries.forEach { category ->
                            val entries = AudioClipCatalog.categorizedMap[category].orEmpty()
                            Text(
                                category.titleDarija,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF38BDF8),
                                modifier = Modifier.padding(top = 4.dp)
                            )

                            entries.forEach { entry ->
                                val isRecordingThis = uiState.recordingClipId == entry.id
                                val isRecorded = uiState.recordedClips.containsKey(entry.id)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFF0F172A),
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            isRecordingThis -> Color(0xFFEF4444)
                                            isRecorded -> Color(0xFF10B981)
                                            else -> Color(0xFF334155)
                                        }
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                entry.phraseDarija,
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (isRecorded) {
                                                Text(
                                                    "مسجل ✅",
                                                    color = Color(0xFF6EE7B7),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Black,
                                                    modifier = Modifier.padding(start = 6.dp)
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Button(
                                                onClick = { requestRecordForClip(entry.id) },
                                                enabled = uiState.recordingClipId == null || isRecordingThis,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(40.dp)
                                                    .testTag("record_clip_${entry.id}"),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (isRecordingThis) Color(0xFFDC2626) else Color(0xFFF59E0B),
                                                    contentColor = if (isRecordingThis) Color.White else Color(0xFF020617)
                                                )
                                            ) {
                                                Text(
                                                    if (isRecordingThis) "⏹️ إيقاف وحفظ" else "🎤 تسجيل صوتي",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Black
                                                )
                                            }

                                            OutlinedButton(
                                                onClick = { onPreviewAudioClip(entry) },
                                                enabled = uiState.recordingClipId == null,
                                                modifier = Modifier.height(40.dp).testTag("preview_clip_${entry.id}"),
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, Color(0xFF475569)),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text("▶", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
                                            }

                                            if (isRecorded) {
                                                OutlinedButton(
                                                    onClick = { onDeleteRecordedClip(entry.id) },
                                                    enabled = uiState.recordingClipId == null,
                                                    modifier = Modifier.height(40.dp).testTag("delete_clip_${entry.id}"),
                                                    shape = RoundedCornerShape(8.dp),
                                                    border = BorderStroke(1.dp, Color(0xFFEF4444)),
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                                ) {
                                                    Text("حذف", color = Color(0xFFFCA5A5), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.minimumInteractiveComponentSize()) {
                Text("إغلاق", color = Color(0xFFFACC15), fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun PlayScreen(
    uiState: GameUiState,
    onToggleMute: () -> Unit,
    onTestAudio: () -> Unit,
    onExitToHome: () -> Unit,
    onControlsChanged: (Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
    onSelectLight: (String) -> Unit,
    onHonk: () -> Unit
) {
    val context = LocalContext.current
    val scenario = uiState.seriesScenarios.getOrNull(uiState.currentIndex)
    val speedInt = uiState.renderState.speedKmh.toInt()

    Box(modifier = Modifier.fillMaxSize()) {
        // 3D Perspective Road & R4 Car Canvas
        Driving3DCanvas(state = uiState.renderState, modifier = Modifier.fillMaxSize())

        // TOP COMPACT HUD BANNER (Does NOT cover the road!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xCC020617),
                border = BorderStroke(1.dp, Color(0xFF334155))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onExitToHome,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("play_back_button"),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("رجوع", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        HudChip("س${uiState.activeSeries} • ${uiState.currentIndex + 1}/40", Color(0xFFFCD34D))
                        HudChip("الأدب ${uiState.politeness}%", Color(0xFF6EE7B7))
                        HudChip(
                            "مخالفات ${uiState.strikes}/9",
                            if (uiState.strikes >= 6) Color(0xFFFFFFFF) else Color(0xFFFDA4AF),
                            bg = if (uiState.strikes >= 6) Color(0xFFDC2626) else Color(0xFF1E293B)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = {
                                onTestAudio()
                                Toast.makeText(context, "الصوت خدام ناضي!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("play_test_audio_button"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFFACC15)),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "اختبار الصوت",
                                tint = Color(0xFFFACC15),
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        OutlinedButton(
                            onClick = onToggleMute,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("play_mute_button"),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(6.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "الصوت",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Monitor Prompt & Sign Badge
            if (scenario != null) {
                val isAlert = scenario.type == "mechanic_alert"
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xDD0F172A),
                    border = BorderStroke(1.5.dp, if (isAlert) Color(0xFFEF4444) else Color(0x66FBBF24))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isAlert) Color(0xFFB91C1C) else Color(0xFF1E3A8A),
                            border = BorderStroke(2.dp, Color(0xFFFACC15))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isAlert) {
                                    Icon(Icons.Default.Warning, contentDescription = "تحذير", tint = Color(0xFFFDE047), modifier = Modifier.size(26.dp))
                                } else {
                                    Text(
                                        when (scenario.type) {
                                            "speed" -> "${scenario.speedLimit}"
                                            "stop" -> "قف"
                                            "park" -> if (scenario.subtype == "blue_ok") "P" else "NO"
                                            "overtake" -> if (scenario.subtype == "solid_no" || scenario.subtype == "curve_no") "X" else "<<"
                                            else -> "!"
                                        },
                                        color = Color.White,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    scenario.signLabel,
                                    color = Color(0xFFFBBF24),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "$speedInt km/h",
                                    color = Color(0xFF67E8F9),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            Text(
                                "المونيتور: ${scenario.promptDarija}",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }

            if (uiState.karrossaBubble.isNotBlank()) {
                Surface(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xEE064E3B),
                    border = BorderStroke(1.dp, Color(0xFF34D399))
                ) {
                    Text(
                        "مول الكروسة: \"${uiState.karrossaBubble}\"",
                        color = Color(0xFFD1FAE5),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            uiState.politenessBadge?.let { badge ->
                Surface(
                    modifier = Modifier.align(Alignment.CenterHorizontally).testTag("politeness_delta_badge"),
                    shape = RoundedCornerShape(999.dp),
                    color = if (badge.delta >= 0) Color(0xEE047857) else Color(0xEEB91C1C),
                    border = BorderStroke(1.dp, if (badge.delta >= 0) Color(0xFF6EE7B7) else Color(0xFFFCA5A5))
                ) {
                    Text(
                        badge.label,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
            }

            uiState.feedbackBanner?.let { fb ->
                Surface(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    shape = RoundedCornerShape(14.dp),
                    color = if (fb.passed) Color(0xEE059669) else Color(0xEEDC2626),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f))
                ) {
                    Text(
                        fb.message,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // BOTTOM TOUCH CONTROLS
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Light mode pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                LightButton("تقابل", "low", uiState.renderState.lightMode, Icons.Default.LightMode, onSelectLight)
                Spacer(Modifier.width(8.dp))
                LightButton("طريق", "high", uiState.renderState.lightMode, Icons.Default.FlashlightOn, onSelectLight)
                Spacer(Modifier.width(8.dp))
                LightButton("ضباب", "fog", uiState.renderState.lightMode, Icons.Default.WbCloudy, onSelectLight)
            }

            // Force LTR for spatial left/right steering and pedals
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Steering Left / Right
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HoldPadButton(
                            label = "يسار",
                            bgColor = Color(0xDD0F172A),
                            borderColor = Color(0xFF64748B),
                            modifier = Modifier.size(66.dp).testTag("steer_left_button"),
                            onHoldChanged = { onControlsChanged(null, null, it, null) }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "يسار", tint = Color.White)
                        }
                        HoldPadButton(
                            label = "يمين",
                            bgColor = Color(0xDD0F172A),
                            borderColor = Color(0xFF64748B),
                            modifier = Modifier.size(66.dp).testTag("steer_right_button"),
                            onHoldChanged = { onControlsChanged(null, null, null, it) }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "يمين", tint = Color.White)
                        }
                    }

                    // Horn
                    Button(
                        onClick = onHonk,
                        modifier = Modifier.size(58.dp).testTag("horn_button"),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B), contentColor = Color(0xFF020617)),
                        border = BorderStroke(2.dp, Color(0xFFFEF08A)),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Campaign, contentDescription = "كلاكسون", modifier = Modifier.size(20.dp))
                            Text("كلاكسون", fontSize = 9.sp, fontWeight = FontWeight.Black)
                        }
                    }

                    // STOP & GAZ Pedals
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                        HoldPadButton(
                            label = "STOP",
                            bgColor = Color(0xEEDC2626),
                            borderColor = Color(0xFFFCA5A5),
                            modifier = Modifier.size(66.dp).testTag("stop_pedal_button"),
                            onHoldChanged = { onControlsChanged(if (it) false else null, it, null, null) }
                        ) {
                            Text("فران", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        HoldPadButton(
                            label = "GAZ",
                            bgColor = Color(0xEE059669),
                            borderColor = Color(0xFF6EE7B7),
                            modifier = Modifier.width(66.dp).height(82.dp).testTag("gaz_pedal_button"),
                            onHoldChanged = { onControlsChanged(it, if (it) false else null, null, null) }
                        ) {
                            Text("كاز", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudChip(text: String, textColor: Color, bg: Color = Color(0xFF1E293B)) {
    Surface(shape = RoundedCornerShape(8.dp), color = bg) {
        Text(
            text = text,
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun LightButton(
    label: String,
    mode: String,
    activeMode: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onSelect: (String) -> Unit
) {
    val active = activeMode == mode
    Button(
        onClick = { onSelect(mode) },
        modifier = Modifier.height(44.dp).testTag("light_${mode}_button"),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (active) Color(0xFFFBBF24) else Color(0xDD0F172A),
            contentColor = if (active) Color(0xFF020617) else Color.White
        ),
        border = BorderStroke(1.dp, if (active) Color(0xFFFEF08A) else Color(0xFF475569)),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun HoldPadButton(
    label: String,
    bgColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    onHoldChanged: (Boolean) -> Unit,
    iconContent: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onHoldChanged(true)
                    waitForUpOrCancellation()
                    onHoldChanged(false)
                }
            },
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(2.dp, borderColor),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            iconContent()
            Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun ExamResultScreen(
    uiState: GameUiState,
    onRetry: () -> Unit,
    onNextSeries: () -> Unit,
    onHome: () -> Unit
) {
    val context = LocalContext.current
    val passed = uiState.score >= 32 && uiState.strikes < 9
    val canAdvance = passed && uiState.activeSeries < 25
    val badge = uiState.earnedBadge ?: ResultInsightsEngine.evaluateFunnyBadge(
        RunBehaviorStats(uiState.score, uiState.strikes, uiState.politeness, uiState.violations)
    )
    val breakingNews = uiState.breakingNewsHeadline.ifBlank {
        ResultInsightsEngine.buildBreakingNewsHeadline(uiState.score, passed)
    }
    val realExamTip = uiState.realExamTip ?: ResultInsightsEngine.buildRealExamTip(uiState.violations)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF020617))
            .padding(14.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
            border = BorderStroke(2.dp, Color(0xFF334155))
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                // 1. Breaking News Headline Ticker
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF450A0A),
                    border = BorderStroke(1.5.dp, Color(0xFFEF4444)),
                    modifier = Modifier.fillMaxWidth().testTag("breaking_news_banner")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFDC2626)
                        ) {
                            Text(
                                "عاجل 🚨",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = breakingNews,
                            color = Color(0xFFFEF2F2),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            lineHeight = 16.sp,
                            modifier = Modifier.weight(1f).testTag("breaking_news_text")
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Scrollable middle insights & violations log
                LazyColumn(
                    modifier = Modifier.weight(1f).testTag("result_insights_list"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "ورقة الامتحان — محضر المخالفات (السلسلة ${uiState.activeSeries})",
                                color = Color(0xFFFBBF24),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${uiState.score}/40 — ${if (passed) "ناجح ✅" else "ساقط ❌"}",
                                color = if (passed) Color(0xFF34D399) else Color(0xFFF87171),
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.Center) {
                                HudChip("نسبة الأدب: ${uiState.politeness}%", Color(0xFF6EE7B7))
                                Spacer(Modifier.width(8.dp))
                                HudChip("المخالفات: ${uiState.strikes}/9", Color(0xFFFDA4AF))
                            }
                        }
                    }

                    // 2. Funny Badge Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF1E1B4B),
                            border = BorderStroke(1.5.dp, Color(0xFFFACC15)),
                            modifier = Modifier.fillMaxWidth().testTag("earned_badge_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    modifier = Modifier.size(52.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF312E81),
                                    border = BorderStroke(1.dp, Color(0xFFFDE047))
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(badge.icon, fontSize = 28.sp)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "لقبك الكوميدي الجديد:",
                                        color = Color(0xFFA5B4FC),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        badge.displayWithIcon,
                                        color = Color(0xFFFDE047),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.testTag("earned_badge_title")
                                    )
                                    Text(
                                        badge.funnySubtitle,
                                        color = Color(0xFFE0E7FF),
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }
                    }

                    // Monitor Verdict Box
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF1E293B),
                            border = BorderStroke(1.dp, Color(0x4DFBBF24)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = when {
                                    passed -> "المونيتور: تبارك الله عليك! سياقة ديال المعلمين واحترام للراجلين ومول الكروسة. البيرمي مضمون!"
                                    uiState.strikes >= 9 -> "المونيتور: وصلتي 9 مخالفات ووقفنا الامتحان! خاصك تركز فالبلايك والفران والبوطاغاز ما تزعزعش."
                                    else -> "المونيتور: قريب تنجح ولكن باقي خاصك شوية التركيز فالأسبقية والسرعة. عاود السلسلة وغادي تنجح!"
                                },
                                color = Color(0xFFFEF3C7),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // 3. Real Exam Tip Box (Educational Value)
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF0C4A6E).copy(alpha = 0.45f),
                            border = BorderStroke(1.5.dp, Color(0xFF38BDF8)),
                            modifier = Modifier.fillMaxWidth().testTag("real_exam_tip_card")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "💡 علاش سقطتي؟ (نصيحة المونيتور للامتحان الحقيقي)",
                                    color = Color(0xFF7DD3FC),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black
                                )
                                if (realExamTip.repeatCount > 0) {
                                    Text(
                                        "المخالفة الأكثر تكراراً: ${realExamTip.repeatedViolationLabel} (${realExamTip.repeatCount}×)",
                                        color = Color(0xFFFDE68A),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = realExamTip.adviceDarija,
                                    color = Color(0xFFE0F2FE),
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.testTag("real_exam_tip_text")
                                )
                            }
                        }
                    }

                    // Violations Header
                    item {
                        Text(
                            "جدول المخالفات المرتكبة (${uiState.violations.size})",
                            color = Color(0xFFE2E8F0),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    if (uiState.violations.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFF022C22),
                                border = BorderStroke(1.dp, Color(0xFF047857))
                            ) {
                                Text(
                                    "نظيف 100%! ما ارتكبتي حتى مخالفة!",
                                    color = Color(0xFF6EE7B7),
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    } else {
                        items(uiState.violations) { v ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF1E293B),
                                border = BorderStroke(1.dp, Color(0xFF334155))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("#${v.questionNumber}", color = Color(0xFFF87171), fontWeight = FontWeight.Black, fontSize = 13.sp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(v.signLabel, color = Color(0xFFFCD34D), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text(v.reason, color = Color(0xFFE2E8F0), fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                // 4. WhatsApp Share Button with Badge
                Button(
                    onClick = {
                        val shareText = ShareChallengeHelper.buildResultShareMessage(
                            score = uiState.score,
                            politeness = uiState.politeness,
                            passed = passed,
                            badge = badge
                        )
                        ShareChallengeHelper.shareChallenge(context, shareText)
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("result_share_whatsapp_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF25D366),
                        contentColor = Color(0xFF022C22)
                    ),
                    border = BorderStroke(1.5.dp, Color(0xFF86EFAC))
                ) {
                    Icon(Icons.Default.Share, contentDescription = "مشاركة النتيجة", modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "📲 تحدّى صحابك فواتساب (مشاركة النتيجة)",
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onRetry,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("retry_series_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B), contentColor = Color(0xFF020617))
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "إعادة", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("إعادة السلسلة", fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }

                    if (canAdvance) {
                        Button(
                            onClick = onNextSeries,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("next_series_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                        ) {
                            Text("السلسلة الموالية", fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color.White)
                        }
                    }

                    OutlinedButton(
                        onClick = onHome,
                        modifier = Modifier.height(48.dp).testTag("result_home_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF475569))
                    ) {
                        Icon(Icons.Default.Home, contentDescription = "الرئيسية", tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("الرئيسية", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun MonitorForgivenessDialog(
    isVip: Boolean,
    waitingSeconds: Int,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val isWaiting = waitingSeconds > 0
    AlertDialog(
        onDismissRequest = {},
        containerColor = Color(0xFF0F172A),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFE2E8F0),
        modifier = Modifier.testTag("monitor_forgiveness_dialog"),
        title = {
            Text(
                text = if (isWaiting) "⏳ استراحة أتاي المونيتور" else "🥺 مسامحة المونيتور (فرصة أخيرة)",
                color = Color(0xFFFACC15),
                fontSize = 17.sp,
                fontWeight = FontWeight.Black
            )
        },
        text = {
            if (isWaiting) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(72.dp)) {
                        CircularProgressIndicator(
                            progress = { ((10 - waitingSeconds).coerceIn(0, 10)) / 10f },
                            modifier = Modifier.fillMaxSize(),
                            color = Color(0xFF25D366),
                            trackColor = Color(0xFF1E293B),
                            strokeWidth = 6.dp
                        )
                        Text(
                            "$waitingSeconds",
                            color = Color(0xFFFDE047),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Text(
                        text = "⏳ المونيتور كيشرب كاس أتاي كيتسناك تكمل الإعلان... ($waitingSeconds ثواني)",
                        color = Color(0xFFFEF3C7),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("forgiveness_waiting_text")
                    )
                    LinearProgressIndicator(
                        progress = { ((10 - waitingSeconds).coerceIn(0, 10)) / 10f },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                        color = Color(0xFF25D366),
                        trackColor = Color(0xFF1E293B)
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF1E293B),
                        border = BorderStroke(1.dp, Color(0x66FBBF24))
                    ) {
                        Text(
                            text = "واااا خويا راك فرعتي لينا الطوموبيل! سقطتي ولكن بقيتي فيا... بغيتيني نغمض عيني ونمسح ليك 3 مخالفات باش تكمل السلسلة؟ تفرج فهاد الإعلان باش نبرد غدايدي!",
                            color = Color(0xFFFEF3C7),
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(12.dp).testTag("forgiveness_message_text")
                        )
                    }

                    Button(
                        onClick = onAccept,
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("forgiveness_accept_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF25D366),
                            contentColor = Color(0xFF022C22)
                        ),
                        border = BorderStroke(1.5.dp, if (isVip) Color(0xFFFACC15) else Color(0xFF86EFAC))
                    ) {
                        Text(
                            text = if (isVip) {
                                "👑 مسامحة المونيتور مجاناً (بدون إعلان VIP)"
                            } else {
                                "🎬 تفرج فالإعلان وخلّي المونيتور يسامحك (+3 فرص)"
                            },
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }

                    Button(
                        onClick = onDecline,
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("forgiveness_decline_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF334155),
                            contentColor = Color(0xFFE2E8F0)
                        )
                    ) {
                        Text(
                            "لا شكراً، نعاود السلسلة من الأول",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {}
    )
}
