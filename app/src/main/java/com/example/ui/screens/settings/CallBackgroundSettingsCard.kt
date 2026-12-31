package com.example.ui.screens.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.call.CALL_BG_PRESETS
import com.example.call.resolveCallBgColors
import com.example.data.model.AppSettings

@Composable
internal fun CallBackgroundSettingsCard(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onShowMessage: (String) -> Unit,
    onPreviewIncoming: (() -> Unit)? = null,
    onPreviewOutgoing: (() -> Unit)? = null,
) {
    val context = LocalContext.current

    val incomingPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            onUpdateSettings {
                it.copy(inCallIncomingBgStyle = "CUSTOM_IMAGE", inCallIncomingBgUri = uri.toString())
            }
            onShowMessage("تم تعيين خلفية المكالمات الواردة")
        }
    }

    val outgoingPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            onUpdateSettings {
                it.copy(inCallOutgoingBgStyle = "CUSTOM_IMAGE", inCallOutgoingBgUri = uri.toString())
            }
            onShowMessage("تم تعيين خلفية المكالمات الصادرة")
        }
    }

    SettingsGroupedCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SingleCallBgPickerSection(
                title = "خلفية شاشة المكالمات الواردة",
                selectedStyle = settings.inCallIncomingBgStyle.ifBlank { settings.inCallBgStyle },
                customUri = settings.inCallIncomingBgUri,
                onSelectPreset = { key ->
                    onUpdateSettings { it.copy(inCallIncomingBgStyle = key, inCallIncomingBgUri = "") }
                },
                onPickImage = {
                    runCatching {
                        incomingPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }.onFailure { onShowMessage("تعذر فتح معرض الصور") }
                },
                onReset = {
                    onUpdateSettings { it.copy(inCallIncomingBgStyle = "", inCallIncomingBgUri = "") }
                },
                onPreview = onPreviewIncoming,
            )
            SettingsRowDivider()
            SingleCallBgPickerSection(
                title = "خلفية شاشة المكالمات الصادرة",
                selectedStyle = settings.inCallOutgoingBgStyle.ifBlank { settings.inCallBgStyle },
                customUri = settings.inCallOutgoingBgUri,
                onSelectPreset = { key ->
                    onUpdateSettings { it.copy(inCallOutgoingBgStyle = key, inCallOutgoingBgUri = "") }
                },
                onPickImage = {
                    runCatching {
                        outgoingPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }.onFailure { onShowMessage("تعذر فتح معرض الصور") }
                },
                onReset = {
                    onUpdateSettings { it.copy(inCallOutgoingBgStyle = "", inCallOutgoingBgUri = "") }
                },
                onPreview = onPreviewOutgoing,
            )
        }
    }
}

@Composable
internal fun SingleCallBgPickerCard(
    title: String,
    selectedStyle: String,
    customUri: String,
    onSelectPreset: (String) -> Unit,
    onPickedImageUri: (String) -> Unit,
    onReset: () -> Unit,
    onShowMessage: (String) -> Unit,
    onPreview: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            onPickedImageUri(uri.toString())
        }
    }
    SettingsGroupedCard {
        Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            SingleCallBgPickerSection(
                title = title,
                selectedStyle = selectedStyle,
                customUri = customUri,
                onSelectPreset = onSelectPreset,
                onPickImage = {
                    runCatching {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }.onFailure { onShowMessage("تعذر فتح معرض الصور") }
                },
                onReset = onReset,
                onPreview = onPreview,
            )
        }
    }
}

@Composable
private fun SingleCallBgPickerSection(
    title: String,
    selectedStyle: String,
    customUri: String,
    onSelectPreset: (String) -> Unit,
    onPickImage: () -> Unit,
    onReset: () -> Unit,
    onPreview: (() -> Unit)? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            if (onPreview != null) {
                TextButton(onClick = onPreview) {
                    Icon(Icons.Default.PhoneAndroid, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("معاينة", fontSize = 12.sp)
                }
            }
            TextButton(onClick = onReset) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("افتراضي", fontSize = 12.sp)
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CALL_BG_PRESETS, key = { "${title}_${it.first}" }) { (key, label) ->
                val isSelected = selectedStyle == key
                val colors = resolveCallBgColors(key)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectPreset(key) }
                        .padding(2.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 58.dp, height = 74.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.verticalGradient(colors))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) settingsAccent() else Color.White.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(14.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Icon(Icons.Default.Check, contentDescription = "مختار", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }
                    Text(
                        label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                    )
                }
            }
        }
        OutlinedButton(onClick = onPickImage, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (selectedStyle == "CUSTOM_IMAGE" && customUri.isNotBlank()) "تغيير الصورة المختارة من المعرض"
                else "اختيار صورة مخصصة من المعرض",
            )
        }
    }
}
