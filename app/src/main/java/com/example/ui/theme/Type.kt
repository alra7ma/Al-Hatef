package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.example.R

private val TightPlatformStyle = PlatformTextStyle(includeFontPadding = false)
private val TightLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

val CairoFontFamily = FontFamily(
    Font(R.font.cairo, FontWeight.Normal),
    Font(R.font.cairo, FontWeight.Medium),
    Font(R.font.cairo, FontWeight.SemiBold),
    Font(R.font.cairo, FontWeight.Bold),
    Font(R.font.cairo, FontWeight.ExtraBold),
)

val TajawalFontFamily = FontFamily(
    Font(R.font.tajawal, FontWeight.Normal),
    Font(R.font.tajawal, FontWeight.Medium),
    Font(R.font.tajawal, FontWeight.Bold),
)

fun buildAlHatefTypography(scale: Float = 1f): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (36f * scale).sp,
        lineHeight = (42f * scale).sp,
        platformStyle = TightPlatformStyle,
        lineHeightStyle = TightLineHeightStyle,
    ),
    displayMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (28f * scale).sp,
        lineHeight = (34f * scale).sp,
        platformStyle = TightPlatformStyle,
        lineHeightStyle = TightLineHeightStyle,
    ),
    displaySmall = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (26f * scale).sp,
        lineHeight = (32f * scale).sp,
        platformStyle = TightPlatformStyle,
        lineHeightStyle = TightLineHeightStyle,
    ),
    headlineLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = (26f * scale).sp,
        lineHeight = (32f * scale).sp,
        platformStyle = TightPlatformStyle,
        lineHeightStyle = TightLineHeightStyle,
    ),
    headlineMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (24f * scale).sp,
        lineHeight = (30f * scale).sp,
        platformStyle = TightPlatformStyle,
        lineHeightStyle = TightLineHeightStyle,
    ),
    headlineSmall = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (20f * scale).sp,
        lineHeight = (25f * scale).sp,
        platformStyle = TightPlatformStyle,
        lineHeightStyle = TightLineHeightStyle,
    ),
    titleLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = (18f * scale).sp,
        lineHeight = (23f * scale).sp,
        platformStyle = TightPlatformStyle,
        lineHeightStyle = TightLineHeightStyle,
    ),
    titleMedium = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (16f * scale).sp,
        lineHeight = (20f * scale).sp,
        platformStyle = TightPlatformStyle,
        lineHeightStyle = TightLineHeightStyle,
    ),
    titleSmall = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (14f * scale).sp,
        lineHeight = (18f * scale).sp,
        platformStyle = TightPlatformStyle,
        lineHeightStyle = TightLineHeightStyle,
    ),
    bodyLarge = TextStyle(
        fontFamily = TajawalFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (16f * scale).sp,
        lineHeight = (21f * scale).sp,
        platformStyle = TightPlatformStyle,
        lineHeightStyle = TightLineHeightStyle,
    ),
    bodyMedium = TextStyle(
        fontFamily = TajawalFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (14f * scale).sp,
        lineHeight = (19f * scale).sp,
        platformStyle = TightPlatformStyle,
        lineHeightStyle = TightLineHeightStyle,
    ),
    bodySmall = TextStyle(
        fontFamily = TajawalFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = (12f * scale).sp,
        lineHeight = (15f * scale).sp,
        platformStyle = TightPlatformStyle,
        lineHeightStyle = TightLineHeightStyle,
    ),
    labelLarge = TextStyle(
        fontFamily = CairoFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (14f * scale).sp,
        lineHeight = (18f * scale).sp,
        platformStyle = TightPlatformStyle,
        lineHeightStyle = TightLineHeightStyle,
    ),
    labelMedium = TextStyle(
        fontFamily = TajawalFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (12f * scale).sp,
        lineHeight = (15f * scale).sp,
        platformStyle = TightPlatformStyle,
        lineHeightStyle = TightLineHeightStyle,
    ),
    labelSmall = TextStyle(
        fontFamily = TajawalFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (11f * scale).sp,
        lineHeight = (13.5f * scale).sp,
        platformStyle = TightPlatformStyle,
        lineHeightStyle = TightLineHeightStyle,
    ),
)
