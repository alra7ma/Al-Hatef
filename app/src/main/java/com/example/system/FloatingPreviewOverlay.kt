package com.example.system

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.data.model.AppSettings
import com.example.ui.screens.settings.LiveInCallPreview
import com.example.ui.screens.settings.LiveKeypadPreview
import com.example.ui.screens.settings.LiveT9SearchPreview
import com.example.ui.theme.AlHatefTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

enum class FloatingPreviewMode(val labelAr: String) {
    KEYPAD("أرقام"),
    T9("T9"),
    INCALL("مكالمة"),
}

internal const val MIN_PREVIEW_SCALE = 0.55f
internal const val MAX_PREVIEW_SCALE = 1.55f
private const val DEFAULT_PREVIEW_SCALE = 0.92f
private const val SCALE_STEP = 0.14f

internal fun clampPreviewScale(scale: Float): Float =
    scale.coerceIn(MIN_PREVIEW_SCALE, MAX_PREVIEW_SCALE)

private class SafeOverlayOwner : androidx.lifecycle.LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    fun attach() {
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
    }

    fun destroy() {
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        store.clear()
    }
}

object FloatingPreviewOverlay {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val _isShowing = MutableStateFlow(false)
    val isShowing: StateFlow<Boolean> = _isShowing.asStateFlow()

    private val _activeMode = MutableStateFlow(FloatingPreviewMode.KEYPAD)
    val activeMode: StateFlow<FloatingPreviewMode> = _activeMode.asStateFlow()

    private val availableModesFlow = MutableStateFlow<List<FloatingPreviewMode>>(FloatingPreviewMode.entries)
    private val settingsFlow = MutableStateFlow(AppSettings())
    private val scaleFlow = MutableStateFlow(DEFAULT_PREVIEW_SCALE)

    private var windowManager: WindowManager? = null
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var owner: SafeOverlayOwner? = null
    private var onCloseCallback: (() -> Unit)? = null

    fun canDrawOverlays(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)

    fun createOverlayPermissionIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        )

    fun show(
        context: Context,
        mode: FloatingPreviewMode,
        settings: AppSettings,
        availableModes: List<FloatingPreviewMode> = listOf(mode),
        onClose: () -> Unit = {},
    ): Boolean {
        val appCtx = context.applicationContext
        if (!canDrawOverlays(appCtx)) return false
        runOnMain {
            _activeMode.value = mode
            availableModesFlow.value = availableModes.ifEmpty { listOf(mode) }
            settingsFlow.value = settings
            onCloseCallback = onClose
            if (overlayView != null) {
                clampAndUpdateLayout(appCtx)
                return@runOnMain
            }
            attachOverlay(appCtx)
        }
        return true
    }

    fun updateSettings(settings: AppSettings) {
        settingsFlow.value = settings
    }

    fun updateMode(mode: FloatingPreviewMode) {
        _activeMode.value = mode
    }

    fun adjustScale(delta: Float) {
        scaleFlow.value = clampPreviewScale(scaleFlow.value + delta)
        overlayView?.let { view ->
            clampAndUpdateLayout(view.context)
        }
    }

    fun hide() {
        runOnMain {
            detachOverlay()
        }
    }

    private fun dismissByUser() {
        val callback = onCloseCallback
        detachOverlay()
        callback?.invoke()
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post(block)
    }

    @SuppressLint("RtlHardcoded")
    private fun attachOverlay(appCtx: Context) {
        val wm = appCtx.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return
        val metrics = appCtx.resources.displayMetrics
        val density = metrics.density
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            // Use physical LEFT gravity so dragging right (+dx) and left (-dx) always matches finger motion even in RTL.
            gravity = Gravity.TOP or Gravity.LEFT
            x = (16f * density).roundToInt()
            y = (84f * density).roundToInt()
        }

        val safeOwner = SafeOverlayOwner().apply { attach() }
        val composeView = ComposeView(appCtx).apply {
            setViewTreeLifecycleOwner(safeOwner)
            setViewTreeViewModelStoreOwner(safeOwner)
            setViewTreeSavedStateRegistryOwner(safeOwner)
            setContent {
                val settings by settingsFlow.collectAsState()
                val mode by _activeMode.collectAsState()
                val modes by availableModesFlow.collectAsState()
                val scale by scaleFlow.collectAsState()
                AlHatefTheme(
                    themeMode = settings.themeMode,
                    fontScale = settings.fontScale,
                    highContrast = settings.highContrast,
                    elderlyMode = settings.elderlyMode,
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        FloatingPreviewCard(
                            settings = settings,
                            mode = mode,
                            availableModes = modes,
                            scale = scale,
                            onSelectMode = { _activeMode.value = it },
                            onZoomBy = { factor ->
                                scaleFlow.value = clampPreviewScale(scaleFlow.value * factor)
                                clampAndUpdateLayout(appCtx)
                            },
                            onAdjustScale = { delta -> adjustScale(delta) },
                            onDragBy = { dx, dy -> moveBy(appCtx, dx, dy) },
                            onClose = { dismissByUser() },
                        )
                    }
                }
            }
        }

        val added = runCatching {
            wm.addView(composeView, lp)
            true
        }.getOrDefault(false)

        if (added) {
            windowManager = wm
            overlayView = composeView
            layoutParams = lp
            owner = safeOwner
            _isShowing.value = true
        } else {
            safeOwner.destroy()
            _isShowing.value = false
        }
    }

    private fun detachOverlay() {
        val view = overlayView
        val wm = windowManager
        val safeOwner = owner
        overlayView = null
        windowManager = null
        layoutParams = null
        owner = null
        onCloseCallback = null
        _isShowing.value = false
        if (view != null && wm != null) {
            runCatching { wm.removeView(view) }
        }
        safeOwner?.destroy()
    }

    private fun moveBy(context: Context, dx: Float, dy: Float) {
        val lp = layoutParams ?: return
        val view = overlayView ?: return
        val wm = windowManager ?: return
        val dm = context.resources.displayMetrics
        val viewW = view.width.takeIf { it > 0 } ?: (250f * dm.density).roundToInt()
        val viewH = view.height.takeIf { it > 0 } ?: (340f * dm.density).roundToInt()
        val maxX = (dm.widthPixels - (viewW * 0.25f).roundToInt()).coerceAtLeast(0)
        val minX = -(viewW * 0.75f).roundToInt()
        val maxY = (dm.heightPixels - (viewH * 0.2f).roundToInt()).coerceAtLeast(0)
        lp.x = (lp.x + dx.roundToInt()).coerceIn(minX, maxX)
        lp.y = (lp.y + dy.roundToInt()).coerceIn(0, maxY)
        runCatching { wm.updateViewLayout(view, lp) }
    }

    private fun clampAndUpdateLayout(context: Context) {
        moveBy(context, 0f, 0f)
    }
}

@Composable
private fun FloatingPreviewCard(
    settings: AppSettings,
    mode: FloatingPreviewMode,
    availableModes: List<FloatingPreviewMode>,
    scale: Float,
    onSelectMode: (FloatingPreviewMode) -> Unit,
    onZoomBy: (Float) -> Unit,
    onAdjustScale: (Float) -> Unit,
    onDragBy: (Float, Float) -> Unit,
    onClose: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .wrapContentSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (pan.x != 0f || pan.y != 0f) onDragBy(pan.x, pan.y)
                    if (zoom != 1f) onZoomBy(zoom)
                }
            },
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        shadowElevation = 12.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onDragBy(dragAmount.x, dragAmount.y)
                        }
                    }
                    .semantics { contentDescription = "شريط سحب المعاينة العائمة" },
            ) {
                Icon(
                    imageVector = Icons.Default.DragIndicator,
                    contentDescription = "سحب المعاينة يميناً ويساراً",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                IconButton(
                    onClick = { onAdjustScale(-SCALE_STEP) },
                    enabled = scale > MIN_PREVIEW_SCALE + 0.01f,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "تصغير المعاينة", modifier = Modifier.size(18.dp))
                }
                Text(
                    text = "${(scale * 100).roundToInt()}%",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                IconButton(
                    onClick = { onAdjustScale(SCALE_STEP) },
                    enabled = scale < MAX_PREVIEW_SCALE - 0.01f,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(Icons.Default.Add, contentDescription = "تكبير المعاينة", modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(2.dp))
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "إغلاق المعاينة العائمة",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            if (availableModes.size > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    availableModes.forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = { onSelectMode(m) },
                            label = { Text(m.labelAr, fontSize = 11.sp) },
                        )
                    }
                }
            }

            Box(modifier = Modifier.padding(bottom = 4.dp)) {
                when (mode) {
                    FloatingPreviewMode.KEYPAD -> LiveKeypadPreview(settings = settings, scale = scale, showLabel = false)
                    FloatingPreviewMode.T9 -> LiveT9SearchPreview(settings = settings, scale = scale, showLabel = false)
                    FloatingPreviewMode.INCALL -> LiveInCallPreview(settings = settings, scale = scale, showLabel = false)
                }
            }
        }
    }
}
