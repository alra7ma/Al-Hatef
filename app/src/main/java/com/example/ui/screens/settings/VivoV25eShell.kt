package com.example.ui.screens.settings

import android.content.Context
import android.os.BatteryManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

// Real Vivo V25e logical display: 1080 x 2400 px (6.44" AMOLED, exact 9:20 ratio).
internal val VIVO_VIEWPORT_W_DP = 360.dp
internal val VIVO_VIEWPORT_H_DP = 800.dp
internal val VIVO_BASE_SCREEN_W_DP = 216.dp
internal val VIVO_FRAME_SIDE_DP = 6.dp
internal val VIVO_FRAME_TOP_DP = 7.dp
internal val VIVO_FRAME_CHIN_DP = 10.dp

internal const val VIVO_MIN_SCALE = 0.50f
internal const val VIVO_MAX_SCALE = 1.60f
internal const val VIVO_DEFAULT_IN_APP_SCALE = 0.78f

/**
 * Measures content at the exact logical Vivo V25e viewport (360x800 dp) and scales both
 * rendering and touch hit-testing cleanly to the target display factor.
 */
@Composable
internal fun ScaledVivoViewport(
    factor: Float,
    modifier: Modifier = Modifier,
    viewportWidthDp: Dp = VIVO_VIEWPORT_W_DP,
    viewportHeightDp: Dp = VIVO_VIEWPORT_H_DP,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val rawW = with(density) { viewportWidthDp.roundToPx() }.coerceAtLeast(1)
    val rawH = with(density) { viewportHeightDp.roundToPx() }.coerceAtLeast(1)
    val f = factor.coerceIn(0.25f, 1.35f)
    Layout(
        content = content,
        modifier = modifier,
    ) { measurables, _ ->
        val placeable = measurables.first().measure(Constraints.fixed(rawW, rawH))
        val outW = (rawW * f).roundToInt().coerceAtLeast(1)
        val outH = (rawH * f).roundToInt().coerceAtLeast(1)
        layout(outW, outH) {
            placeable.placeWithLayer(0, 0) {
                scaleX = f
                scaleY = f
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }
}

/**
 * Shared authentic Vivo V25e (9:20) hardware shell with frosted flat-edge chassis,
 * right-side volume/power buttons, earpiece slit, curved glass reflection, and waterdrop notch.
 * Accepts optional real-device viewportWidthDp/viewportHeightDp so floating previews match the real screen.
 */
@Composable
internal fun VivoV25ePhoneShell(
    scale: Float,
    showLabel: Boolean,
    labelText: String,
    modifier: Modifier = Modifier,
    viewportWidthDp: Dp = VIVO_VIEWPORT_W_DP,
    viewportHeightDp: Dp = VIVO_VIEWPORT_H_DP,
    screenContent: @Composable () -> Unit,
) {
    val s = scale.coerceIn(VIVO_MIN_SCALE, VIVO_MAX_SCALE)
    val screenW = VIVO_BASE_SCREEN_W_DP * s
    val safeViewportW = viewportWidthDp.value.coerceAtLeast(240f)
    val safeViewportH = viewportHeightDp.value.coerceAtLeast(480f)
    val viewportFactor = screenW.value / safeViewportW
    val screenH = (safeViewportH * viewportFactor).dp

    val frameSide = VIVO_FRAME_SIDE_DP * s
    val frameTop = VIVO_FRAME_TOP_DP * s
    val frameChin = VIVO_FRAME_CHIN_DP * s
    val outerCorner = 30.dp * s
    val innerCorner = 24.dp * s
    val outerShape = RoundedCornerShape(outerCorner)
    val innerShape = RoundedCornerShape(innerCorner)

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val accentGlow = MaterialTheme.colorScheme.primary
    val chassisBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF474952),
            Color(0xFF1C1D22),
            Color(0xFF2D2F38),
            Color(0xFF3E3B39),
        ),
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (showLabel) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
            ) {
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentGlow.copy(alpha = if (isDark) 0.24f else 0.16f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = size.maxDimension * 0.62f,
                    ),
                    radius = size.maxDimension * 0.62f,
                )
            },
        ) {
            // Right hardware buttons: volume rocker + textured power key
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (2.6f * s).dp, y = screenH * 0.20f),
                verticalArrangement = Arrangement.spacedBy((14f * s).dp),
            ) {
                Box(
                    modifier = Modifier
                        .width((3.2f * s).dp)
                        .height((48f * s).dp)
                        .clip(RoundedCornerShape(topEnd = (2f * s).dp, bottomEnd = (2f * s).dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF565862), Color(0xFF282A30), Color(0xFF454750))),
                        ),
                )
                Box(
                    modifier = Modifier
                        .width((3.2f * s).dp)
                        .height((26f * s).dp)
                        .clip(RoundedCornerShape(topEnd = (2f * s).dp, bottomEnd = (2f * s).dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFF6A6C76), Color(0xFF33353C), Color(0xFF52545E))),
                        ),
                )
            }

            // Frosted flat-edge phone chassis
            Box(
                modifier = Modifier
                    .shadow(elevation = (18f * s).dp, shape = outerShape, clip = false)
                    .clip(outerShape)
                    .background(chassisBrush)
                    .border((1.1f * s).dp, Color.White.copy(alpha = 0.26f), outerShape)
                    .padding(start = frameSide, end = frameSide, top = frameTop, bottom = frameChin),
            ) {
                // Earpiece speaker slit on the upper bezel
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-frameTop + (2.0f * s).dp))
                        .width((42f * s).dp)
                        .height((2.2f * s).dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0A0A0D)),
                )

                // Exact 9:20 AMOLED screen surface
                Box(
                    modifier = Modifier
                        .size(width = screenW, height = screenH)
                        .clip(innerShape)
                        .background(MaterialTheme.colorScheme.background)
                        .border((0.7f * s).dp, Color.Black.copy(alpha = 0.5f), innerShape)
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = if (isDark) 0.055f else 0.08f),
                                        Color.Transparent,
                                        Color.Transparent,
                                        Color.White.copy(alpha = if (isDark) 0.02f else 0.03f),
                                    ),
                                    start = Offset(0f, 0f),
                                    end = Offset(size.width * 0.9f, size.height * 0.55f),
                                ),
                            )
                        },
                ) {
                    ScaledVivoViewport(
                        factor = viewportFactor,
                        viewportWidthDp = safeViewportW.dp,
                        viewportHeightDp = safeViewportH.dp,
                    ) {
                        screenContent()
                    }
                    VivoWaterdropNotch(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .size(width = (36f * s).dp, height = (19f * s).dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun VivoWaterdropNotch(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, 0f)
            cubicTo(w * 0.26f, 0f, w * 0.29f, h * 0.96f, w * 0.5f, h)
            cubicTo(w * 0.71f, h * 0.96f, w * 0.74f, 0f, w, 0f)
            close()
        }
        drawPath(path = path, color = Color(0xFF0A0A0D))
        val lensCenter = Offset(w * 0.5f, h * 0.52f)
        drawCircle(color = Color(0xFF232732), radius = h * 0.28f, center = lensCenter)
        drawCircle(color = Color(0xFF090B12), radius = h * 0.20f, center = lensCenter)
        drawCircle(
            color = Color(0xFF5FA4E8).copy(alpha = 0.72f),
            radius = h * 0.075f,
            center = Offset(lensCenter.x - h * 0.06f, lensCenter.y - h * 0.06f),
        )
    }
}

@Composable
internal fun VivoV25eStatusBar(isDark: Boolean) {
    val context = LocalContext.current
    val statusTint = if (isDark) Color.White.copy(alpha = 0.92f) else MaterialTheme.colorScheme.onBackground.copy(alpha = 0.9f)
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.US) }
    var timeText by remember { mutableStateOf(timeFormatter.format(Date())) }
    var batteryPct by remember {
        mutableIntStateOf(readBatteryPercent(context))
    }
    LaunchedEffect(context) {
        while (true) {
            timeText = timeFormatter.format(Date())
            batteryPct = readBatteryPercent(context)
            delay(15_000L)
        }
    }
    val batteryColor = when {
        batteryPct <= 15 -> Color(0xFFEF4444)
        batteryPct <= 25 -> Color(0xFFF59E0B)
        else -> Color(0xFF10B981)
    }
    val fillFraction = (batteryPct / 100f).coerceIn(0.08f, 1f)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(timeText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = statusTint)
                Box(Modifier.size(5.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
            }
            Spacer(Modifier.width(56.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(1.4.dp)) {
                    listOf(4.dp, 6.dp, 8.dp, 10.dp).forEach { h ->
                        Box(Modifier.width(2.2.dp).height(h).clip(RoundedCornerShape(1.dp)).background(statusTint))
                    }
                }
                Icon(Icons.Outlined.Wifi, contentDescription = null, tint = statusTint, modifier = Modifier.size(13.dp))
                Text("$batteryPct%", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = statusTint)
                Canvas(modifier = Modifier.size(width = 18.dp, height = 9.dp)) {
                    drawRoundRect(
                        color = statusTint,
                        size = Size(size.width - 2.5f, size.height),
                        cornerRadius = CornerRadius(2.5f, 2.5f),
                        style = Stroke(width = 1.4f),
                    )
                    drawRoundRect(
                        color = batteryColor,
                        topLeft = Offset(2f, 2f),
                        size = Size((size.width - 6.5f) * fillFraction, size.height - 4f),
                        cornerRadius = CornerRadius(1.5f, 1.5f),
                    )
                    drawRect(
                        color = statusTint,
                        topLeft = Offset(size.width - 2f, size.height * 0.28f),
                        size = Size(2f, size.height * 0.44f),
                    )
                }
            }
        }
    }
}

private fun readBatteryPercent(context: Context): Int {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return 86
    val cap = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    return if (cap in 1..100) cap else 86
}

/**
 * Simulated app bottom navigation bar inside Vivo V25e live preview.
 * selectedTabIndex: 0 = المفضلة, 1 = السجل, 2 = الأرقام, 3 = الأسماء, 4 = الإعدادات.
 */
@Composable
internal fun VivoV25eBottomNavBar(
    selectedTabIndex: Int,
    isDark: Boolean,
    onSelectTab: ((Int) -> Unit)? = null,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(
                    Icons.Default.Star to "المفضلة",
                    Icons.Default.History to "السجل",
                    Icons.Default.Dialpad to "الأرقام",
                    Icons.Default.Contacts to "الأسماء",
                    Icons.Default.Settings to "الإعدادات",
                ).forEachIndexed { idx, (ic, label) ->
                    val selected = idx == selectedTabIndex
                    val pillColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        animationSpec = tween(180),
                        label = "vivo_nav_pill_$idx",
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(180),
                        label = "vivo_nav_tint_$idx",
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .then(
                                if (onSelectTab != null) {
                                    Modifier.minimumInteractiveComponentSize().clickable { onSelectTab(idx) }
                                } else {
                                    Modifier
                                },
                            )
                            .padding(vertical = 2.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(pillColor)
                                .padding(horizontal = 12.dp, vertical = 3.dp),
                        ) {
                            Icon(
                                ic,
                                contentDescription = label,
                                tint = contentColor,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Text(
                            label,
                            fontSize = 9.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = contentColor,
                            maxLines = 1,
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .width(108.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(if (isDark) Color.White.copy(alpha = 0.42f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)),
            )
        }
    }
}


