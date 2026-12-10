package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkTechColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF021A2C),
    primaryContainer = DeepCyanContainer,
    onPrimaryContainer = BrightSkyCyan,
    secondary = CobaltBlue,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = RoyalBlueContainer,
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = VerdictVerified,
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = VerdictVerifiedBg,
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = DeepNavyBackground,
    onBackground = SoftIceText,
    surface = MidnightNavySurface,
    onSurface = SoftIceText,
    surfaceVariant = ElevatedNavyContainer,
    onSurfaceVariant = MutedSlateText,
    surfaceContainerLowest = DeepNavyBackground,
    surfaceContainerLow = MidnightNavySurface,
    surfaceContainer = ElevatedNavyContainer,
    surfaceContainerHigh = HighNavyContainer,
    surfaceContainerHighest = HighestNavyContainer,
    outline = OutlineNavy,
    outlineVariant = OutlineSubtleNavy,
    error = VerdictLikelyFalse,
    onError = Color(0xFFFFFFFF),
    errorContainer = VerdictLikelyFalseBg,
    onErrorContainer = Color(0xFFFECACA)
)

private val LightTechColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = Color(0xFF047857),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBackground,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceVariant,
    outline = LightOutline,
    outlineVariant = Color(0xFFD5E1F0),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

val TechShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FakeNewsDetectorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkTechColorScheme else LightTechColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = TechShapes,
        content = content
    )
}
