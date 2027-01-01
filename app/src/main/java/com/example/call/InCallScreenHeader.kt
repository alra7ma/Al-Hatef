package com.example.call

import android.os.Build
import android.telecom.Call
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppSettings
import com.example.data.model.CountryCodeEntry
import com.example.ui.components.LocalContactPhoto
import com.example.ui.components.simColorFor
import com.example.ui.components.simIconFor
import com.example.ui.theme.SalmonDeep
import com.example.ui.theme.SalmonPrimary
import com.example.util.ArabicPhoneUtils

@Composable
internal fun InCallCallerHeader(
    state: ActiveCallUiState,
    settings: AppSettings,
    isPreview: Boolean,
    hideCaller: Boolean,
    privacyBlurActive: Boolean,
    displayTitle: String,
    country: CountryCodeEntry?,
    avatarSizeVal: Float,
    avatarSizeDp: Dp,
    pulseSizeDp: Dp,
    pulseScale: Float,
    nameSp: TextUnit,
    numSp: TextUnit,
    elapsedSec: Long,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val topStatusLabel = when {
            isPreview -> "معاينة شاشة المكالمة"
            state.isIncoming -> if (settings.showIncomingTopLabel) "مكالمة واردة" else ""
            state.isConference -> "مكالمة جماعية (${state.conferenceParticipants.size.coerceAtLeast(2)})"
            state.isHeld -> "المكالمة معلّقة"
            state.callState == Call.STATE_ACTIVE -> if (settings.showActiveTopLabel) "مكالمة جارية" else ""
            else -> "جارٍ الاتصال..."
        }
        val showSimBadge = state.simSlot in 1..2 && !hideCaller
        if (topStatusLabel.isNotBlank() || showSimBadge) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (topStatusLabel.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(50), color = SalmonPrimary.copy(alpha = 0.18f)) {
                        Text(
                            text = topStatusLabel,
                            color = Color(0xFFFFC9B9),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }
                }
                if (showSimBadge) {
                    val simTint = if (state.simSlot == 1) simColorFor(settings.sim1ColorHex, 1) else simColorFor(settings.sim2ColorHex, 2)
                    val simLabel = if (state.simSlot == 1) settings.sim1Label.ifBlank { "الشريحة 1" } else settings.sim2Label.ifBlank { "الشريحة 2" }
                    Surface(shape = RoundedCornerShape(50), color = simTint.copy(alpha = 0.24f)) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = simIconFor(if (state.simSlot == 1) settings.sim1IconName else settings.sim2IconName),
                                contentDescription = simLabel,
                                tint = simTint,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(text = simLabel, color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
        if (state.callCount >= 2 && !hideCaller) {
            val otherLabel = state.secondaryName.ifBlank { state.secondaryNumber.ifBlank { "مكالمة أخرى" } }
            val otherSim = if (state.secondarySimSlot in 1..2) {
                " • " + if (state.secondarySimSlot == 1) settings.sim1Label.ifBlank { "شريحة 1" } else settings.sim2Label.ifBlank { "شريحة 2" }
            } else ""
            Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = 0.14f)) {
                Text(
                    text = "على الانتظار: $otherLabel$otherSim",
                    color = Color(0xFFEBD8D2),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = if (privacyBlurActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(18.dp) else Modifier,
        ) {
            if (!settings.inCallHideAvatarOverPhoto) {
                Box(contentAlignment = Alignment.Center) {
                    if ((state.isIncoming || isPreview) && settings.incomingCallAnimation) {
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
                        val photo = state.callerPhotoUri?.takeIf { !hideCaller && it.isNotBlank() }
                        if (photo != null) {
                            LocalContactPhoto(
                                photoUri = photo,
                                contentDescription = displayTitle,
                                size = avatarSizeDp,
                                modifier = Modifier.fillMaxSize().clip(CircleShape),
                                fallback = {
                                    Text(
                                        text = ArabicPhoneUtils.initialsOf(displayTitle),
                                        color = Color.White,
                                        fontSize = (avatarSizeVal * 0.34f).sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                },
                            )
                        } else {
                            Text(
                                text = ArabicPhoneUtils.initialsOf(displayTitle),
                                color = Color.White,
                                fontSize = (avatarSizeVal * 0.34f).sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            Text(
                text = displayTitle,
                color = Color.White,
                style = MaterialTheme.typography.displayMedium.copy(fontSize = nameSp, lineHeight = nameSp * 1.15f),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            if (settings.inCallShowNumberUnderName && state.number.isNotBlank() && !hideCaller) {
                val countrySuffix = if (settings.inCallShowCountryBadge) country?.let { " • ${it.flag} ${it.nameAr}" }.orEmpty() else ""
                Text(
                    text = ArabicPhoneUtils.formatLtr(state.number) + countrySuffix,
                    color = Color(0xFFDDC5BE),
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = numSp),
                )
            }
        }
        if (privacyBlurActive) {
            Spacer(Modifier.height(6.dp))
            Text(
                "تفاصيل المتصل مموهة لحماية خصوصيتك على شاشة القفل",
                color = Color(0xFFFFC9B9),
                style = MaterialTheme.typography.labelSmall,
            )
        }
        Spacer(Modifier.height(10.dp))
        if (settings.inCallShowTimer && (state.callState == Call.STATE_ACTIVE || isPreview)) {
            Text(
                text = ArabicPhoneUtils.formatLtr(ArabicPhoneUtils.formatTimerClock(elapsedSec)),
                color = Color(0xFFFFC2B0),
                style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
            )
        }
    }
}
