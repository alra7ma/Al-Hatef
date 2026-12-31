package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AvatarColors
import com.example.ui.theme.FavoriteGold
import com.example.ui.theme.TagBank
import com.example.ui.theme.TagDelivery
import com.example.ui.theme.TagEmergency
import com.example.ui.theme.TagFamily
import com.example.ui.theme.TagService
import com.example.ui.theme.TagWork
import com.example.util.ArabicPhoneUtils
import kotlinx.coroutines.delay
import kotlin.math.abs

@Composable
fun LtrPhoneText(
    number: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium,
    maxLines: Int = 1,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text(
            text = number,
            modifier = modifier,
            color = color,
            style = style.copy(fontFeatureSettings = "tnum"),
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

fun tagColorFor(tag: String): Color = when (tag) {
    "عائلة" -> TagFamily
    "عمل", "عميل", "مورد" -> TagWork
    "توصيل" -> TagDelivery
    "بنك" -> TagBank
    "خدمة" -> TagService
    "طوارئ" -> TagEmergency
    else -> AvatarColors[abs(tag.hashCode()) % AvatarColors.size]
}

@Composable
fun ContactAvatar(
    name: String,
    photoUri: String? = null,
    size: Dp = 46.dp,
    isStarred: Boolean = false,
    tag: String = "",
    softPastel: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val bgColor = remember(name) { AvatarColors[abs(name.hashCode()) % AvatarColors.size] }
    val fillBrush = if (softPastel) {
        Brush.linearGradient(listOf(bgColor.copy(alpha = 0.18f), bgColor.copy(alpha = 0.24f)))
    } else {
        Brush.linearGradient(listOf(bgColor.copy(alpha = 0.88f), bgColor))
    }
    val initialColor = if (softPastel) bgColor else Color.White
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .then(
                    if (isStarred) Modifier.border(2.dp, FavoriteGold, CircleShape)
                    else Modifier
                )
                .background(fillBrush),
            contentAlignment = Alignment.Center,
        ) {
            if (!photoUri.isNullOrBlank()) {
                LocalContactPhoto(
                    photoUri = photoUri,
                    contentDescription = name,
                    size = size,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    fallback = {
                        Text(
                            text = ArabicPhoneUtils.initialsOf(name),
                            color = initialColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = (size.value * 0.36f).sp,
                        )
                    },
                )
            } else {
                Text(
                    text = ArabicPhoneUtils.initialsOf(name),
                    color = initialColor,
                    fontWeight = if (softPastel) FontWeight.SemiBold else FontWeight.Bold,
                    fontSize = (size.value * 0.38f).sp,
                )
            }
        }
        if (isStarred) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(1.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Star, contentDescription = "مفضل", tint = FavoriteGold, modifier = Modifier.size(12.dp))
            }
        } else if (tag.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(13.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(2.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize().clip(CircleShape).background(tagColorFor(tag)))
            }
        }
    }
}

@Composable
fun EmptyCallsIllustration(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.img_empty_calls),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(24.dp)),
        )
        Spacer(Modifier.height(16.dp))
        Text(text = title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
fun PermissionRequestBanner(
    title: String,
    description: String,
    buttonLabel: String,
    onGrant: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = onGrant) { Text(buttonLabel) }
        }
    }
}

@Composable
fun PinLockOverlay(
    title: String = "التطبيق محمي برمز سري",
    initialLockoutSec: Int = 0,
    remainingLockoutSecProvider: () -> Int = { 0 },
    onVerify: (String) -> Boolean,
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var failedAttempts by remember { mutableIntStateOf(0) }
    var lockoutSec by remember { mutableIntStateOf(initialLockoutSec.coerceAtLeast(0)) }

    LaunchedEffect(lockoutSec) {
        if (lockoutSec > 0) {
            delay(1000L)
            lockoutSec -= 1
            if (lockoutSec == 0) {
                failedAttempts = 0
                error = false
            }
        }
    }

    val isLockedOut = lockoutSec > 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(72.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Lock, contentDescription = "قفل", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                }
            }
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.semantics(mergeDescendants = true) {
                    contentDescription = "تم إدخال ${pin.length} من 4 أرقام"
                },
            ) {
                repeat(4) { idx ->
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    error || isLockedOut -> MaterialTheme.colorScheme.error
                                    idx < pin.length -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                    )
                }
            }
            if (isLockedOut) {
                Text(
                    "محاولات خاطئة متكررة — انتظر $lockoutSec ثانية",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("pin_lockout_message"),
                )
            } else if (error) {
                val left = (5 - failedAttempts).coerceAtLeast(0)
                Text(
                    "الرمز غير صحيح، متبقي $left محاولات",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("pin_error_message"),
                )
            }
            val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("", "0", "del"))
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    row.forEach { cell ->
                        when (cell) {
                            "" -> Spacer(Modifier.size(68.dp))
                            "del" -> IconButton(
                                enabled = !isLockedOut,
                                onClick = { if (pin.isNotEmpty()) pin = pin.dropLast(1); error = false },
                                modifier = Modifier.size(68.dp),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "مسح")
                            }
                            else -> Surface(
                                enabled = !isLockedOut,
                                onClick = {
                                    error = false
                                    if (pin.length < 4) {
                                        pin += cell
                                        if (pin.length == 4) {
                                            if (onVerify(pin)) {
                                                failedAttempts = 0
                                            } else {
                                                failedAttempts += 1
                                                error = true
                                                pin = ""
                                                val persisted = remainingLockoutSecProvider()
                                                if (persisted > 0) lockoutSec = persisted
                                                else if (failedAttempts >= 5) lockoutSec = 30
                                            }
                                        }
                                    }
                                },
                                shape = CircleShape,
                                color = if (isLockedOut) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.size(68.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        cell,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isLockedOut) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                        else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Deterministic visual QR-style matrix generated from contact data for clean local card rendering
 * (pure Canvas, zero external dependencies).
 */
@Composable
fun VisualCardMatrix(
    data: String,
    modifier: Modifier = Modifier,
) {
    val grid = 21
    val matrix = remember(data) {
        val hash = ArabicPhoneUtils.sha256(data)
        Array(grid) { r ->
            BooleanArray(grid) { c ->
                val inTopLeft = r < 7 && c < 7
                val inTopRight = r < 7 && c >= grid - 7
                val inBottomLeft = r >= grid - 7 && c < 7
                when {
                    inTopLeft || inTopRight || inBottomLeft -> {
                        val lr = if (r >= grid - 7) r - (grid - 7) else r
                        val lc = if (c >= grid - 7) c - (grid - 7) else c
                        lr == 0 || lr == 6 || lc == 0 || lc == 6 || (lr in 2..4 && lc in 2..4)
                    }
                    else -> {
                        val idx = (r * grid + c) % hash.length
                        val byteVal = hash[idx].code + (data.getOrElse((r + c) % data.length.coerceAtLeast(1)) { 'A' }.code)
                        byteVal % 2 == 0
                    }
                }
            }
        }
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        tonalElevation = 2.dp,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            val cellW = size.width / grid
            val cellH = size.height / grid
            for (r in 0 until grid) {
                for (c in 0 until grid) {
                    if (matrix[r][c]) {
                        drawRect(
                            color = Color(0xFF231917),
                            topLeft = Offset(c * cellW, r * cellH),
                            size = Size(cellW * 0.92f, cellH * 0.92f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SectionHeaderRow(
    title: String,
    trailing: String? = null,
    onTrailingClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        if (trailing != null && onTrailingClick != null) {
            Box(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onTrailingClick)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
