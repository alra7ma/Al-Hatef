package com.example.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.system.FloatingPreviewData
import com.example.ui.theme.SalmonDeep
import com.example.ui.theme.SalmonPrimary
import com.example.util.ArabicPhoneUtils

@Composable
internal fun VivoCallHeader(
    statusLabel: String,
    settings: AppSettings,
    showPulse: Boolean,
    timerText: String?,
    compact: Boolean = false,
    statusAccent: Color = SalmonPrimary,
    onStatusClick: (() -> Unit)?,
) {
    val photoScale = when (settings.inCallPhotoSize) {
        "LARGE" -> 1.25f
        "XLARGE" -> 1.48f
        else -> 1f
    }
    val maxAvatar = if (compact) 96f else 156f
    val avatarSizeVal = (settings.inCallAvatarSizeDp.coerceIn(72, 160) * photoScale).coerceAtMost(maxAvatar)
    val avatarSizeDp = avatarSizeVal.dp
    val pulseSizeDp = (avatarSizeVal + if (compact) 14f else 20f).dp
    val rawNameSp = settings.inCallNameSizeSp.coerceIn(20, 44)
    val nameSp = (if (compact) rawNameSp.coerceAtMost(26) else rawNameSp).sp
    val rawNumSp = settings.inCallNumberSizeSp.coerceIn(13, 26)
    val numSp = (if (compact) rawNumSp.coerceAtMost(15) else rawNumSp).sp
    val realLogs by FloatingPreviewData.callLogs.collectAsStateWithLifecycle()
    val realContacts by FloatingPreviewData.contacts.collectAsStateWithLifecycle()
    val (callerName, callerNumber, _) = remember(realLogs, realContacts) {
        FloatingPreviewData.pickCallerSample(realLogs, realContacts)
    }
    val country = remember(callerNumber) { ArabicPhoneUtils.detectCountry(callerNumber) }

    val pulseScale = if (showPulse) {
        val infinite = rememberInfiniteTransition(label = "vivo_call_pulse")
        infinite.animateFloat(
            initialValue = 1f,
            targetValue = 1.20f,
            animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
            label = "vivo_call_pulse_scale",
        ).value
    } else 1f

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = RoundedCornerShape(50),
            color = statusAccent.copy(alpha = 0.24f),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .then(if (onStatusClick != null) Modifier.clickable(onClick = onStatusClick) else Modifier),
        ) {
            Text(
                text = statusLabel,
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
        Spacer(Modifier.height(if (compact) 10.dp else 18.dp))
        if (!settings.inCallHideAvatarOverPhoto) {
            Box(contentAlignment = Alignment.Center) {
                if (showPulse) {
                    Box(
                        modifier = Modifier
                            .size(pulseSizeDp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(SalmonPrimary.copy(alpha = 0.22f)),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(avatarSizeDp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(SalmonPrimary, SalmonDeep))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = ArabicPhoneUtils.initialsOf(callerName),
                        color = Color.White,
                        fontSize = (avatarSizeVal * 0.34f).sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Spacer(Modifier.height(if (compact) 8.dp else 14.dp))
        }
        Text(
            text = callerName,
            color = Color.White,
            style = MaterialTheme.typography.displayMedium.copy(fontSize = nameSp, lineHeight = nameSp * 1.15f),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        if (settings.inCallShowNumberUnderName) {
            Spacer(Modifier.height(if (compact) 3.dp else 6.dp))
            val countrySuffix = if (settings.inCallShowCountryBadge) country?.let { " • ${it.flag} ${it.nameAr}" }.orEmpty() else ""
            Text(
                text = ArabicPhoneUtils.formatLtr(callerNumber) + countrySuffix,
                color = Color(0xFFDDC5BE),
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = numSp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (timerText != null) {
            Spacer(Modifier.height(if (compact) 4.dp else 8.dp))
            Text(
                text = timerText,
                color = Color(0xFFFFC2B0),
                style = (if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium).copy(fontFeatureSettings = "tnum"),
            )
        }
    }
}

@Composable
internal fun VivoCallFeedbackPill(message: String?) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(tween(160)),
        exit = fadeOut(tween(240)),
    ) {
        if (message != null) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.65f),
            ) {
                Text(
                    text = message,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
internal fun VivoCallNavChrome(showNavButtons: Boolean) {
    if (showNavButtons) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(Color.Black.copy(alpha = 0.28f))
                .padding(horizontal = 42.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Default.CropSquare, contentDescription = null, tint = Color.White.copy(alpha = 0.62f), modifier = Modifier.size(16.dp))
            Icon(Icons.Default.RadioButtonUnchecked, contentDescription = null, tint = Color.White.copy(alpha = 0.62f), modifier = Modifier.size(16.dp))
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.White.copy(alpha = 0.62f), modifier = Modifier.size(18.dp))
        }
    } else {
        Box(
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(108.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.42f)),
            )
        }
    }
}
