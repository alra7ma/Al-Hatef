package com.example.call

import android.os.Build
import android.telecom.Call
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
            state.isHeld -> "المكالمة معلّقة"
            state.callState == Call.STATE_ACTIVE -> if (settings.showActiveTopLabel) "مكالمة جارية" else ""
            else -> "جارٍ الاتصال..."
        }
        if (topStatusLabel.isNotBlank()) {
            Surface(shape = RoundedCornerShape(50), color = SalmonPrimary.copy(alpha = 0.18f)) {
                Text(
                    text = topStatusLabel,
                    color = Color(0xFFFFC9B9),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
            Spacer(Modifier.height(22.dp))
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
