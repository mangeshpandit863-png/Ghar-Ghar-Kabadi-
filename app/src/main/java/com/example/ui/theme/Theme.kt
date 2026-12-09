package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KabadiLightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = PureWhite,
    primaryContainer = FreshMint,
    onPrimaryContainer = ForestGreen,
    secondary = EcoGreen,
    onSecondary = PureWhite,
    secondaryContainer = SoftMintSurface,
    onSecondaryContainer = DeepInk,
    tertiary = BrightLeaf,
    onTertiary = PureWhite,
    background = PageCanvas,
    onBackground = DeepInk,
    surface = PureWhite,
    onSurface = DeepInk,
    surfaceVariant = SoftMintSurface,
    onSurfaceVariant = MutedSage,
    outline = OutlineSage,
    error = RejectRedFg,
    onError = PureWhite,
    errorContainer = RejectRedBg,
    onErrorContainer = RejectRedFg
)

private val KabadiDarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkSurfaceVariant,
    onPrimaryContainer = DarkText,
    secondary = BrightLeaf,
    onSecondary = PureWhite,
    secondaryContainer = DarkCard,
    onSecondaryContainer = DarkText,
    background = DarkCanvas,
    onBackground = DarkText,
    surface = DarkCard,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = OutlineSage,
    outline = MutedSage,
    error = RejectRedBg,
    onError = RejectRedFg
)

val KabadiShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KabadiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) KabadiDarkColorScheme else KabadiLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = KabadiTypography,
        shapes = KabadiShapes,
        content = content
    )
}
