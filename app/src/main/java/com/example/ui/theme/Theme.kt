package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MathraDarkColorScheme = darkColorScheme(
    primary = TaxiYellow,
    onPrimary = OnTaxiYellow,
    primaryContainer = TaxiYellowContainer,
    onPrimaryContainer = TaxiYellowBright,
    secondary = TaxiAmber,
    onSecondary = OnTaxiYellow,
    secondaryContainer = MeterGraphiteHigh,
    onSecondaryContainer = TextPrimary,
    tertiary = SignalEmerald,
    onTertiary = OnTaxiYellow,
    background = MeterBlack,
    onBackground = TextPrimary,
    surface = MeterCarbon,
    onSurface = TextPrimary,
    surfaceVariant = MeterGraphite,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLow = MeterCarbon,
    surfaceContainer = MeterGraphite,
    surfaceContainerHigh = MeterGraphiteHigh,
    outline = MeterBorder,
    outlineVariant = MeterBorder,
    error = SignalRed,
    onError = TextPrimary,
    errorContainer = SignalRedBg,
    onErrorContainer = TextPrimary
)

val MathraShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MathraMeterTheme(
    isSinhala: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MathraDarkColorScheme,
        typography = buildMathraTypography(isSinhala = isSinhala),
        shapes = MathraShapes,
        content = content
    )
}
