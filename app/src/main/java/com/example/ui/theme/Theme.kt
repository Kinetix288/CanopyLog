package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.data.model.AccentPalette
import com.example.data.model.ThemeMode

data class CanopySemanticColors(
    val isLight: Boolean,
    val border: Color,
    val cardSurface: Color,
    val subtleSurface: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val hydro: Color,
    val warning: Color,
    val alert: Color
)

val LocalCanopyColors = staticCompositionLocalOf {
    CanopySemanticColors(
        isLight = false,
        border = DarkBorder,
        cardSurface = DarkSurfaceElevated,
        subtleSurface = DarkSurface,
        textPrimary = DarkTextPrimary,
        textSecondary = DarkTextSecondary,
        textMuted = DarkTextMuted,
        hydro = HydroCyan,
        warning = AmberWarm,
        alert = CoralError
    )
}

@Composable
fun CanopyLogTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentPalette: AccentPalette = AccentPalette.SAGE,
    darkCycleSafeMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val isLight = !darkCycleSafeMode && themeMode == ThemeMode.LIGHT

    val primaryColor = if (darkCycleSafeMode) {
        NightSafePrimary
    } else {
        when (accentPalette) {
            AccentPalette.SAGE -> if (isLight) SageAccentLight else SageAccentDark
            AccentPalette.EMERALD -> if (isLight) EmeraldAccentLight else EmeraldAccentDark
            AccentPalette.SLATE -> if (isLight) SlateAccentLight else SlateAccentDark
            AccentPalette.AMBER -> if (isLight) AmberAccentLight else AmberAccentDark
            AccentPalette.MONOCHROME -> if (isLight) MonoAccentLight else MonoAccentDark
        }
    }

    val onPrimaryColor = when {
        darkCycleSafeMode -> Color(0xFF1A0404)
        isLight -> Color.White
        else -> Color(0xFF0A140F)
    }
    val primaryContainer = primaryColor.copy(alpha = if (isLight) 0.14f else 0.16f)
    val onPrimaryContainer = primaryColor

    val colorScheme = when {
        darkCycleSafeMode -> darkColorScheme(
            primary = NightSafePrimary,
            onPrimary = onPrimaryColor,
            primaryContainer = NightSafePrimary.copy(alpha = 0.18f),
            onPrimaryContainer = NightSafeTextPrimary,
            secondary = NightSafeWarning,
            onSecondary = Color(0xFF1F0904),
            secondaryContainer = NightSafeWarning.copy(alpha = 0.16f),
            onSecondaryContainer = NightSafeTextPrimary,
            tertiary = NightSafeWarning,
            onTertiary = Color(0xFF1F0904),
            error = NightSafeAlert,
            onError = Color(0xFF200404),
            background = NightSafeBg,
            onBackground = NightSafeTextPrimary,
            surface = NightSafeSurface,
            onSurface = NightSafeTextPrimary,
            surfaceVariant = NightSafeSurfaceElevated,
            onSurfaceVariant = NightSafeTextSecondary,
            surfaceContainerLowest = NightSafeBg,
            surfaceContainerLow = NightSafeSurface,
            surfaceContainer = NightSafeSurfaceElevated,
            surfaceContainerHigh = NightSafeSurfaceHigh,
            outline = NightSafeBorder,
            outlineVariant = NightSafeBorder.copy(alpha = 0.7f)
        )
        themeMode == ThemeMode.LIGHT -> lightColorScheme(
            primary = primaryColor,
            onPrimary = onPrimaryColor,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = HydroCyanLight,
            onSecondary = Color.White,
            secondaryContainer = HydroCyanLight.copy(alpha = 0.12f),
            onSecondaryContainer = HydroCyanLight,
            tertiary = AmberAccentLight,
            onTertiary = Color.White,
            error = CoralErrorLight,
            onError = Color.White,
            background = LightBg,
            onBackground = LightTextPrimary,
            surface = LightSurface,
            onSurface = LightTextPrimary,
            surfaceVariant = LightSurfaceHigh,
            onSurfaceVariant = LightTextSecondary,
            surfaceContainerLowest = LightBg,
            surfaceContainerLow = LightSurface,
            surfaceContainer = LightSurfaceElevated,
            surfaceContainerHigh = LightSurfaceHigh,
            outline = LightBorder,
            outlineVariant = LightBorder.copy(alpha = 0.7f)
        )
        themeMode == ThemeMode.OLED_BLACK -> darkColorScheme(
            primary = primaryColor,
            onPrimary = onPrimaryColor,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = HydroCyan,
            onSecondary = Color(0xFF062033),
            secondaryContainer = HydroCyan.copy(alpha = 0.14f),
            onSecondaryContainer = HydroCyan,
            tertiary = AmberWarm,
            onTertiary = Color(0xFF2A1802),
            error = CoralError,
            onError = Color(0xFF2B0808),
            background = OledBg,
            onBackground = DarkTextPrimary,
            surface = OledSurface,
            onSurface = DarkTextPrimary,
            surfaceVariant = OledSurfaceElevated,
            onSurfaceVariant = DarkTextSecondary,
            surfaceContainerLowest = OledBg,
            surfaceContainerLow = OledSurface,
            surfaceContainer = OledSurfaceElevated,
            surfaceContainerHigh = OledSurfaceHigh,
            outline = OledBorder,
            outlineVariant = OledBorder.copy(alpha = 0.7f)
        )
        else -> darkColorScheme(
            primary = primaryColor,
            onPrimary = onPrimaryColor,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            secondary = HydroCyan,
            onSecondary = Color(0xFF062033),
            secondaryContainer = HydroCyan.copy(alpha = 0.14f),
            onSecondaryContainer = HydroCyan,
            tertiary = AmberWarm,
            onTertiary = Color(0xFF2A1802),
            error = CoralError,
            onError = Color(0xFF2B0808),
            background = DarkBg,
            onBackground = DarkTextPrimary,
            surface = DarkSurface,
            onSurface = DarkTextPrimary,
            surfaceVariant = DarkSurfaceElevated,
            onSurfaceVariant = DarkTextSecondary,
            surfaceContainerLowest = DarkBg,
            surfaceContainerLow = DarkSurface,
            surfaceContainer = DarkSurfaceElevated,
            surfaceContainerHigh = DarkSurfaceHigh,
            outline = DarkBorder,
            outlineVariant = DarkBorder.copy(alpha = 0.7f)
        )
    }

    val semanticColors = when {
        darkCycleSafeMode -> CanopySemanticColors(
            isLight = false,
            border = NightSafeBorder,
            cardSurface = NightSafeSurfaceElevated,
            subtleSurface = NightSafeSurface,
            textPrimary = NightSafeTextPrimary,
            textSecondary = NightSafeTextSecondary,
            textMuted = NightSafeTextMuted,
            hydro = NightSafePrimary,
            warning = NightSafeWarning,
            alert = NightSafeAlert
        )
        themeMode == ThemeMode.LIGHT -> CanopySemanticColors(
            isLight = true,
            border = LightBorder,
            cardSurface = LightSurface,
            subtleSurface = LightSurfaceHigh,
            textPrimary = LightTextPrimary,
            textSecondary = LightTextSecondary,
            textMuted = LightTextMuted,
            hydro = HydroCyanLight,
            warning = AmberAccentLight,
            alert = CoralErrorLight
        )
        themeMode == ThemeMode.OLED_BLACK -> CanopySemanticColors(
            isLight = false,
            border = OledBorder,
            cardSurface = OledSurfaceElevated,
            subtleSurface = OledSurface,
            textPrimary = DarkTextPrimary,
            textSecondary = DarkTextSecondary,
            textMuted = DarkTextMuted,
            hydro = HydroCyan,
            warning = AmberWarm,
            alert = CoralError
        )
        else -> CanopySemanticColors(
            isLight = false,
            border = DarkBorder,
            cardSurface = DarkSurfaceElevated,
            subtleSurface = DarkSurface,
            textPrimary = DarkTextPrimary,
            textSecondary = DarkTextSecondary,
            textMuted = DarkTextMuted,
            hydro = HydroCyan,
            warning = AmberWarm,
            alert = CoralError
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = isLight
                    isAppearanceLightNavigationBars = isLight
                }
            }
        }
    }

    CompositionLocalProvider(LocalCanopyColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
