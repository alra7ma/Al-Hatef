package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.system.FloatingPreviewData
import com.example.ui.theme.AvatarColors

@Composable
private fun MiniPhoneFrame(
    label: String,
    screenColor: Color,
    scale: Float = 1f,
    showLabel: Boolean = true,
    isDarkScreen: Boolean = false,
    content: @Composable () -> Unit,
) {
    val s = scale.coerceIn(0.5f, 1.7f)
    val outerShape = RoundedCornerShape((34f * s).dp)
    val innerShape = RoundedCornerShape((27f * s).dp)
    val frameBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF3A3D45),
            Color(0xFF1A1C20),
            Color(0xFF2B2E35),
        ),
    )
    Column(
        modifier = if (showLabel) Modifier.fillMaxWidth() else Modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy((6f * s).dp),
    ) {
        if (showLabel) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        // Realistic phone chassis with side hardware buttons, metallic bezel, punch-hole camera, and gesture bar
        Box(contentAlignment = Alignment.Center) {
            // Side volume & power hardware button bumps
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = (2.5f * s).dp, y = (-26f * s).dp),
                verticalArrangement = Arrangement.spacedBy((10f * s).dp),
            ) {
                Box(
                    modifier = Modifier
                        .width((3.5f * s).dp)
                        .height((28f * s).dp)
                        .clip(RoundedCornerShape((2f * s).dp))
                        .background(Color(0xFF3E424B)),
                )
                Box(
                    modifier = Modifier
                        .width((3.5f * s).dp)
                        .height((18f * s).dp)
                        .clip(RoundedCornerShape((2f * s).dp))
                        .background(Color(0xFF3E424B)),
                )
            }
            Box(
                modifier = Modifier
                    .width((232f * s).dp)
                    .shadow(elevation = (14f * s).dp, shape = outerShape, clip = false)
                    .clip(outerShape)
                    .background(frameBrush)
                    .border((1.2f * s).dp, Color.White.copy(alpha = 0.24f), outerShape)
                    .padding((6.5f * s).dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(innerShape)
                        .background(screenColor)
                        .border((0.6f * s).dp, Color.Black.copy(alpha = 0.45f), innerShape)
                        .padding(horizontal = (10f * s).dp, vertical = (8f * s).dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Realistic top status bar with subtle speaker slit and punch-hole front camera
                    Box(
                        modifier = Modifier
                            .width((34f * s).dp)
                            .height((2.2f * s).dp)
                            .clip(CircleShape)
                            .background(if (isDarkScreen) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.22f)),
                    )
                    Spacer(Modifier.height((4f * s).dp))
                    Box(
                        modifier = Modifier
                            .size((8.5f * s).dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0A0A0C))
                            .border((0.8f * s).dp, Color(0xFF2C313A), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size((3f * s).dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1F3A52)),
                        )
                    }
                    Spacer(Modifier.height((7f * s).dp))
                    content()
                    Spacer(Modifier.height((9f * s).dp))
                    // Bottom navigation gesture indicator pill
                    Box(
                        modifier = Modifier
                            .width((64f * s).dp)
                            .height((3f * s).dp)
                            .clip(CircleShape)
                            .background(if (isDarkScreen) Color.White.copy(alpha = 0.45f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)),
                    )
                }
            }
        }
    }
}

@Composable
fun LiveContactsPreview(
    settings: AppSettings,
    scale: Float = 1f,
    showLabel: Boolean = true,
) {
    val s = scale.coerceIn(0.5f, 1.7f)
    val corner = ((settings.cardCornerRadiusDp * 0.58f).coerceIn(5f, 18f) * s).dp
    val avatarSize = ((settings.avatarSizeDp * 0.52f).coerceIn(18f, 34f) * s).dp
    val basePad = if (settings.compactDensity) settings.listRowPaddingDp * 0.65f else settings.listRowPaddingDp.toFloat()
    val rowPadV = (basePad * 0.42f).coerceIn(3f, 11f) * s
    val realContacts by FloatingPreviewData.contacts.collectAsStateWithLifecycle()
    val samples = remember(realContacts) {
        val tints = AvatarColors.take(4)
        if (realContacts.isNotEmpty()) {
            realContacts.take(4).mapIndexed { idx, c -> Triple(c.displayName, c.primaryNumber, tints[idx % tints.size]) }
        } else {
            listOf(
                Triple("أحمد محمد", "01022360003", tints[0]),
                Triple("سارة محمود", "01122334455", tints[1]),
                Triple("محمد حسن", "01255667788", tints[2]),
                Triple("يوسف علي", "01544332211", tints[3]),
            )
        }
    }

    MiniPhoneFrame(
        label = "معاينة حية لتبويب الأسماء",
        screenColor = MaterialTheme.colorScheme.background,
        scale = s,
        showLabel = showLabel,
        isDarkScreen = false,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy((5f * s).dp),
        ) {
            Text(
                text = "الأسماء",
                fontSize = (12f * s).sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Surface(
                shape = RoundedCornerShape(corner),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "بحث في الأسماء...",
                    fontSize = (7.5f * s).sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = (8f * s).dp, vertical = (5f * s).dp),
                )
            }
            samples.forEach { (name, num, tint) ->
                Surface(
                    shape = RoundedCornerShape(corner),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = (7f * s).dp, vertical = rowPadV.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy((6f * s).dp),
                    ) {
                        if (settings.showAvatars) {
                            Box(
                                modifier = Modifier
                                    .size(avatarSize)
                                    .clip(CircleShape)
                                    .background(tint.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = name.take(1),
                                    fontSize = (8.5f * s).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = tint,
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = name,
                                fontSize = (8.5f * s).sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                            if (settings.contactsShowNumber) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = num,
                                        fontSize = (6.8f * s).sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size((11f * s).dp),
                        )
                    }
                }
            }
        }
    }
}
