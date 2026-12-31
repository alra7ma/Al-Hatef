package com.example.call

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.telecom.Call
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.AlHatefApp
import com.example.ui.theme.AlHatefTheme
import com.example.ui.theme.CallIncomingGreen
import com.example.ui.theme.CallMissedRed
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private class BubbleOverlayOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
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

object InCallBubbleOverlay {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var windowManager: WindowManager? = null
    private var bubbleView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var owner: BubbleOverlayOwner? = null

    fun show(context: Context) {
        val appCtx = context.applicationContext
        if (!Settings.canDrawOverlays(appCtx)) return
        if (!CallManager.state.value.hasCall) return
        runOnMain {
            if (bubbleView != null) return@runOnMain
            attachBubble(appCtx)
        }
    }

    fun hide() {
        runOnMain {
            detachBubble()
        }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post(block)
    }

    @SuppressLint("RtlHardcoded")
    private fun attachBubble(appCtx: Context) {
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
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            x = (16f * density).roundToInt()
            y = (160f * density).roundToInt()
        }

        val safeOwner = BubbleOverlayOwner().apply { attach() }
        val composeView = ComposeView(appCtx).apply {
            setViewTreeLifecycleOwner(safeOwner)
            setViewTreeViewModelStoreOwner(safeOwner)
            setViewTreeSavedStateRegistryOwner(safeOwner)
            setContent {
                val state by CallManager.state.collectAsState()
                val appSettings = (appCtx as? AlHatefApp)?.preferences?.settingsFlow?.collectAsState(initial = null)?.value
                LaunchedEffect(state.hasCall) {
                    if (!state.hasCall) hide()
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    AlHatefTheme(
                        themeMode = appSettings?.themeMode ?: com.example.data.model.AppThemeMode.SALMON_LIGHT,
                        highContrast = appSettings?.highContrast ?: false,
                        elderlyMode = appSettings?.elderlyMode ?: false,
                    ) {
                        val effectiveSwap = (appSettings?.answerSwapButtons ?: false) xor (appSettings?.answerHuaweiStyle ?: false)
                        FloatingCallBubbleContent(
                            state = state,
                            swapAnswerReject = effectiveSwap,
                            huaweiStyle = appSettings?.answerHuaweiStyle ?: false,
                            onDragBy = { dx, dy -> moveBy(appCtx, dx, dy) },
                            onReturnToCall = {
                                hide()
                                val intent = Intent(appCtx, InCallActivity::class.java).apply {
                                    addFlags(
                                        Intent.FLAG_ACTIVITY_NEW_TASK or
                                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
                                    )
                                }
                                runCatching { appCtx.startActivity(intent) }
                            },
                            onAnswerCall = { CallManager.answer() },
                            onToggleSpeaker = { CallManager.toggleSpeaker() },
                            onToggleMute = { CallManager.toggleMute() },
                            onEndCall = {
                                CallManager.rejectOrHangup()
                                hide()
                            },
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
            bubbleView = composeView
            layoutParams = lp
            owner = safeOwner
        } else {
            safeOwner.destroy()
        }
    }

    private fun detachBubble() {
        val view = bubbleView
        val wm = windowManager
        val safeOwner = owner
        bubbleView = null
        windowManager = null
        layoutParams = null
        owner = null
        if (view != null && wm != null) {
            runCatching { wm.removeView(view) }
        }
        safeOwner?.destroy()
    }

    private fun moveBy(context: Context, dx: Float, dy: Float) {
        val lp = layoutParams ?: return
        val view = bubbleView ?: return
        val wm = windowManager ?: return
        val dm = context.resources.displayMetrics
        val viewW = view.width.takeIf { it > 0 } ?: (72f * dm.density).roundToInt()
        val viewH = view.height.takeIf { it > 0 } ?: (72f * dm.density).roundToInt()
        var minX = 0
        var minY = 0
        var maxX = (dm.widthPixels - viewW).coerceAtLeast(0)
        var maxY = (dm.heightPixels - viewH).coerceAtLeast(0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val metrics = wm.currentWindowMetrics
                val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
                    android.view.WindowInsets.Type.systemBars() or android.view.WindowInsets.Type.displayCutout(),
                )
                minX = insets.left
                minY = insets.top
                maxX = (metrics.bounds.width() - insets.right - viewW).coerceAtLeast(minX)
                maxY = (metrics.bounds.height() - insets.bottom - viewH).coerceAtLeast(minY)
            }
        }
        lp.x = (lp.x + dx.roundToInt()).coerceIn(minX, maxX)
        lp.y = (lp.y + dy.roundToInt()).coerceIn(minY, maxY)
        runCatching { wm.updateViewLayout(view, lp) }
    }
}

@Composable
private fun FloatingCallBubbleContent(
    state: ActiveCallUiState,
    swapAnswerReject: Boolean,
    huaweiStyle: Boolean,
    onDragBy: (Float, Float) -> Unit,
    onReturnToCall: () -> Unit,
    onAnswerCall: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onToggleMute: () -> Unit,
    onEndCall: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableLongStateOf(0L) }

    LaunchedEffect(state.callState, state.connectedAtMillis) {
        while (state.callState == Call.STATE_ACTIVE) {
            val base = if (state.connectedAtMillis > 0L) state.connectedAtMillis else System.currentTimeMillis()
            elapsedSec = ((System.currentTimeMillis() - base) / 1000L).coerceAtLeast(0L)
            delay(1000L)
        }
    }

    val title = when {
        state.callerName.isNotBlank() -> state.callerName
        state.number.isNotBlank() -> ArabicPhoneUtils.formatLtr(state.number)
        else -> "مكالمة"
    }
    Column(
        modifier = Modifier.pointerInput(Unit) {
            detectDragGestures { change, dragAmount ->
                change.consume()
                onDragBy(dragAmount.x, dragAmount.y)
            }
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AnimatedVisibility(visible = expanded) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xF018181B),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                shadowElevation = 10.dp,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val statusText = when {
                        state.callState == Call.STATE_ACTIVE -> ArabicPhoneUtils.formatTimerClock(elapsedSec)
                        state.isIncoming -> "مكالمة واردة"
                        else -> "مكالمة"
                    }
                    Text(
                        text = statusText,
                        color = if (state.isIncoming && state.callState != Call.STATE_ACTIVE) Color(0xFF4ADE80) else CallIncomingGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onReturnToCall) {
                            Icon(Icons.Default.OpenInFull, contentDescription = "العودة للمكالمة", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        if (state.isIncoming && state.callState != Call.STATE_ACTIVE) {
                            val answerTint = if (huaweiStyle) Color(0xFF38BDF8) else CallIncomingGreen
                            val answerButton = @Composable {
                                IconButton(onClick = onAnswerCall) {
                                    Icon(Icons.Default.Call, contentDescription = "الرد على المكالمة", tint = answerTint, modifier = Modifier.size(22.dp))
                                }
                            }
                            val rejectButton = @Composable {
                                IconButton(onClick = onEndCall) {
                                    Icon(Icons.Default.CallEnd, contentDescription = "رفض المكالمة", tint = CallMissedRed, modifier = Modifier.size(22.dp))
                                }
                            }
                            if (swapAnswerReject) {
                                rejectButton()
                                answerButton()
                            } else {
                                answerButton()
                                rejectButton()
                            }
                        } else {
                            IconButton(onClick = onToggleSpeaker) {
                                Icon(
                                    Icons.AutoMirrored.Filled.VolumeUp,
                                    contentDescription = "مكبر الصوت",
                                    tint = if (state.isSpeaker) CallIncomingGreen else Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(onClick = onToggleMute) {
                                Icon(
                                    if (state.isMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                    contentDescription = "كتم",
                                    tint = if (state.isMuted) Color(0xFFF59E0B) else Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(onClick = onEndCall) {
                                Icon(Icons.Default.CallEnd, contentDescription = "إنهاء المكالمة", tint = CallMissedRed, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }
            }
        }

        Surface(
            shape = CircleShape,
            color = if (expanded) Color(0xFF27272A) else CallIncomingGreen,
            shadowElevation = 8.dp,
            border = BorderStroke(2.dp, Color.White.copy(alpha = 0.85f)),
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .clickable { expanded = !expanded },
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (expanded) {
                    Icon(Icons.Default.Close, contentDescription = "إغلاق القائمة", tint = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Call, contentDescription = "فقاعة المكالمة", tint = Color.White, modifier = Modifier.size(20.dp))
                        if (state.callState == Call.STATE_ACTIVE) {
                            Text(
                                ArabicPhoneUtils.formatTimerClock(elapsedSec),
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            )
                        } else if (state.isIncoming) {
                            Text(
                                "واردة",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
            }
        }
    }
}
