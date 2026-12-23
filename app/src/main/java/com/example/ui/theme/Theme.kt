package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val AuraLiquidGoldColorScheme = darkColorScheme(
    primary = PrimaryGold,
    onPrimary = OnPrimaryObsidian,
    primaryContainer = ImperialGold,
    onPrimaryContainer = OnPrimaryDarkGold,
    secondary = EmeraldSecondary,
    onSecondary = OnEmerald,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = TextPrimary,
    tertiary = CrimsonSoft,
    onTertiary = ColorTokens.OnTertiary,
    tertiaryContainer = CrimsonAlert,
    onTertiaryContainer = TextPrimary,
    background = ObsidianCanvas,
    onBackground = TextOnSurface,
    surface = SurfaceObsidian,
    onSurface = TextOnSurface,
    surfaceVariant = SurfaceHighest,
    onSurfaceVariant = TextWarmVariant,
    surfaceContainerLowest = SurfaceLowest,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = SurfaceBase,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = SurfaceHighest,
    outline = OutlineMuted,
    outlineVariant = OutlineVariantDark,
    error = CrimsonAlert,
    onError = TextPrimary,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerLight,
    surfaceTint = ChampagneGold
)

private object ColorTokens {
    val OnTertiary = androidx.compose.ui.graphics.Color(0xFF68000A)
}

val AuraShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun PersonalProTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = AuraLiquidGoldColorScheme,
        typography = AuraTypography,
        shapes = AuraShapes,
        content = content
    )
}
