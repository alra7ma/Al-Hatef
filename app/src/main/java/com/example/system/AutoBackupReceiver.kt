package com.example.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.AlHatefApp
import com.example.util.JsonBackupFullExtras
import com.example.util.SafFolderHelper
import com.example.util.suspendRunCatching
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupWriteResult(
    val fileName: String,
    val savedToExternalFolder: Boolean,
)

object AutoBackupScheduler {
    const val ACTION_AUTO_BACKUP = "com.example.ACTION_AUTO_BACKUP"
    private const val REQUEST_CODE = 8801

    fun schedule(context: Context, intervalDays: Int) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = buildPendingIntent(context)
        am.cancel(pi)
        if (intervalDays <= 0) return
        val intervalMs = intervalDays.toLong() * 24L * 60L * 60L * 1000L
        val triggerAt = System.currentTimeMillis() + intervalMs
        runCatching {
            am.setInexactRepeating(AlarmManager.RTC_WAKEUP, triggerAt, intervalMs, pi)
        }
    }

    private fun buildPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, AutoBackupReceiver::class.java).apply {
            action = ACTION_AUTO_BACKUP
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

object AutoBackupRunner {
    private const val BACKUPS_DIR = "backups"
    private const val MAX_INTERNAL_BACKUPS = 5

    suspend fun runNow(context: Context): Result<BackupWriteResult> = withContext(Dispatchers.IO) {
        suspendRunCatching {
            val app = context.applicationContext as AlHatefApp
            val settings = app.preferences.current()
            val contacts = app.repository.loadSystemContacts()
            val callLogs = app.repository.loadSystemCallLogs()
            val json = JsonBackupFullExtras.exportCompleteBackup(
                dao = app.database.dao(),
                prefs = app.preferences,
                contacts = contacts,
                callLogs = callLogs,
                includePinHashes = false,
            )
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val fileName = "alhatef_auto_backup_$stamp.json"
            val result = writeBackupFile(app, settings.backupsFolderUri, fileName, json)
            app.preferences.update { it.copy(lastAutoBackupMs = System.currentTimeMillis()) }
            result
        }
    }

    fun writeBackupFile(
        context: Context,
        folderUri: String,
        fileName: String,
        jsonContent: String,
    ): BackupWriteResult {
        if (folderUri.isNotBlank()) {
            val saved = SafFolderHelper.saveTextToFolder(
                context = context,
                treeUriString = folderUri,
                fileName = fileName,
                mimeType = "application/json",
                content = jsonContent,
            )
            if (saved != null) {
                return BackupWriteResult(fileName = fileName, savedToExternalFolder = true)
            }
        }
        val dir = File(context.filesDir, BACKUPS_DIR).apply { if (!exists()) mkdirs() }
        val target = File(dir, fileName)
        target.writeText(jsonContent, Charsets.UTF_8)
        pruneOldInternalBackups(dir)
        return BackupWriteResult(fileName = fileName, savedToExternalFolder = false)
    }

    private fun pruneOldInternalBackups(dir: File) {
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".json", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?: return
        files.drop(MAX_INTERNAL_BACKUPS).forEach { runCatching { it.delete() } }
    }
}

class AutoBackupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        withTimeoutOrNull(8_500L) {
                            val app = appCtx as? AlHatefApp ?: return@withTimeoutOrNull
                            AutoBackupScheduler.schedule(appCtx, app.preferences.current().autoBackupIntervalDays)
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }
            AutoBackupScheduler.ACTION_AUTO_BACKUP -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        withTimeoutOrNull(8_500L) {
                            AutoBackupRunner.runNow(appCtx)
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }
}
