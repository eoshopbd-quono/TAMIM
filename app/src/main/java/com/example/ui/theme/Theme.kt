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

private val QuonoLightColorScheme = lightColorScheme(
    primary = QuonoOrange,
    onPrimary = QuonoWhite,
    primaryContainer = QuonoOrangeSoft,
    onPrimaryContainer = QuonoOrangeDark,
    secondary = QuonoInk,
    onSecondary = QuonoWhite,
    secondaryContainer = QuonoSurfaceVariantLight,
    onSecondaryContainer = QuonoInk,
    tertiary = QuonoEmerald,
    onTertiary = QuonoWhite,
    tertiaryContainer = QuonoEmeraldSoft,
    onTertiaryContainer = Color(0xFF065F46),
    background = QuonoBackgroundLight,
    onBackground = QuonoInk,
    surface = QuonoWhite,
    onSurface = QuonoInk,
    surfaceVariant = QuonoSurfaceVariantLight,
    onSurfaceVariant = QuonoSlate,
    outline = QuonoBorder,
    outlineVariant = QuonoBorder,
    error = QuonoCrimson,
    onError = QuonoWhite,
    errorContainer = QuonoCrimsonSoft,
    onErrorContainer = Color(0xFF991B1B)
)

private val QuonoDarkColorScheme = darkColorScheme(
    primary = QuonoOrangeLight,
    onPrimary = Color(0xFF2B1100),
    primaryContainer = QuonoOrangeContainerDark,
    onPrimaryContainer = Color(0xFFFFD8BD),
    secondary = QuonoWhite,
    onSecondary = QuonoInk,
    secondaryContainer = QuonoSurfaceVariantDark,
    onSecondaryContainer = QuonoWhite,
    tertiary = QuonoEmerald,
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = QuonoEmeraldSoft,
    background = QuonoBackgroundDark,
    onBackground = Color(0xFFF3F4F6),
    surface = QuonoSurfaceDark,
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = QuonoSurfaceVariantDark,
    onSurfaceVariant = Color(0xFF9CA3AF),
    outline = QuonoBorderDark,
    outlineVariant = QuonoBorderDark,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = QuonoCrimsonSoft
)

val QuonoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun QuonoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) QuonoDarkColorScheme else QuonoLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = QuonoTypography,
        shapes = QuonoShapes,
        content = content
    )
}
