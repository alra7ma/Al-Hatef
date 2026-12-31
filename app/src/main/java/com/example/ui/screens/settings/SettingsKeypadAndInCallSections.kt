package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
internal fun FloatingPreviewControlBar(
    hasOverlayPerm: Boolean,
    isFloatingShowing: Boolean,
    onShowFloating: () -> Unit,
    onHideFloating: () -> Unit,
    onRequestOverlayPerm: () -> Unit,
) {
    if (!hasOverlayPerm) {
        OutlinedButton(onClick = onRequestOverlayPerm, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.PictureInPictureAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("تفعيل المعاينة العائمة فوق التطبيقات")
        }
    } else {
        OutlinedButton(
            onClick = if (isFloatingShowing) onHideFloating else onShowFloating,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Default.PictureInPictureAlt, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isFloatingShowing) "إخفاء المعاينة العائمة" else "إظهار المعاينة العائمة فوق التطبيقات")
        }
        if (isFloatingShowing) {
            Text(
                text = "اسحب المعاينة بالإصبع وكبّرها أو صغّرها بالقرص بإصبعين. تُغلق تلقائياً عند طي الإعدادات.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
