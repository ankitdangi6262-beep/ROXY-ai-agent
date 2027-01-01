package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.model.ThemeAccent

@Immutable
data class RoxyAccentPalette(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val primaryContainer: Color,
    val borderGlow: Color,
)

val LocalRoxyAccents = staticCompositionLocalOf {
    RoxyAccentPalette(
        primary = CyanPulse,
        secondary = ElectricBlue,
        tertiary = NebulaViolet,
        primaryContainer = Color(0xFF0A2E3A),
        borderGlow = Color(0x5522D3EE),
    )
}

fun accentPaletteFor(accent: ThemeAccent): RoxyAccentPalette = when (accent) {
    ThemeAccent.CYAN -> RoxyAccentPalette(
        primary = CyanPulse,
        secondary = ElectricBlue,
        tertiary = NebulaViolet,
        primaryContainer = Color(0xFF0B2E3D),
        borderGlow = Color(0x6622D3EE),
    )
    ThemeAccent.VIOLET -> RoxyAccentPalette(
        primary = NebulaViolet,
        secondary = CyanPulse,
        tertiary = ElectricBlue,
        primaryContainer = Color(0xFF281242),
        borderGlow = Color(0x66A855F7),
    )
    ThemeAccent.BLUE -> RoxyAccentPalette(
        primary = ElectricBlue,
        secondary = CyanPulse,
        tertiary = NebulaViolet,
        primaryContainer = Color(0xFF0F254A),
        borderGlow = Color(0x663B82F6),
    )
}

val RoxyShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun RoxyTheme(
    accent: ThemeAccent = ThemeAccent.CYAN,
    content: @Composable () -> Unit,
) {
    val palette = accentPaletteFor(accent)
    val colorScheme = darkColorScheme(
        primary = palette.primary,
        onPrimary = VoidBackground,
        primaryContainer = palette.primaryContainer,
        onPrimaryContainer = TextPrimary,
        secondary = palette.secondary,
        onSecondary = VoidBackground,
        secondaryContainer = VoidSurfaceElevated,
        onSecondaryContainer = TextPrimary,
        tertiary = palette.tertiary,
        onTertiary = VoidBackground,
        background = VoidBackground,
        onBackground = TextPrimary,
        surface = VoidSurface,
        onSurface = TextPrimary,
        surfaceVariant = VoidSurfaceElevated,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = VoidBackground,
        surfaceContainerLow = Color(0xFF09101E),
        surfaceContainer = VoidSurface,
        surfaceContainerHigh = VoidSurfaceElevated,
        surfaceContainerHighest = Color(0xFF1A2742),
        outline = VoidCardBorder,
        outlineVariant = Color(0xFF172238),
        error = StatusError,
        onError = TextPrimary,
    )

    CompositionLocalProvider(LocalRoxyAccents provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RoxyTypography,
            shapes = RoxyShapes,
            content = content,
        )
    }
}
