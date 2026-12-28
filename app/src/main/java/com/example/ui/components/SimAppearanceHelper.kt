package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.graphics.toColorInt
import com.example.ui.theme.SimOneColor
import com.example.ui.theme.SimTwoColor

data class SimIconOption(val key: String, val labelAr: String, val icon: ImageVector)

val SIM_ICON_OPTIONS = listOf(
    SimIconOption("SIM", "شريحة", Icons.Default.SimCard),
    SimIconOption("PHONE", "هاتف", Icons.Default.PhoneAndroid),
    SimIconOption("WORK", "عمل", Icons.Default.Work),
    SimIconOption("HOME", "منزل", Icons.Default.Home),
    SimIconOption("STAR", "نجمة", Icons.Default.Star),
    SimIconOption("BIZ", "شركة", Icons.Default.Business),
    SimIconOption("GLOBE", "دولي", Icons.Default.Public),
    SimIconOption("HEART", "قلب", Icons.Default.Favorite),
)

val SIM_COLOR_OPTIONS = listOf(
    "#1E88E5" to "أزرق",
    "#00897B" to "تركواز",
    "#E53935" to "أحمر",
    "#FB8C00" to "برتقالي",
    "#8E24AA" to "بنفسجي",
    "#43A047" to "أخضر",
    "#D81B60" to "وردي",
    "#546E7A" to "رمادي",
)

fun simIconFor(name: String): ImageVector =
    SIM_ICON_OPTIONS.firstOrNull { it.key == name }?.icon ?: Icons.Default.SimCard

fun simColorFor(hex: String, fallbackSlot: Int): Color =
    runCatching { Color(hex.toColorInt()) }
        .getOrDefault(if (fallbackSlot == 2) SimTwoColor else SimOneColor)
