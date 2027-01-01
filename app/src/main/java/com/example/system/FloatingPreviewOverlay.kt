package com.example.system

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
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
import com.example.ui.screens.settings.VivoCallPreviewMode
import com.example.ui.screens.settings.VivoV25eInteractivePhone
import com.example.ui.screens.settings.computeVivoOverlayMinScale
import com.example.ui.screens.settings.previewDragFromAnywhere
import com.example.ui.theme.AlHatefTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.roundToInt

enum class FloatingPreviewMode(val labelAr: String) {
    KEYPAD("أرقام"),
    INCALL("مكالمة"),
    CONTACTS("أسماء"),
}

internal const val MIN_PREVIEW_SCALE = 0.53f
internal const val MAX_PREVIEW_SCALE = 1.45f
private const val DEFAULT_PREVIEW_SCALE = 0.62f
private const val NON_FINITE_SCALE_FALLBACK = 0.92f

internal fun clampPreviewScale(scale: Float): Float =
    if (scale.isFinite()) scale.coerceIn(MIN_PREVIEW_SCALE, MAX_PREVIEW_SCALE) else NON_FINITE_SCALE_FALLBACK

private fun minOverlayScaleFor(context: Context): Float {
    val dm = context.resources.displayMetrics
    val w = (dm.widthPixels / dm.density.coerceAtLeast(1f)).coerceIn(300f, 520f)
    val h = (dm.heightPixels / dm.density.coerceAtLeast(1f)).coerceIn(560f, 1100f)
    return computeVivoOverlayMinScale(w, h, DEFAULT_PREVIEW_SCALE, MIN_PREVIEW_SCALE, MAX_PREVIEW_SCALE)
}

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
        val statusResId = appCtx.resources.getIdentifier("status_bar_height", "dimen", "android")
        val statusBarPx = if (statusResId > 0) appCtx.resources.getDimensionPixelSize(statusResId) else (28f * density).roundToInt()
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            // Anchor cleanly at physical top-left below the status bar so center content stays clear.
            gravity = Gravity.TOP or Gravity.LEFT
            x = (10f * density).roundToInt()
            y = statusBarPx + (8f * density).roundToInt()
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
                                scaleFlow.value = clampPreviewScale(scaleFlow.value * factor).coerceAtLeast(minOverlayScaleFor(appCtx))
                                clampAndUpdateLayout(appCtx)
                            },
                            onSetScale = { target ->
                                scaleFlow.value = clampPreviewScale(target).coerceAtLeast(minOverlayScaleFor(appCtx))
                                clampAndUpdateLayout(appCtx)
                            },
                            onDragBy = { dx, dy -> moveBy(appCtx, dx, dy) },
                            onSelectAnswerStyle = { style ->
                                settingsFlow.value = settingsFlow.value.copy(answerStyle = style, answerStyleConfirmed = true)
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
        val viewW = view.width.takeIf { it > 0 } ?: (200f * dm.density).roundToInt()
        val viewH = view.height.takeIf { it > 0 } ?: (320f * dm.density).roundToInt()
        val maxX = (dm.widthPixels - (viewW * 0.25f).roundToInt()).coerceAtLeast(0)
        val minX = -(viewW * 0.65f).roundToInt()
        val maxY = (dm.heightPixels - (viewH * 0.22f).roundToInt()).coerceAtLeast(0)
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
    onSetScale: (Float) -> Unit,
    onDragBy: (Float, Float) -> Unit,
    onSelectAnswerStyle: (com.example.data.model.AnswerStyle) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val dm = context.resources.displayMetrics
    val realWidthDp: Dp = (dm.widthPixels / dm.density.coerceAtLeast(1f)).coerceIn(300f, 520f).dp
    val realHeightDp: Dp = (dm.heightPixels / dm.density.coerceAtLeast(1f)).coerceIn(560f, 1100f).dp
    val baseRenderScale = (realWidthDp.value * 0.56f) / VIVO_BASE_SCREEN_W_DP.value
    var isPinching by remember { mutableStateOf(false) }
    // Commit layout scale after pinch completes so WindowManager bounds fit without clipping during zoom.
    var committedScale by remember { mutableFloatStateOf(scale) }

    LaunchedEffect(scale, isPinching) {
        if (!isPinching) {
            kotlinx.coroutines.delay(240L)
            committedScale = scale
        }
    }

    val smoothScale by animateFloatAsState(
        targetValue = scale,
        animationSpec = if (isPinching) snap() else spring(dampingRatio = 0.90f, stiffness = Spring.StiffnessMediumLow),
        label = "floating_overlay_scale",
    )
    val minOverlayScale = minOverlayScaleFor(context)
    val committedClamped = committedScale.coerceAtLeast(minOverlayScale)
    val effectiveRenderScale = (baseRenderScale * (committedClamped / DEFAULT_PREVIEW_SCALE)).coerceIn(0.55f, 1.50f)
    val layerFactor = (smoothScale.coerceAtLeast(minOverlayScale) / committedClamped.coerceAtLeast(0.3f)).coerceIn(0.55f, 1.85f)

    Box(
        modifier = Modifier
            .wrapContentSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var zooming = false
                    do {
                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.size >= 2) {
                            if (!zooming) {
                                zooming = true
                                isPinching = true
                            }
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            if (zoom.isFinite() && abs(zoom - 1f) > 0.002f) onZoomBy(zoom)
                            if (pan.x != 0f || pan.y != 0f) onDragBy(pan.x, pan.y)
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (pressed.isNotEmpty())
                    if (zooming) isPinching = false
                }
            }
            .semantics { contentDescription = "معاينة الهاتف العائمة التفاعلية — اسحب من أي مكان للتحريك أو انقر مرتين لتغيير الحجم" },
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(top = 6.dp, end = 14.dp, start = 6.dp, bottom = 8.dp),
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .pointerInput(scale) {
                        detectTapGestures(
                            onDoubleTap = {
                                val next = if (scale > 0.80f) DEFAULT_PREVIEW_SCALE else 0.98f
                                onSetScale(next)
                            },
                        )
                    }
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onDragBy(dragAmount.x, dragAmount.y)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xCC1F1F23),
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.28f)),
                ) {
                    Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                        Box(
                            modifier = Modifier
                                .width(34.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.88f)),
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = layerFactor
                        scaleY = layerFactor
                        transformOrigin = TransformOrigin(0.5f, 0f)
                    }
                    .previewDragFromAnywhere(
                        useScreenCoordinates = true,
                        onDragDelta = onDragBy,
                    ),
            ) {
                VivoV25eInteractivePhone(
                    settings = settings,
                    initialTab = when (mode) {
                        FloatingPreviewMode.CONTACTS -> 3
                        else -> 2
                    },
                    initialCallMode = if (mode == FloatingPreviewMode.INCALL) VivoCallPreviewMode.INCOMING else null,
                    scale = effectiveRenderScale,
                    interactive = true,
                    showLabel = false,
                    onSelectAnswerStyle = onSelectAnswerStyle,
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
