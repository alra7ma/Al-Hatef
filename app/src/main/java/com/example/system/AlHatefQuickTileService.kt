package com.example.system

import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.AlHatefApp
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AlHatefQuickTileService : TileService() {

    private var tileScope: CoroutineScope? = null

    override fun onStartListening() {
        super.onStartListening()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO).also { tileScope = it }
        scope.launch {
            val app = application as? AlHatefApp ?: return@launch
            val enabled = runCatching { app.preferences.current().announceCallerEnabled }.getOrNull() ?: return@launch
            withContext(Dispatchers.Main) { applyTileState(enabled) }
        }
    }

    override fun onClick() {
        super.onClick()
        val scope = tileScope ?: CoroutineScope(SupervisorJob() + Dispatchers.IO).also { tileScope = it }
        scope.launch {
            val app = application as? AlHatefApp ?: return@launch
            var nextEnabled: Boolean? = null
            val ok = runCatching {
                app.preferences.update { cur ->
                    val next = !cur.announceCallerEnabled
                    nextEnabled = next
                    cur.copy(announceCallerEnabled = next)
                }
            }.isSuccess
            val updated = nextEnabled
            if (ok && updated != null) {
                withContext(Dispatchers.Main) { applyTileState(updated) }
            }
        }
    }

    override fun onStopListening() {
        tileScope?.cancel()
        tileScope = null
        super.onStopListening()
    }

    override fun onDestroy() {
        tileScope?.cancel()
        tileScope = null
        super.onDestroy()
    }

    private fun applyTileState(enabled: Boolean) {
        val tile = qsTile ?: return
        tile.state = if (enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.quick_tile_announce_label)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = getString(
                if (enabled) R.string.quick_tile_announce_on else R.string.quick_tile_announce_off,
            )
        }
        tile.updateTile()
    }
}
