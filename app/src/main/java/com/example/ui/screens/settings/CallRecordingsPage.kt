package com.example.ui.screens.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.call.CallRecordingItem
import com.example.call.SpeakerCallRecorder
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun CallRecordingsPage(
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val isRecording by SpeakerCallRecorder.isRecording.collectAsStateWithLifecycle()
    val startedAt by SpeakerCallRecorder.recordingStartedAtMs.collectAsStateWithLifecycle()
    val playingPath by SpeakerCallRecorder.playingPath.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var recordings by remember { mutableStateOf<List<CallRecordingItem>>(emptyList()) }
    var elapsedSec by remember { mutableLongStateOf(0L) }

    fun refreshList() {
        scope.launch {
            recordings = withContext(Dispatchers.IO) { SpeakerCallRecorder.listRecordings(context) }
        }
    }

    LaunchedEffect(Unit) { refreshList() }
    LaunchedEffect(isRecording, startedAt) {
        while (isRecording && startedAt > 0L) {
            elapsedSec = ((System.currentTimeMillis() - startedAt) / 1000L).coerceAtLeast(0L)
            delay(500L)
        }
        elapsedSec = 0L
    }
    DisposableEffect(Unit) {
        onDispose { SpeakerCallRecorder.stopPlayback() }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val started = SpeakerCallRecorder.startRecording(context, "تسجيل")
            if (!started) onShowMessage("تعذر بدء التسجيل الصوتي")
        } else {
            onShowMessage("يلزم منح صلاحية الميكروفون للتسجيل عبر مكبر الصوت")
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsPageHeader(
                title = "التسجيل عبر مكبر الصوت",
                subtitle = "سجّل مكالماتك وملاحظاتك الصوتية محلياً بلا حدود — جميع المميزات مفعّلة بالكامل.",
                showBack = true,
                onBack = onBack,
            )
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shadowElevation = 2.dp,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SettingsIconBadge(
                        icon = if (isRecording) Icons.Default.GraphicEq else Icons.Default.Mic,
                        color = SettingsBadgeColors.Red,
                    )
                    Text(
                        text = if (isRecording) ArabicPhoneUtils.formatTimerClock(elapsedSec) else "جاهز للتسجيل",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "أثناء المكالمة يمكنك الضغط على زر «تسجيل» مع تشغيل مكبر الصوت لالتقاط الطرفين بوضوح.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = {
                            if (isRecording) {
                                val saved = SpeakerCallRecorder.stopRecording()
                                refreshList()
                                onShowMessage(if (saved != null) "تم حفظ التسجيل بنجاح" else "تم إيقاف التسجيل")
                            } else if (SpeakerCallRecorder.hasRecordPermission(context)) {
                                val ok = SpeakerCallRecorder.startRecording(context, "تسجيل")
                                if (!ok) onShowMessage("تعذر بدء التسجيل الصوتي")
                            } else {
                                runCatching { permLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                    .onFailure { onShowMessage("تعذر طلب صلاحية الميكروفون") }
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRecording) Color(0xFF18181B) else SettingsBadgeColors.Red,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(if (isRecording) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isRecording) "إيقاف وحفظ" else "بدء تسجيل الآن", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            Text(
                text = "التسجيلات المحفوظة (${recordings.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        if (recordings.isEmpty()) {
            item {
                SettingsGroupedCard {
                    Text(
                        text = "لا توجد تسجيلات بعد. اضغط «بدء تسجيل الآن» أو سجّل مباشرة من شاشة المكالمة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            item {
                SettingsGroupedCard {
                    recordings.forEachIndexed { idx, rec ->
                        val isPlaying = playingPath == rec.file.absolutePath
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            IconButton(onClick = { SpeakerCallRecorder.togglePlayback(rec.file) }) {
                                Icon(
                                    if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "إيقاف" else "تشغيل",
                                    tint = if (isPlaying) SettingsBadgeColors.Red else SettingsBadgeColors.Indigo,
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(rec.displayName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text(
                                    "${ArabicPhoneUtils.formatDateTime(rec.timestampMs)} • ${ArabicPhoneUtils.formatDuration(rec.durationSec)} • ${rec.sizeKb} KB",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = {
                                SpeakerCallRecorder.deleteRecording(rec.file)
                                refreshList()
                                onShowMessage("تم حذف التسجيل")
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف التسجيل", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (idx < recordings.lastIndex) SettingsRowDivider()
                    }
                }
            }
        }
    }
}
