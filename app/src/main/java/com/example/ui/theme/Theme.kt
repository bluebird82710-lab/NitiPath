package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = AntiqueGoldBright,
    onPrimary = InkNavyDeep,
    primaryContainer = InkNavyLight,
    onPrimaryContainer = IvoryText,
    secondary = AntiqueGold,
    onSecondary = InkNavyDeep,
    secondaryContainer = SlateElevated,
    onSecondaryContainer = AntiqueGoldBright,
    tertiary = PibEmerald,
    onTertiary = IvoryText,
    background = SlateNight,
    onBackground = IvoryText,
    surface = SlateSurface,
    onSurface = IvoryText,
    surfaceVariant = SlateElevated,
    onSurfaceVariant = IvoryMuted,
    outline = HairlineDark,
    outlineVariant = SlateElevated,
    error = ErrorCrimson,
    onError = IvoryText
)

private val LightColorScheme = lightColorScheme(
    primary = InkNavy,
    onPrimary = PaperWhite,
    primaryContainer = AntiqueGoldSoft,
    onPrimaryContainer = InkNavyDeep,
    secondary = AntiqueGold,
    onSecondary = PaperWhite,
    secondaryContainer = ParchmentContainer,
    onSecondaryContainer = InkNavy,
    tertiary = PibEmerald,
    onTertiary = PaperWhite,
    background = Parchment,
    onBackground = InkText,
    surface = PaperWhite,
    onSurface = InkText,
    surfaceVariant = ParchmentContainer,
    onSurfaceVariant = InkMuted,
    outline = HairlineLight,
    outlineVariant = ParchmentContainer,
    error = ErrorCrimson,
    onError = PaperWhite
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun NitiPathTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
