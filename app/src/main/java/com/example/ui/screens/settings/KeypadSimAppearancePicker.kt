package com.example.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.SIM_COLOR_OPTIONS
import com.example.ui.components.SIM_ICON_OPTIONS
import com.example.ui.components.simColorFor

@Composable
internal fun KeypadSimMiniPicker(
    title: String,
    selectedColorHex: String,
    selectedIconName: String,
    fallbackSlot: Int,
    chipColors: SelectableChipColors,
    onColorPick: (String) -> Unit,
    onIconPick: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            items(SIM_COLOR_OPTIONS, key = { it.first }) { (hex, label) ->
                val color = simColorFor(hex, fallbackSlot)
                val selected = selectedColorHex.equals(hex, ignoreCase = true)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .semantics { contentDescription = label }
                        .clickable { onColorPick(hex) },
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (selected) 3.dp else 0.dp,
                                color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                shape = CircleShape,
                            ),
                    )
                }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(SIM_ICON_OPTIONS, key = { it.key }) { opt ->
                val sel = selectedIconName == opt.key
                FilterChip(
                    selected = sel,
                    onClick = { onIconPick(opt.key) },
                    leadingIcon = { Icon(opt.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(opt.labelAr, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium) },
                    shape = RoundedCornerShape(50),
                    border = null,
                    colors = chipColors,
                )
            }
        }
    }
}
