package com.foodtracker.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** The dashboard look from the spec. Fixed palette, no dynamic colors. */
data class AppPalette(
    val isDark: Boolean,
    val background: Color,
    val panel: Color,
    val border: Color,
    val title: Color,
    val headline: Color,
    val secondary: Color,
    /** Empty grid cell: one step off the panel color. Every shade mixes from this. */
    val emptyCell: Color,
    val gridline: Color,
)

val DarkPalette = AppPalette(
    isDark = true,
    background = Color(0xFF0E1A2B),
    panel = Color(0xFF13233A),
    border = Color(0xFF2A3B55),
    title = Color(0xFFF2B84B),
    headline = Color.White,
    secondary = Color(0xFF9FB0C8),
    emptyCell = Color(0xFF1E3550),
    gridline = Color(0xFF7D8BA0),
)

val LightPalette = AppPalette(
    isDark = false,
    background = Color(0xFFF6F7F9),
    panel = Color.White,
    border = Color(0xFFDDE1E7),
    title = Color(0xFFA86B00),
    headline = Color(0xFF111418),
    secondary = Color(0xFF5A6472),
    emptyCell = Color(0xFFE9EDF2),
    gridline = Color(0xFF8A94A3),
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

@Composable
fun FoodTrackerTheme(content: @Composable () -> Unit) {
    val p = if (isSystemInDarkTheme()) DarkPalette else LightPalette
    val scheme = if (p.isDark) {
        darkColorScheme(
            primary = p.title, onPrimary = p.background,
            background = p.background, onBackground = p.headline,
            surface = p.panel, onSurface = p.headline,
            surfaceVariant = p.emptyCell, onSurfaceVariant = p.secondary,
            outline = p.border,
            inverseSurface = p.headline, inverseOnSurface = p.background, inversePrimary = p.title,
        )
    } else {
        lightColorScheme(
            primary = p.title, onPrimary = Color.White,
            background = p.background, onBackground = p.headline,
            surface = p.panel, onSurface = p.headline,
            surfaceVariant = p.emptyCell, onSurfaceVariant = p.secondary,
            outline = p.border,
            inverseSurface = Color(0xFF1F2630), inverseOnSurface = Color.White, inversePrimary = Color(0xFFF2B84B),
        )
    }
    val base = Typography()
    val typography = base.copy(
        bodyLarge = base.bodyLarge.copy(fontSize = 16.sp),
        bodyMedium = base.bodyMedium.copy(fontSize = 16.sp),
        labelLarge = base.labelLarge.copy(fontSize = 16.sp),
    )
    CompositionLocalProvider(LocalPalette provides p) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}

/** Small all-caps section title in amber-gold. */
@Composable
fun sectionTitleStyle(): TextStyle = TextStyle(
    color = LocalPalette.current.title,
    fontSize = 13.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 1.2.sp,
)
