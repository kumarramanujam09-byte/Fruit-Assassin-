package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FruitAssassinColorScheme = darkColorScheme(
    primary = ImperialGold,
    onPrimary = DojoObsidian,
    primaryContainer = DeepBronze,
    onPrimaryContainer = IvoryText,
    secondary = NeonEmerald,
    onSecondary = DojoObsidian,
    secondaryContainer = DojoPanelWood,
    onSecondaryContainer = IvoryText,
    tertiary = CrimsonBlade,
    onTertiary = IvoryText,
    background = DojoObsidian,
    onBackground = IvoryText,
    surface = DojoDarkWood,
    onSurface = IvoryText,
    surfaceVariant = DojoWarmWood,
    onSurfaceVariant = MutedSand,
    outline = BurnishedGold
)

val FruitAssassinShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun FruitAssassinTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FruitAssassinColorScheme,
        typography = FruitAssassinTypography,
        shapes = FruitAssassinShapes,
        content = content
    )
}
