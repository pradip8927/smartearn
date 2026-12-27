package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SmartEarnLightColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = Color.White,
    primaryContainer = SkyTint,
    onPrimaryContainer = DeepSapphire,
    secondary = SunsetOrange,
    onSecondary = Color.White,
    secondaryContainer = PeachTint,
    onSecondaryContainer = Color(0xFF7A2E00),
    tertiary = EmeraldSuccess,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainerLight,
    onTertiaryContainer = Color(0xFF065F46),
    background = LightBg,
    onBackground = LightOnBg,
    surface = LightSurface,
    onSurface = LightOnBg,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = RoseError,
    onError = Color.White,
    errorContainer = RoseContainerLight,
    onErrorContainer = Color(0xFF991B1B)
)

private val SmartEarnDarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = Color(0xFF061E4A),
    primaryContainer = Color(0xFF15326B),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = WarmAmber,
    onSecondary = Color(0xFF3E1C00),
    secondaryContainer = Color(0xFF5C2800),
    onSecondaryContainer = Color(0xFFFFE0B2),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF022C22),
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = DarkBg,
    onBackground = DarkOnBg,
    surface = DarkSurface,
    onSurface = DarkOnBg,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = RoseContainerDark,
    onErrorContainer = Color(0xFFFECACA)
)

val SmartEarnShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object SmartEarnGradients {
    val brandPrimary: Brush
        get() = Brush.linearGradient(listOf(DeepSapphire, RoyalBlue, SunsetOrange))

    val blueToAzure: Brush
        get() = Brush.linearGradient(listOf(DeepSapphire, RoyalBlue, BrightAzure))

    val orangeToAmber: Brush
        get() = Brush.linearGradient(listOf(SunsetOrange, WarmAmber))

    val emeraldCard: Brush
        get() = Brush.linearGradient(listOf(Color(0xFF047857), EmeraldSuccess))
}

@Composable
fun SmartEarnTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isBengali: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) SmartEarnDarkColorScheme else SmartEarnLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = smartEarnTypography(isBengali),
        shapes = SmartEarnShapes,
        content = content
    )
}
