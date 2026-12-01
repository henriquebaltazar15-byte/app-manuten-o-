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

private val ReformaDarkColorScheme = darkColorScheme(
    primary = ReformaOrange,
    onPrimary = Color.White,
    primaryContainer = ReformaOrangeContainerDark,
    onPrimaryContainer = ReformaOrangeContainerLight,
    secondary = ReformaAmber,
    onSecondary = Graphite950,
    secondaryContainer = ReformaAmberContainerDark,
    onSecondaryContainer = ReformaAmberContainerLight,
    tertiary = BlueprintBlue,
    onTertiary = Color.White,
    background = Graphite950,
    onBackground = Color.White,
    surface = Graphite900,
    onSurface = Color.White,
    surfaceVariant = Graphite800,
    onSurfaceVariant = Color(0xFFCBD5E1),
    surfaceContainerLowest = Graphite950,
    surfaceContainerLow = Graphite900,
    surfaceContainer = Graphite800,
    surfaceContainerHigh = Graphite700,
    surfaceContainerHighest = Graphite600,
    outline = Graphite700,
    outlineVariant = Graphite600,
    error = CoralDanger,
    onError = Color.White,
    errorContainer = CoralContainerDark,
    onErrorContainer = CoralContainerLight
)

private val ReformaLightColorScheme = lightColorScheme(
    primary = ReformaOrange,
    onPrimary = Color.White,
    primaryContainer = ReformaOrangeContainerLight,
    onPrimaryContainer = ReformaOrangeDark,
    secondary = ReformaAmber,
    onSecondary = Graphite950,
    secondaryContainer = ReformaAmberContainerLight,
    onSecondaryContainer = Graphite900,
    tertiary = BlueprintBlue,
    onTertiary = Color.White,
    background = Graphite50,
    onBackground = Graphite900,
    surface = Color.White,
    onSurface = Graphite900,
    surfaceVariant = Graphite100,
    onSurfaceVariant = Graphite600,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Graphite50,
    surfaceContainer = Graphite100,
    surfaceContainerHigh = Graphite200,
    surfaceContainerHighest = Color(0xFFD5DAE3),
    outline = Graphite200,
    outlineVariant = Graphite400,
    error = CoralDanger,
    onError = Color.White,
    errorContainer = CoralContainerLight,
    onErrorContainer = CoralDanger
)

val ReformaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ReformaProTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ReformaDarkColorScheme else ReformaLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ReformaTypography,
        shapes = ReformaShapes,
        content = content
    )
}
