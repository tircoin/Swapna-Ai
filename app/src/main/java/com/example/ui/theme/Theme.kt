package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SwapnaDarkColorScheme = darkColorScheme(
    primary = AntiqueGold,
    onPrimary = MidnightAbyss,
    primaryContainer = Color(0xFF332914),
    onPrimaryContainer = BrightGold,
    secondary = CalmSapphire,
    onSecondary = MidnightAbyss,
    secondaryContainer = SoftMoonGlow,
    onSecondaryContainer = StarlightCream,
    tertiary = AuspiciousEmerald,
    onTertiary = MidnightAbyss,
    background = DeepNavy,
    onBackground = StarlightCream,
    surface = CelestialIndigo,
    onSurface = StarlightCream,
    surfaceVariant = VelvetSurface,
    onSurfaceVariant = MistLavender,
    outline = GlassBorderGold,
    outlineVariant = GlassBorderSubtle,
    error = CautionCoral,
    onError = MidnightAbyss
)

private val SwapnaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun SwapnaAITheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SwapnaDarkColorScheme,
        typography = SwapnaTypography,
        shapes = SwapnaShapes,
        content = content
    )
}
