package com.example.ui.screens.settings

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.call.CallRecordingItem
import com.example.call.SpeakerCallRecorder
import com.example.data.model.AppSettings
import com.example.data.model.ContactEntry
import com.example.ui.components.appFilterChipColors
import com.example.util.ArabicPhoneUtils
import com.example.util.SafFolderHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CallRecordingsPage(
    settings: AppSettings,
    allContacts: List<ContactEntry> = emptyList(),
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val isRecording by SpeakerCallRecorder.isRecording.collectAsStateWithLifecycle()
    val startedAt by SpeakerCallRecorder.recordingStartedAtMs.collectAsStateWithLifecycle()
    val playingId by SpeakerCallRecorder.playingId.collectAsStateWithLifecycle()
    val playbackDurationMs by SpeakerCallRecorder.playbackDurationMs.collectAsStateWithLifecycle()
    val playbackSpeed by SpeakerCallRecorder.playbackSpeed.collectAsStateWithLifecycle()
    val activeSource by SpeakerCallRecorder.activeSourceLabel.collectAsStateWithLifecycle()
    val lastError by SpeakerCallRecorder.lastError.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var hasMicPerm by remember { mutableStateOf(SpeakerCallRecorder.hasRecordPermission(context)) }
    var recordings by remember { mutableStateOf<List<CallRecordingItem>>(emptyList()) }
    var elapsedSec by remember { mutableLongStateOf(0L) }
    var searchQuery by remember { mutableStateOf("") }
    var dateFilter by remember { mutableStateOf("ALL") }
    var playbackPosMs by remember { mutableLongStateOf(0L) }
    var resumeTick by remember { mutableIntStateOf(0) }
    var refreshJob by remember { mutableStateOf<Job?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current

    fun refreshList() {
        refreshJob?.cancel()
        refreshJob = scope.launch {
            recordings = withContext(Dispatchers.IO) {
                SpeakerCallRecorder.pruneOldRecordings(context, settings.recordingsFolderUri, settings.recordingsRetentionDays)
                SpeakerCallRecorder.listRecordings(context, settings.recordingsFolderUri)
            }
        }
    }

    val filteredRecordings = remember(recordings, searchQuery, dateFilter) {
        SpeakerCallRecorder.filterRecordings(recordings, searchQuery, dateFilter)
    }

    LaunchedEffect(settings.recordingsFolderUri, settings.recordingsRetentionDays) { refreshList() }
    LaunchedEffect(playingId) {
        if (playingId == null) {
            playbackPosMs = 0L
        } else {
            while (playingId != null) {
                playbackPosMs = SpeakerCallRecorder.currentPlaybackPositionMs().toLong()
                delay(250L)
            }
        }
    }
    LaunchedEffect(isRecording, startedAt) {
        while (isRecording && startedAt > 0L) {
            elapsedSec = ((System.currentTimeMillis() - startedAt) / 1000L).coerceAtLeast(0L)
            delay(500L)
        }
        elapsedSec = 0L
    }
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) { hasMicPerm = SpeakerCallRecorder.hasRecordPermission(context); resumeTick++ } }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs); refreshJob?.cancel(); SpeakerCallRecorder.stopPlayback() }
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            val persisted = SafFolderHelper.takePersistableFolderPermission(context, uri)
            if (persisted) {
                onUpdateSettings { it.copy(recordingsFolderUri = uri.toString()) }
                onShowMessage("تم اختيار مجلد حفظ التسجيلات")
            } else {
                onShowMessage("تعذر حفظ صلاحية الوصول لهذا المجلد")
            }
        }
    }

    var startAfterPerm by remember { mutableStateOf(false) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasMicPerm = granted
        if (granted && startAfterPerm) {
            startAfterPerm = false
            scope.launch {
                val started = withContext(Dispatchers.IO) {
                    SpeakerCallRecorder.startRecording(
                        context = context,
                        label = "تسجيل",
                        preferredSource = settings.callRecordingSource,
                        targetFolderUri = settings.recordingsFolderUri,
                    )
                }
                if (!started) {
                    onShowMessage(SpeakerCallRecorder.lastError.value.ifBlank { "تعذر بدء التسجيل الصوتي" })
                }
            }
        } else {
            startAfterPerm = false
            if (!granted) onShowMessage("يلزم منح صلاحية الميكروفون للتسجيل")
            else onShowMessage("تم منح صلاحية الميكروفون بنجاح")
        }
    }

    val folderLabel = remember(settings.recordingsFolderUri) {
        SafFolderHelper.folderDisplayName(settings.recordingsFolderUri)
    }
    val hasValidFolder = remember(settings.recordingsFolderUri, resumeTick) {
        settings.recordingsFolderUri.isNotBlank() && SafFolderHelper.hasPersistedPermission(context, settings.recordingsFolderUri)
    }
    val sourceOptions = remember {
        listOf(
            "AUTO" to "تلقائي (الأفضل)",
            "VOICE_CALL" to "خط المكالمة",
            "VOICE_COMMUNICATION" to "اتصال صوتي",
            "VOICE_RECOGNITION" to "تعرف صوتي",
            "MIC" to "الميكروفون",
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsPageHeader(
                title = stringResource(R.string.recordings_screen_title),
                subtitle = "تسجيل مشروع متوافق مع نظام أندرويد بمؤشر واضح، مع تحكم كامل في مجلد الحفظ ومصدر الصوت.",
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
                    verticalArrangement = Arrangement.spacedBy(10.dp),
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
                    if (isRecording && activeSource.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(50), color = SettingsBadgeColors.Red.copy(alpha = 0.14f)) {
                            Text("المصدر النشط: $activeSource", style = MaterialTheme.typography.labelMedium, color = SettingsBadgeColors.Red, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp))
                        }
                    }
                    if (lastError.isNotBlank() && !isRecording) {
                        Surface(shape = RoundedCornerShape(14.dp), color = SettingsBadgeColors.Red.copy(alpha = 0.1f)) {
                            Text(lastError, style = MaterialTheme.typography.labelMedium, color = SettingsBadgeColors.Red, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                        }
                    }
                    if (!hasMicPerm) {
                        OutlinedButton(
                            onClick = {
                                startAfterPerm = false
                                runCatching { permLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                    .onFailure { onShowMessage("تعذر طلب صلاحية الميكروفون") }
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("grant_mic_permission_btn"),
                        ) {
                            Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("منح صلاحية الميكروفون للتسجيل", fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(
                        text = "أثناء المكالمة يستخدم التطبيق المصادر الرسمية المتاحة فقط. إذا قيّد النظام خط المكالمة، يمكنك استخدام مكبر الصوت لالتقاط الطرفين بوضوح بعد إبلاغ الطرف الآخر.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = {
                            if (isRecording) {
                                scope.launch {
                                    val saved = withContext(Dispatchers.IO) { SpeakerCallRecorder.stopRecording(context) }
                                    refreshList()
                                    val msg = when {
                                        saved == null -> SpeakerCallRecorder.lastError.value.ifBlank { "تم إيقاف التسجيل" }
                                        saved.savedToExternalFolder -> "تم حفظ التسجيل في المجلد المختار"
                                        else -> "تم حفظ التسجيل في مجلد التطبيق الداخلي"
                                    }
                                    onShowMessage(msg)
                                }
                            } else if (SpeakerCallRecorder.hasRecordPermission(context)) {
                                hasMicPerm = true
                                scope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        SpeakerCallRecorder.startRecording(
                                            context = context,
                                            label = "تسجيل",
                                            preferredSource = settings.callRecordingSource,
                                            targetFolderUri = settings.recordingsFolderUri,
                                        )
                                    }
                                    if (!ok) {
                                        onShowMessage(SpeakerCallRecorder.lastError.value.ifBlank { "تعذر بدء التسجيل الصوتي" })
                                    }
                                }
                            } else {
                                startAfterPerm = true
                                runCatching { permLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                    .onFailure { onShowMessage("تعذر طلب صلاحية الميكروفون") }
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRecording) Color(0xFF18181B) else SettingsBadgeColors.Red,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier.testTag("recordings_toggle_button"),
                    ) {
                        Icon(if (isRecording) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isRecording) "إيقاف وحفظ" else "بدء تسجيل الآن", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            SettingsSectionHeader("التسجيل التلقائي للمكالمات")
            AutoCallRecordRulesCard(
                settings = settings,
                allContacts = allContacts,
                onUpdateSettings = onUpdateSettings,
                onShowMessage = onShowMessage,
            )
        }
        item {
            SettingsSectionHeader("مكان حفظ التسجيلات")
            SettingsGroupedCard {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SettingsIconBadge(icon = Icons.Default.FolderOpen, color = SettingsBadgeColors.Blue)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("المجلد الحالي", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = if (settings.recordingsFolderUri.isNotBlank() && !hasValidFolder) "$folderLabel (بحاجة لإعادة اختيار)" else folderLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                runCatching { folderPicker.launch(null) }
                                    .onFailure { onShowMessage("لا يوجد متصفح ملفات متاح") }
                            },
                            modifier = Modifier.weight(1f).testTag("pick_recordings_folder_btn"),
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("اختيار مجلد")
                        }
                        if (settings.recordingsFolderUri.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    onUpdateSettings { it.copy(recordingsFolderUri = "") }
                                    onShowMessage("تم الإرجاع للمجلد الافتراضي داخل التطبيق")
                                },
                                modifier = Modifier.testTag("reset_recordings_folder_btn"),
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("الافتراضي")
                            }
                        }
                    }
                }
            }
        }
        item {
            SettingsSectionHeader("إعدادات الصوت والمصدر")
            SettingsGroupedCard {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("مصدر التسجيل المفضّل", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        sourceOptions.forEach { (key, label) ->
                            FilterChip(
                                selected = settings.callRecordingSource == key,
                                onClick = { onUpdateSettings { it.copy(callRecordingSource = key) } },
                                label = { Text(label) },
                                colors = appFilterChipColors(),
                                modifier = Modifier.testTag("rec_source_$key"),
                            )
                        }
                    }
                    Text(
                        text = "ملاحظة: يعتمد نجاح تسجيل خط المكالمة مباشرة على الشركة المصنّعة وإصدار أندرويد؛ عند المنع ينتقل التطبيق تلقائياً لمصدر رسمي مسموح.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                SettingsRowDivider()
                SettingsToggleItem(
                    title = "تشغيل مكبر الصوت تلقائياً عند التسجيل",
                    subtitle = "يحسّن وضوح صوت الطرف الآخر أثناء المكالمات المسجلة عبر الميكروفون",
                    icon = Icons.AutoMirrored.Filled.VolumeUp,
                    iconColor = SettingsBadgeColors.Teal,
                    checked = settings.autoSpeakerOnRecord,
                    showDividerAfter = true,
                ) { v -> onUpdateSettings { it.copy(autoSpeakerOnRecord = v) } }
                CallRecordingsRetentionRow(
                    retentionDays = settings.recordingsRetentionDays,
                    onSelect = { days ->
                        onUpdateSettings { it.copy(recordingsRetentionDays = days) }
                        if (days > 0) onShowMessage("سيتم حذف التسجيلات الأقدم من $days يوماً تلقائياً")
                    },
                )
            }
        }
        item {
            Text(
                text = "التسجيلات المحفوظة (${filteredRecordings.size}/${recordings.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        if (recordings.isNotEmpty()) {
            item {
                CallRecordingsSearchAndFilter(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    dateFilter = dateFilter,
                    onDateFilterChange = { dateFilter = it },
                )
            }
        }
        if (filteredRecordings.isEmpty()) {
            item {
                SettingsGroupedCard {
                    Text(
                        text = if (recordings.isEmpty()) "لا توجد تسجيلات بعد. اضغط «بدء تسجيل الآن» أو سجّل مباشرة من شاشة المكالمة."
                        else "لا توجد تسجيلات مطابقة للبحث أو الفلتر المحدد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            item {
                SettingsGroupedCard {
                    filteredRecordings.forEachIndexed { idx, rec ->
                        val isPlaying = playingId == rec.id
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 2.dp, end = 0.dp, top = 8.dp, bottom = if (isPlaying) 2.dp else 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                IconButton(onClick = {
                                    if (!SpeakerCallRecorder.togglePlayback(context, rec)) {
                                        onShowMessage("تعذر تشغيل هذا التسجيل")
                                    }
                                }) {
                                    Icon(
                                        if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                        contentDescription = if (isPlaying) "إيقاف" else "تشغيل",
                                        tint = if (isPlaying) SettingsBadgeColors.Red else SettingsBadgeColors.Indigo,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(ArabicPhoneUtils.formatLtr(rec.displayName), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${ArabicPhoneUtils.formatDateTime(rec.timestampMs)} • ${ArabicPhoneUtils.formatDuration(rec.durationSec)} • ${ArabicPhoneUtils.formatLtr("${rec.sizeKb} KB")} • ${if (rec.isExternalFolder) "مجلد مختار" else "داخلي"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { if (!SpeakerCallRecorder.shareRecording(context, rec)) onShowMessage("تعذر مشاركة التسجيل") }) {
                                        Icon(Icons.Default.Share, contentDescription = "مشاركة التسجيل", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                    }
                                    IconButton(onClick = {
                                        scope.launch {
                                            val deleted = withContext(Dispatchers.IO) { SpeakerCallRecorder.deleteRecording(context, rec) }
                                            if (deleted) { refreshList(); onShowMessage("تم حذف التسجيل") } else onShowMessage("تعذر حذف التسجيل")
                                        }
                                    }) {
                                        Icon(Icons.Default.Delete, contentDescription = "حذف التسجيل", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                            if (isPlaying) {
                                RecordingInlinePlayerBar(
                                    positionMs = playbackPosMs.toInt(),
                                    durationMs = if (playbackDurationMs > 0) playbackDurationMs else (rec.durationSec * 1000L).toInt(),
                                    speed = playbackSpeed,
                                    onSeek = { ms -> SpeakerCallRecorder.seekTo(ms); playbackPosMs = ms.toLong() },
                                    onSpeedChange = { sp -> SpeakerCallRecorder.setPlaybackSpeed(sp) },
                                )
                            }
                        }
                        if (idx < filteredRecordings.lastIndex) SettingsRowDivider()
                    }
                }
            }
        }
    }
}
