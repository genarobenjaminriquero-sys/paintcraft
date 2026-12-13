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

private val LightPaintColorScheme = lightColorScheme(
    primary = PaintCobalt,
    onPrimary = Color.White,
    primaryContainer = PaintCobaltLight,
    onPrimaryContainer = InkCharcoal,
    secondary = PaintLeaf,
    onSecondary = Color.White,
    secondaryContainer = PaintLeafLight,
    onSecondaryContainer = InkCharcoal,
    tertiary = PaintSunshine,
    onTertiary = InkCharcoal,
    tertiaryContainer = PaintSunshineLight,
    onTertiaryContainer = InkCharcoal,
    background = SketchPaper,
    onBackground = InkCharcoal,
    surface = SketchCanvas,
    onSurface = InkCharcoal,
    surfaceVariant = SketchCanvasAlt,
    onSurfaceVariant = InkMuted,
    outline = InkCharcoal,
    error = PaintCrimson,
    onError = Color.White,
    errorContainer = PaintCrimsonLight,
    onErrorContainer = InkCharcoal
)

private val DarkPaintColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = DarkSketchBg,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = ChalkWhite,
    secondary = Color(0xFF4ADE80),
    onSecondary = DarkSketchBg,
    secondaryContainer = Color(0xFF14532D),
    onSecondaryContainer = ChalkWhite,
    tertiary = Color(0xFFFACC15),
    onTertiary = DarkSketchBg,
    tertiaryContainer = Color(0xFF713F12),
    onTertiaryContainer = ChalkWhite,
    background = DarkSketchBg,
    onBackground = ChalkWhite,
    surface = DarkSketchSurface,
    onSurface = ChalkWhite,
    surfaceVariant = DarkSketchSurfaceAlt,
    onSurfaceVariant = ChalkMuted,
    outline = ChalkWhite,
    error = Color(0xFFF87171),
    onError = DarkSketchBg,
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = ChalkWhite
)

val PaintCraftShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun PaintCraftTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkPaintColorScheme else LightPaintColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = PaintCraftTypography,
        shapes = PaintCraftShapes,
        content = content
    )
}
