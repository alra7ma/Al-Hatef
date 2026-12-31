package com.example.ui.theme

import android.app.Activity
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.AppThemeMode

private val SalmonLightScheme = lightColorScheme(
    primary = SalmonDeep,
    onPrimary = Color.White,
    primaryContainer = SalmonContainerLight,
    onPrimaryContainer = SalmonOnContainerLight,
    secondary = SalmonPrimary,
    onSecondary = Color.White,
    secondaryContainer = SalmonSoft,
    onSecondaryContainer = EspressoInk,
    tertiary = SimTwoColor,
    onTertiary = Color.White,
    background = CreamBackground,
    onBackground = EspressoInk,
    surface = CreamSurface,
    onSurface = EspressoInk,
    surfaceVariant = CreamSurfaceContainer,
    onSurfaceVariant = EspressoMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = CreamSurfaceLow,
    surfaceContainer = CreamSurfaceContainer,
    surfaceContainerHigh = CreamSurfaceHigh,
    surfaceContainerHighest = Color(0xFFEDD2C8),
    outline = WarmOutline,
    outlineVariant = WarmOutlineSubtle,
    error = CallMissedRed,
    onError = Color.White,
)

private val SalmonDarkScheme = darkColorScheme(
    primary = SalmonPrimaryDark,
    onPrimary = SalmonOnPrimaryDark,
    primaryContainer = SalmonContainerDark,
    onPrimaryContainer = SalmonContainerLight,
    secondary = SalmonPrimary,
    onSecondary = ObsidianBackground,
    secondaryContainer = Color(0xFF3E221B),
    onSecondaryContainer = DarkInk,
    tertiary = Color(0xFF7FD5C9),
    onTertiary = Color(0xFF003731),
    background = ObsidianBackground,
    onBackground = DarkInk,
    surface = ObsidianSurface,
    onSurface = DarkInk,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = DarkMuted,
    surfaceContainerLowest = Color(0xFF0E0908),
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = Color(0xFF221815),
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = Color(0xFF362824),
    outline = DarkOutline,
    outlineVariant = Color(0xFF382A26),
    error = Color(0xFFFF897D),
    onError = Color(0xFF561E19),
)

private val AmoledDarkScheme = SalmonDarkScheme.copy(
    background = AmoledBlack,
    surface = AmoledBlack,
    surfaceContainerLowest = AmoledBlack,
    surfaceContainerLow = AmoledSurface,
    surfaceContainer = Color(0xFF141414),
    surfaceContainerHigh = AmoledSurfaceHigh,
    surfaceContainerHighest = Color(0xFF262626),
)

private val EmeraldLightScheme = SalmonLightScheme.copy(
    primary = EmeraldPrimary,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = Color(0xFF002D22),
    secondary = Color(0xFF2CA58D),
    secondaryContainer = Color(0xFFE4F7F1),
    background = Color(0xFFF6FCF9),
    surface = Color(0xFFFAFEFC),
    surfaceVariant = Color(0xFFE4F1EC),
    surfaceContainerLow = Color(0xFFEEF7F3),
    surfaceContainer = Color(0xFFE4F1EC),
    surfaceContainerHigh = Color(0xFFD9EAE4),
    surfaceContainerHighest = Color(0xFFCDE2DA),
    outline = Color(0xFF6B857B),
    outlineVariant = Color(0xFFBDD4CB),
)

private val OceanLightScheme = SalmonLightScheme.copy(
    primary = OceanPrimary,
    primaryContainer = OceanSoft,
    onPrimaryContainer = Color(0xFF0D2B52),
    secondary = Color(0xFF3C82CF),
    secondaryContainer = Color(0xFFE7F1FF),
    background = Color(0xFFF6F9FE),
    surface = Color(0xFFFAFCFF),
    surfaceVariant = Color(0xFFE3ECF8),
    surfaceContainerLow = Color(0xFFEDF3FB),
    surfaceContainer = Color(0xFFE3ECF8),
    surfaceContainerHigh = Color(0xFFD7E4F5),
    surfaceContainerHighest = Color(0xFFCADAEF),
    outline = Color(0xFF687A91),
    outlineVariant = Color(0xFFBACBE0),
)

private val GoldDarkScheme = SalmonDarkScheme.copy(
    primary = RoyalGoldDark,
    onPrimary = Color(0xFF3B2B00),
    primaryContainer = Color(0xFF543E00),
    onPrimaryContainer = RoyalGoldSoft,
    secondary = RoyalGoldPrimary,
    secondaryContainer = Color(0xFF362A0F),
    background = Color(0xFF12100B),
    surface = Color(0xFF18150E),
    surfaceVariant = Color(0xFF2B2519),
    surfaceContainerLowest = Color(0xFF0D0B07),
    surfaceContainerLow = Color(0xFF18150E),
    surfaceContainer = Color(0xFF211C13),
    surfaceContainerHigh = Color(0xFF2B2519),
    surfaceContainerHighest = Color(0xFF362F21),
    outline = Color(0xFF8C7C5C),
    outlineVariant = Color(0xFF423827),
)

private val HighContrastLightScheme = SalmonLightScheme.copy(
    primary = Color(0xFF9C2F18),
    background = Color.White,
    surface = Color.White,
    onBackground = Color.Black,
    onSurface = Color.Black,
    outline = Color(0xFF4A332C),
)

val AlHatefShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun AlHatefTheme(
    themeMode: AppThemeMode = AppThemeMode.SALMON_LIGHT,
    fontScale: Float = 1f,
    highContrast: Boolean = false,
    elderlyMode: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val scheme: ColorScheme = when {
        highContrast -> HighContrastLightScheme
        themeMode == AppThemeMode.SYSTEM -> if (systemDark) SalmonDarkScheme else SalmonLightScheme
        themeMode == AppThemeMode.SALMON_LIGHT -> SalmonLightScheme
        themeMode == AppThemeMode.SALMON_DARK -> SalmonDarkScheme
        themeMode == AppThemeMode.AMOLED -> AmoledDarkScheme
        themeMode == AppThemeMode.EMERALD -> EmeraldLightScheme
        themeMode == AppThemeMode.OCEAN -> OceanLightScheme
        themeMode == AppThemeMode.ROYAL_GOLD -> GoldDarkScheme
        themeMode == AppThemeMode.DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (systemDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        else -> SalmonLightScheme
    }

    val isDark = !highContrast && when (themeMode) {
        AppThemeMode.SYSTEM, AppThemeMode.DYNAMIC -> systemDark
        AppThemeMode.SALMON_DARK, AppThemeMode.AMOLED, AppThemeMode.ROYAL_GOLD -> true
        else -> false
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = generateSequence(view.context) { (it as? ContextWrapper)?.baseContext }
                .filterIsInstance<Activity>()
                .firstOrNull() ?: return@SideEffect
            val window = activity.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !isDark
            controller.isAppearanceLightNavigationBars = !isDark
        }
    }

    val effectiveScale = if (elderlyMode) maxOf(fontScale, 1.22f) else fontScale.coerceIn(0.80f, 1.40f)
    val typography = remember(effectiveScale) { buildAlHatefTypography(effectiveScale) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            shapes = AlHatefShapes,
            content = content,
        )
    }
}
