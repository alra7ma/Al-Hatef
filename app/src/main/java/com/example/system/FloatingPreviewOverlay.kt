package com.example.system

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import androidx.core.net.toUri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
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
import com.example.ui.screens.settings.VIVO_BASE_SCREEN_W_DP
import com.example.ui.screens.settings.VivoV25eContactsPreview
import com.example.ui.screens.settings.VivoV25eIncomingCallPreview
import com.example.ui.screens.settings.VivoV25eKeypadPreview
import com.example.ui.theme.AlHatefTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

enum class FloatingPreviewMode(val labelAr: String) {
    KEYPAD("أرقام"),
    INCALL("مكالمة"),
    CONTACTS("أسماء"),
}

internal const val MIN_PREVIEW_SCALE = 0.55f
internal const val MAX_PREVIEW_SCALE = 1.55f
private const val DEFAULT_PREVIEW_SCALE = 0.92f

internal fun clampPreviewScale(scale: Float): Float =
    if (scale.isFinite()) scale.coerceIn(MIN_PREVIEW_SCALE, MAX_PREVIEW_SCALE) else DEFAULT_PREVIEW_SCALE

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

    private val settingsFlow = MutableStateFlow(AppSettings())
    private val scaleFlow = MutableStateFlow(DEFAULT_PREVIEW_SCALE)

    private var windowManager: WindowManager? = null
    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var owner: SafeOverlayOwner? = null
    private var onCloseCallback: (() -> Unit)? = null
    private var onAnswerStyleCallback: ((com.example.data.model.AnswerStyle) -> Unit)? = null
    @Volatile private var showGeneration: Long = 0L

    fun canDrawOverlays(context: Context): Boolean =
        Settings.canDrawOverlays(context)

    fun createOverlayPermissionIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            "package:${context.packageName}".toUri(),
        )

    fun show(
        context: Context,
        mode: FloatingPreviewMode,
        settings: AppSettings,
        onAnswerStyleChanged: ((com.example.data.model.AnswerStyle) -> Unit)? = null,
        onClose: () -> Unit = {},
    ): Boolean {
        val appCtx = context.applicationContext
        if (!canDrawOverlays(appCtx)) return false
        val gen = ++showGeneration
        runOnMain {
            if (gen != showGeneration) return@runOnMain
            _activeMode.value = mode
            settingsFlow.value = settings
            onAnswerStyleCallback = onAnswerStyleChanged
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

    fun updateRealData(logs: List<com.example.data.model.CallLogEntry>, contacts: List<com.example.data.model.ContactEntry>) {
        FloatingPreviewData.update(logs, contacts)
    }

    fun hide() {
        showGeneration++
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
        val density = appCtx.resources.displayMetrics.density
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
            x = (24f * density).roundToInt()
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
                val scale by scaleFlow.collectAsState()
                AlHatefTheme(
                    themeMode = settings.themeMode,
                    fontScale = settings.fontScale,
                    highContrast = settings.highContrast,
                    elderlyMode = settings.elderlyMode,
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        FloatingPhonePreview(
                            settings = settings,
                            mode = mode,
                            scale = scale,
                            onZoomBy = { factor ->
                                scaleFlow.value = clampPreviewScale(scaleFlow.value * factor)
                                clampAndUpdateLayout(appCtx)
                            },
                            onDragBy = { dx, dy -> moveBy(appCtx, dx, dy) },
                            onSelectAnswerStyle = { style ->
                                settingsFlow.value = settingsFlow.value.copy(answerStyle = style)
                                onAnswerStyleCallback?.invoke(style)
                            },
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
        onAnswerStyleCallback = null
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
        val viewW = view.width.takeIf { it > 0 } ?: (240f * dm.density).roundToInt()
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
private fun FloatingPhonePreview(
    settings: AppSettings,
    mode: FloatingPreviewMode,
    scale: Float,
    onZoomBy: (Float) -> Unit,
    onDragBy: (Float, Float) -> Unit,
    onSelectAnswerStyle: (com.example.data.model.AnswerStyle) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val dm = context.resources.displayMetrics
    val realWidthDp: Dp = (dm.widthPixels / dm.density.coerceAtLeast(1f)).coerceIn(300f, 520f).dp
    val realHeightDp: Dp = (dm.heightPixels / dm.density.coerceAtLeast(1f)).coerceIn(560f, 1100f).dp
    // Scale proportionally to the real device screen so the floating replica shares its exact dimensions & aspect ratio.
    val matchedBaseScale = (realWidthDp.value * 0.68f) / VIVO_BASE_SCREEN_W_DP.value
    val effectiveScale = (matchedBaseScale * (scale / DEFAULT_PREVIEW_SCALE)).coerceIn(0.60f, 1.55f)

    // Only the realistic phone mockup + a single floating close (X) button.
    // Dragging and pinch-to-zoom work directly with fingers on the phone frame.
    Box(
        modifier = Modifier
            .wrapContentSize()
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    if (pan.x != 0f || pan.y != 0f) onDragBy(pan.x, pan.y)
                    if (zoom != 1f) onZoomBy(zoom)
                }
            }
            .semantics { contentDescription = "معاينة الهاتف العائمة — اسحب للتحريك واقرص بإصبعين للتكبير والتصغير" },
    ) {
        Box(modifier = Modifier.padding(top = 12.dp, end = 12.dp, start = 4.dp, bottom = 6.dp)) {
            when (mode) {
                FloatingPreviewMode.KEYPAD -> VivoV25eKeypadPreview(
                    settings = settings,
                    scale = effectiveScale,
                    interactive = true,
                    showLabel = false,
                    viewportWidthDp = realWidthDp,
                    viewportHeightDp = realHeightDp,
                )
                FloatingPreviewMode.INCALL -> VivoV25eIncomingCallPreview(
                    settings = settings,
                    scale = effectiveScale,
                    interactive = true,
                    showLabel = false,
                    onSelectAnswerStyle = onSelectAnswerStyle,
                    viewportWidthDp = realWidthDp,
                    viewportHeightDp = realHeightDp,
                )
                FloatingPreviewMode.CONTACTS -> VivoV25eContactsPreview(
                    settings = settings,
                    scale = effectiveScale,
                    showLabel = false,
                    viewportWidthDp = realWidthDp,
                    viewportHeightDp = realHeightDp,
                )
            }
        }
        Surface(
            onClick = onClose,
            shape = CircleShape,
            color = Color.Transparent,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(48.dp)
                .semantics { contentDescription = "إغلاق المعاينة" },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xE61F1F23),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(28.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
