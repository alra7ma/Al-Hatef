package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected as semanticsSelected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppTab
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AlHatefBottomBar(
    items: List<Triple<AppTab, ImageVector, ImageVector>>,
    selectedTab: AppTab,
    onSelect: (AppTab) -> Unit,
    onMoveTab: ((AppTab, Int) -> Unit)? = null,
) {
    val labelSp = when {
        items.size >= 7 -> 9.sp
        items.size == 6 -> 10.sp
        else -> 11.sp
    }
    var movingTab by remember { mutableStateOf<AppTab?>(null) }
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val latestOnSelect by rememberUpdatedState(onSelect)
    LaunchedEffect(items) {
        if (movingTab != null && items.none { it.first == movingTab }) {
            movingTab = null
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars)) {
            AnimatedVisibility(visible = movingTab != null && onMoveTab != null) {
                val active = movingTab
                if (active != null && onMoveTab != null) {
                    val idx = items.indexOfFirst { it.first == active }
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                "نقل تبويب «${active.labelAr}»",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // In RTL: right arrow moves visually earlier (-1), left arrow moves visually later (+1)
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onMoveTab(active, -1)
                                    },
                                    enabled = idx > 0,
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "تحريك لليمين")
                                }
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onMoveTab(active, +1)
                                    },
                                    enabled = idx in 0 until items.lastIndex,
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "تحريك لليسار")
                                }
                                IconButton(onClick = { movingTab = null }) {
                                    Icon(Icons.Default.Check, contentDescription = "تم")
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), thickness = 0.5.dp)
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 2.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { (tab, filledIcon, outlinedIcon) ->
                    val selected = selectedTab == tab
                    val isMoving = movingTab == tab
                    val pillColor by animateColorAsState(
                        targetValue = when {
                            isMoving -> MaterialTheme.colorScheme.tertiaryContainer
                            selected -> MaterialTheme.colorScheme.primaryContainer
                            else -> Color.Transparent
                        },
                        label = "nav_pill_${tab.name}",
                    )
                    val contentColor by animateColorAsState(
                        targetValue = when {
                            isMoving -> MaterialTheme.colorScheme.onTertiaryContainer
                            selected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        label = "nav_tint_${tab.name}",
                    )
                    val pillHorizontalPad by animateDpAsState(
                        targetValue = when {
                            selected || isMoving -> if (items.size >= 7) 10.dp else 14.dp
                            else -> if (items.size >= 7) 4.dp else 6.dp
                        },
                        label = "nav_pad_${tab.name}",
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .semantics {
                                role = Role.Tab
                                semanticsSelected = selected
                                contentDescription = tab.labelAr
                                onClick(label = tab.labelAr) {
                                    if (movingTab != null) movingTab = tab
                                    else latestOnSelect(tab)
                                    true
                                }
                            }
                            .then(
                                if (isMoving) Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                                else Modifier
                            )
                            .pointerInput(tab, onMoveTab) {
                                detectTapGestures(
                                    onTap = {
                                        if (movingTab != null) movingTab = tab
                                        else latestOnSelect(tab)
                                    },
                                    onPress = {
                                        if (onMoveTab == null) return@detectTapGestures
                                        val longJob = scope.launch {
                                            delay(2000L)
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            movingTab = tab
                                        }
                                        try {
                                            awaitRelease()
                                        } finally {
                                            longJob.cancel()
                                        }
                                    }
                                )
                            }
                            .padding(vertical = 4.dp)
                            .testTag("nav_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .height(28.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(pillColor)
                                .padding(horizontal = pillHorizontalPad),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (selected) filledIcon else outlinedIcon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(if (items.size >= 7) 20.dp else 22.dp),
                            )
                        }
                        Text(
                            text = tab.labelAr,
                            fontSize = labelSp,
                            fontWeight = if (selected || isMoving) FontWeight.Bold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }
        }
    }
}
