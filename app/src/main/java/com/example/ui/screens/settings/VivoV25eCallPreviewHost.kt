package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings

@Composable
internal fun VivoV25eCallFloatingPreviewHost(
    mode: VivoCallPreviewMode,
    settings: AppSettings,
    visible: Boolean,
    onDismiss: () -> Unit,
    onRestore: () -> Unit,
    onSelectAnswerStyle: ((com.example.data.model.AnswerStyle) -> Unit)? = null,
    hasOverlayPerm: Boolean = false,
    isSystemFloatingShowing: Boolean = false,
    onToggleSystemFloating: (() -> Unit)? = null,
    initialScale: Float = VIVO_DEFAULT_IN_APP_SCALE,
    initialOffsetYDp: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    VivoV25eDraggablePreviewHost(
        visible = visible,
        onDismiss = onDismiss,
        onRestore = onRestore,
        modifier = modifier,
        restoreLabel = when (mode) {
            VivoCallPreviewMode.INCOMING -> "معاينة الواردة"
            VivoCallPreviewMode.ACTIVE -> "معاينة الجارية"
            VivoCallPreviewMode.OUTGOING -> "معاينة الصادرة"
        },
        hasOverlayPerm = hasOverlayPerm,
        isSystemFloatingShowing = isSystemFloatingShowing,
        onToggleSystemFloating = onToggleSystemFloating,
        initialScale = initialScale,
        initialOffsetYDp = initialOffsetYDp,
    ) { scale ->
        when (mode) {
            VivoCallPreviewMode.INCOMING -> VivoV25eIncomingCallPreview(
                settings = settings,
                scale = scale,
                interactive = true,
                showLabel = false,
                onSelectAnswerStyle = onSelectAnswerStyle,
            )
            VivoCallPreviewMode.ACTIVE -> VivoV25eActiveCallPreview(
                settings = settings,
                scale = scale,
                interactive = true,
                showLabel = false,
            )
            VivoCallPreviewMode.OUTGOING -> VivoV25eOutgoingCallPreview(
                settings = settings,
                scale = scale,
                interactive = true,
                showLabel = false,
            )
        }
    }
}

@Composable
internal fun VivoSingleCallPreviewToggle(
    previewVisible: Boolean,
    onToggle: () -> Unit,
) {
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(50),
        color = if (previewVisible) settingsAccent() else MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                Icons.Default.PhoneAndroid,
                contentDescription = if (previewVisible) "إخفاء معاينة Vivo V25e" else "إظهار معاينة Vivo V25e",
                tint = if (previewVisible) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = if (previewVisible) "إخفاء" else "معاينة",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (previewVisible) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
internal fun VivoCallPreviewModeToggleBar(
    previewVisible: Boolean,
    activeMode: VivoCallPreviewMode,
    onSelectMode: (VivoCallPreviewMode) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        VivoCallPreviewMode.entries.forEach { mode ->
            val selected = previewVisible && activeMode == mode
            Surface(
                onClick = { onSelectMode(mode) },
                shape = RoundedCornerShape(50),
                color = if (selected) settingsAccent() else MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        Icons.Default.PhoneAndroid,
                        contentDescription = if (selected) "إخفاء معاينة ${mode.labelAr}" else "إظهار معاينة ${mode.labelAr}",
                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = mode.labelAr,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
