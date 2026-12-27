package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun DefaultRolePromptCard(
    title: String,
    subtitle: String,
    buttonLabel: String,
    icon: ImageVector,
    testTag: String,
    onSetDefault: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(9.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(
                onClick = onSetDefault,
                shape = RoundedCornerShape(50),
                modifier = Modifier.testTag(testTag),
            ) {
                Text(buttonLabel, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
fun DefaultDialerPromptBanner(onSetDefault: () -> Unit, modifier: Modifier = Modifier) {
    DefaultRolePromptCard(
        title = "تعيين «الهاتف» كتطبيق المكالمات الافتراضي",
        subtitle = "لإظهار شاشة المكالمات وتفعيل الحظر والتحكم من الإشعارات.",
        buttonLabel = "تفعيل",
        icon = Icons.Default.Call,
        testTag = "prompt_default_dialer_btn",
        onSetDefault = onSetDefault,
        modifier = modifier,
    )
}

@Composable
fun DefaultSmsPromptBanner(onSetDefault: () -> Unit, modifier: Modifier = Modifier) {
    DefaultRolePromptCard(
        title = "تعيين «الهاتف» كتطبيق الرسائل الافتراضي",
        subtitle = "لإرسال واستقبال وقراءة رسائل SMS داخل التطبيق مباشرة.",
        buttonLabel = "تفعيل",
        icon = Icons.Default.Sms,
        testTag = "prompt_default_sms_btn",
        onSetDefault = onSetDefault,
        modifier = modifier,
    )
}
