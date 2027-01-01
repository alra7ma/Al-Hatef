package com.example.ui.screens.settings

import android.Manifest
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.call.AutoRecordMode
import com.example.call.CallRecordingItem
import com.example.call.CallRecordingPolicy
import com.example.call.RecordingFormat
import com.example.call.RecordingQuality
import com.example.call.RecordingSortOrder
import com.example.call.SpeakerCallRecorder
import com.example.data.model.AppSettings
import com.example.data.model.ContactEntry
import com.example.util.SafFolderHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private enum class RecordingsTab(
    val labelAr: String,
    val icon: ImageVector,
) {
    LIBRARY("المكتبة", Icons.Default.LibraryMusic),
    RULES("قواعد التسجيل", Icons.AutoMirrored.Filled.Rule),
    AUDIO("الصوت والحفظ", Icons.Default.Tune),
}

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
    val isRecordingPaused by SpeakerCallRecorder.isRecordingPaused.collectAsStateWithLifecycle()
    val startedAt by SpeakerCallRecorder.recordingStartedAtMs.collectAsStateWithLifecycle()
    val playingId by SpeakerCallRecorder.playingId.collectAsStateWithLifecycle()
    val isPlaybackPaused by SpeakerCallRecorder.isPlaybackPaused.collectAsStateWithLifecycle()
    val playbackDurationMs by SpeakerCallRecorder.playbackDurationMs.collectAsStateWithLifecycle()
    val playbackSpeed by SpeakerCallRecorder.playbackSpeed.collectAsStateWithLifecycle()
    val activeSource by SpeakerCallRecorder.activeSourceLabel.collectAsStateWithLifecycle()
    val activeFormat by SpeakerCallRecorder.activeFormatLabel.collectAsStateWithLifecycle()
    val lastError by SpeakerCallRecorder.lastError.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var activeTab by remember { mutableStateOf(RecordingsTab.LIBRARY) }
    var hasMicPerm by remember { mutableStateOf(SpeakerCallRecorder.hasRecordPermission(context)) }
    var recordings by remember { mutableStateOf<List<CallRecordingItem>>(emptyList()) }
    var elapsedSec by remember { mutableLongStateOf(0L) }
    var waveform by remember { mutableStateOf(List(24) { 0.08f }) }
    var searchQuery by remember { mutableStateOf("") }
    var dateFilter by remember { mutableStateOf("ALL") }
    var formatFilter by remember { mutableStateOf("ALL") }
    var starredOnly by remember { mutableStateOf(false) }
    var sortOrder by remember { mutableStateOf(RecordingSortOrder.NEWEST) }
    var playbackPosMs by remember { mutableLongStateOf(0L) }
    var resumeTick by remember { mutableIntStateOf(0) }
    var refreshJob by remember { mutableStateOf<Job?>(null) }

    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectionMode by remember { mutableStateOf(false) }
    var pendingDeleteItems by remember { mutableStateOf<List<CallRecordingItem>?>(null) }
    var editingMetaItem by remember { mutableStateOf<CallRecordingItem?>(null) }
    var detailsItem by remember { mutableStateOf<CallRecordingItem?>(null) }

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

    fun startManualRecording() {
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                SpeakerCallRecorder.startRecording(
                    context = context,
                    label = "تسجيل",
                    preferredSource = settings.callRecordingSource,
                    targetFolderUri = settings.recordingsFolderUri,
                    preferredFormat = settings.callRecordingFormat,
                    preferredQuality = settings.callRecordingQuality,
                    preferredChannels = settings.callRecordingChannels,
                    filenamePattern = settings.recordingFilenamePattern,
                    direction = "MANUAL",
                )
            }
            if (!ok) onShowMessage(SpeakerCallRecorder.lastError.value.ifBlank { "تعذر بدء التسجيل الصوتي" })
        }
    }

    val availableFormats = remember(recordings) {
        recordings.map { CallRecordingPolicy.formatBadgeForExtension(it.extension) }.distinct().sorted()
    }
    val filteredRecordings = remember(recordings, searchQuery, dateFilter, formatFilter, starredOnly, sortOrder) {
        SpeakerCallRecorder.filterRecordings(recordings, searchQuery, dateFilter, formatFilter = formatFilter, starredOnly = starredOnly, sortOrder = sortOrder)
    }
    val totalDurationSec = remember(recordings) { recordings.sumOf { it.durationSec } }
    val totalSizeKb = remember(recordings) { recordings.sumOf { it.sizeKb } }
    val starredCount = remember(recordings) { recordings.count { it.isStarred } }

    LaunchedEffect(settings.recordingsFolderUri, settings.recordingsRetentionDays) { refreshList() }
    LaunchedEffect(playingId, isPlaybackPaused) {
        if (playingId == null) playbackPosMs = 0L
        else while (playingId != null) {
            playbackPosMs = SpeakerCallRecorder.currentPlaybackPositionMs().toLong()
            delay(if (isPlaybackPaused) 400L else 180L)
        }
    }
    LaunchedEffect(isRecording, isRecordingPaused, startedAt) {
        if (!isRecording) {
            elapsedSec = 0L
            waveform = List(24) { 0.08f }
            return@LaunchedEffect
        }
        while (isRecording) {
            elapsedSec = SpeakerCallRecorder.currentRecordingElapsedSec()
            waveform = waveform.drop(1) + SpeakerCallRecorder.pollLiveAmplitude()
            delay(110L)
        }
    }
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                hasMicPerm = SpeakerCallRecorder.hasRecordPermission(context)
                resumeTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(obs)
            refreshJob?.cancel()
            val changingConfig = (context as? Activity)?.isChangingConfigurations == true
            if (!changingConfig) SpeakerCallRecorder.stopPlayback()
        }
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            if (SafFolderHelper.takePersistableFolderPermission(context, uri)) {
                onUpdateSettings { it.copy(recordingsFolderUri = uri.toString()) }
                onShowMessage("تم اختيار مجلد حفظ التسجيلات")
            } else onShowMessage("تعذر حفظ صلاحية الوصول لهذا المجلد")
        }
    }
    var startAfterPerm by remember { mutableStateOf(false) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasMicPerm = granted
        if (granted && startAfterPerm) { startAfterPerm = false; startManualRecording() }
        else {
            startAfterPerm = false
            onShowMessage(if (!granted) "يلزم منح صلاحية الميكروفون للتسجيل" else "تم منح صلاحية الميكروفون بنجاح")
        }
    }

    val folderLabel = remember(settings.recordingsFolderUri) { SafFolderHelper.folderDisplayName(settings.recordingsFolderUri) }
    val hasValidFolder = remember(settings.recordingsFolderUri, resumeTick) {
        settings.recordingsFolderUri.isNotBlank() && SafFolderHelper.hasPersistedPermission(context, settings.recordingsFolderUri)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SettingsPageHeader(
                title = stringResource(R.string.recordings_screen_title),
                subtitle = "مسجّل احترافي متعدد الصيغ والجودات مع قواعد ذكية لتسجيل جهات محددة أو استثنائها.",
                showBack = true,
                onBack = onBack,
            )
        }
        item {
            CallRecordingStudioCard(
                isRecording = isRecording,
                isRecordingPaused = isRecordingPaused,
                elapsedSec = elapsedSec,
                waveform = waveform,
                activeSource = activeSource,
                activeFormat = activeFormat,
                lastError = lastError,
                hasMicPerm = hasMicPerm,
                chosenFormat = remember(settings.callRecordingFormat) { RecordingFormat.fromKey(settings.callRecordingFormat) },
                chosenQuality = remember(settings.callRecordingQuality) { RecordingQuality.fromKey(settings.callRecordingQuality) },
                activeMode = remember(settings.autoCallRecordMode) { AutoRecordMode.fromKey(settings.autoCallRecordMode) },
                totalCount = recordings.size,
                totalDurationSec = totalDurationSec,
                totalSizeKb = totalSizeKb,
                starredCount = starredCount,
                onModeBadgeClick = { activeTab = RecordingsTab.RULES },
                onDismissError = { SpeakerCallRecorder.clearLastError() },
                onGrantMicPermission = {
                    startAfterPerm = false
                    runCatching { permLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                        .onFailure { onShowMessage("تعذر طلب صلاحية الميكروفون") }
                },
                onTogglePauseRecording = {
                    if (!SpeakerCallRecorder.togglePauseRecording()) onShowMessage("الإيقاف المؤقت غير مدعوم على هذا الإصدار")
                },
                onToggleStartStop = {
                    if (isRecording) {
                        scope.launch {
                            val saved = withContext(Dispatchers.IO) { SpeakerCallRecorder.stopRecording(context) }
                            refreshList()
                            onShowMessage(
                                when {
                                    saved == null -> SpeakerCallRecorder.lastError.value.ifBlank { "تم إيقاف التسجيل" }
                                    saved.savedToExternalFolder -> "تم الحفظ في المجلد المختار (${saved.extension.uppercase(Locale.US)})"
                                    else -> "تم الحفظ في مجلد التطبيق (${saved.extension.uppercase(Locale.US)})"
                                },
                            )
                        }
                    } else if (SpeakerCallRecorder.hasRecordPermission(context)) {
                        hasMicPerm = true
                        startManualRecording()
                    } else {
                        startAfterPerm = true
                        runCatching { permLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                            .onFailure { onShowMessage("تعذر طلب صلاحية الميكروفون") }
                    }
                },
            )
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RecordingsTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Surface(
                        onClick = { activeTab = tab; if (tab != RecordingsTab.LIBRARY) { selectionMode = false; selectedIds = emptySet() } },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) settingsAccent() else MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("recordings_tab_${tab.name}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(tab.icon, contentDescription = null, tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tab.labelAr, style = MaterialTheme.typography.labelMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        when (activeTab) {
            RecordingsTab.LIBRARY -> {
                if (selectionMode) {
                    item {
                        RecordingsSelectionBar(
                            selectedCount = selectedIds.size,
                            totalCount = filteredRecordings.size,
                            onSelectAll = { selectedIds = filteredRecordings.map { it.id }.toSet() },
                            onShareSelected = {
                                val chosen = recordings.filter { it.id in selectedIds }
                                if (!SpeakerCallRecorder.shareRecordings(context, chosen)) onShowMessage("تعذر مشاركة الملفات المحددة")
                            },
                            onDeleteSelected = { pendingDeleteItems = recordings.filter { it.id in selectedIds } },
                            onCancel = { selectionMode = false; selectedIds = emptySet() },
                        )
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("التسجيلات المحفوظة (${filteredRecordings.size}/${recordings.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { refreshList(); onShowMessage("تم تحديث قائمة التسجيلات") }, modifier = Modifier.testTag("recordings_refresh_btn")) {
                                Icon(Icons.Default.Refresh, contentDescription = "تحديث التسجيلات", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                            }
                            if (filteredRecordings.isNotEmpty() && !selectionMode) {
                                TextButton(onClick = { selectionMode = true }) {
                                    Icon(Icons.Default.SelectAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تحديد")
                                }
                            }
                        }
                    }
                }
                if (recordings.isNotEmpty()) {
                    item {
                        CallRecordingsSearchAndFilter(
                            query = searchQuery, onQueryChange = { searchQuery = it },
                            dateFilter = dateFilter, onDateFilterChange = { dateFilter = it },
                            formatFilter = formatFilter, onFormatFilterChange = { formatFilter = it },
                            availableFormats = availableFormats,
                            starredOnly = starredOnly, onStarredOnlyChange = { starredOnly = it },
                            sortOrder = sortOrder, onSortOrderChange = { sortOrder = it },
                        )
                    }
                }
                if (filteredRecordings.isEmpty()) {
                    item {
                        SettingsGroupedCard {
                            Column(modifier = Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.AudioFile, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(34.dp))
                                Text(
                                    text = if (recordings.isEmpty()) "لا توجد تسجيلات بعد. اضغط «بدء تسجيل الآن» أو فعّل قواعد التسجيل التلقائي." else "لا توجد تسجيلات مطابقة للبحث أو التصفية المحددة.",
                                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    item {
                        CallRecordingsLibraryCard(
                            recordings = filteredRecordings,
                            playingId = playingId,
                            isPlaybackPaused = isPlaybackPaused,
                            playbackPosMs = playbackPosMs.toInt(),
                            playbackDurationMs = playbackDurationMs,
                            playbackSpeed = playbackSpeed,
                            selectedIds = selectedIds,
                            selectionMode = selectionMode,
                            onToggleSelect = { rec -> selectedIds = if (rec.id in selectedIds) selectedIds - rec.id else selectedIds + rec.id },
                            onEnterSelection = { rec -> selectionMode = true; selectedIds = selectedIds + rec.id },
                            onTogglePlay = { rec -> if (!SpeakerCallRecorder.togglePlayback(context, rec)) onShowMessage("تعذر تشغيل هذا التسجيل") },
                            onTogglePause = { SpeakerCallRecorder.pauseOrResumePlayback() },
                            onStopPlayback = { SpeakerCallRecorder.stopPlayback() },
                            onSkipBy = { delta -> playbackPosMs = SpeakerCallRecorder.skipByMs(delta).toLong() },
                            onSeek = { ms -> SpeakerCallRecorder.seekTo(ms); playbackPosMs = ms.toLong() },
                            onSpeedChange = { sp -> SpeakerCallRecorder.setPlaybackSpeed(sp) },
                            onToggleStar = { rec ->
                                scope.launch {
                                    val starred = withContext(Dispatchers.IO) { SpeakerCallRecorder.toggleStarred(context, rec) }
                                    refreshList()
                                    onShowMessage(if (starred) "تم تمييز التسجيل وحمايته من الحذف التلقائي" else "تم إلغاء تمييز التسجيل")
                                }
                            },
                            onEditMeta = { editingMetaItem = it },
                            onShowDetails = { detailsItem = it },
                            onShare = { rec -> if (!SpeakerCallRecorder.shareRecording(context, rec)) onShowMessage("تعذر مشاركة التسجيل") },
                            onRequestDelete = { rec -> pendingDeleteItems = listOf(rec) },
                        )
                    }
                }
            }
            RecordingsTab.RULES -> item {
                AutoCallRecordRulesCard(settings = settings, allContacts = allContacts, onUpdateSettings = onUpdateSettings, onShowMessage = onShowMessage)
            }
            RecordingsTab.AUDIO -> item {
                CallRecordingAudioSettingsSection(
                    settings = settings, folderLabel = folderLabel, hasValidFolder = hasValidFolder,
                    onUpdateSettings = onUpdateSettings,
                    onPickFolder = { runCatching { folderPicker.launch(null) }.onFailure { onShowMessage("لا يوجد متصفح ملفات متاح") } },
                    onResetFolder = { onUpdateSettings { it.copy(recordingsFolderUri = "") }; onShowMessage("تم الإرجاع للمجلد الافتراضي داخل التطبيق") },
                    onShowMessage = onShowMessage,
                )
            }
        }
    }

    pendingDeleteItems?.let { toDelete ->
        ConfirmDeleteRecordingDialog(
            items = toDelete, onDismiss = { pendingDeleteItems = null },
            onConfirm = {
                pendingDeleteItems = null
                scope.launch {
                    val count = withContext(Dispatchers.IO) { SpeakerCallRecorder.deleteRecordings(context, toDelete) }
                    selectionMode = false; selectedIds = emptySet(); refreshList()
                    onShowMessage(if (count > 0) "تم حذف $count تسجيل" else "تعذر حذف التسجيل")
                }
            },
        )
    }
    editingMetaItem?.let { item ->
        EditRecordingMetaDialog(
            item = item, onDismiss = { editingMetaItem = null },
            onSave = { title, note ->
                editingMetaItem = null
                scope.launch {
                    withContext(Dispatchers.IO) { SpeakerCallRecorder.updateTitleAndNote(context, item, title, note) }
                    refreshList(); onShowMessage("تم حفظ الاسم والملاحظة")
                }
            },
        )
    }
    detailsItem?.let { item -> RecordingDetailsDialog(item = item, onDismiss = { detailsItem = null }) }
}
