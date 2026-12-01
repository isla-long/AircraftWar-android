package edu.hitsz.aircraftwar.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object MonoPalette {
    val InkBlack = Color(0xFF101010)
    val Charcoal = Color(0xFF242424)
    val PaperWhite = Color(0xFFF5F5F5)
    val PureWhite = Color.White
    val SubtleGray = Color(0xFFECECEC)
    val BorderGray = Color(0xFFDADADA)
    val MutedGray = Color(0xFF646464)
}

private val MonochromeColorScheme = lightColorScheme(
    primary = MonoPalette.InkBlack,
    onPrimary = MonoPalette.PureWhite,
    primaryContainer = MonoPalette.SubtleGray,
    onPrimaryContainer = MonoPalette.InkBlack,
    secondary = MonoPalette.Charcoal,
    onSecondary = MonoPalette.PureWhite,
    secondaryContainer = MonoPalette.SubtleGray,
    onSecondaryContainer = MonoPalette.InkBlack,
    tertiary = MonoPalette.Charcoal,
    onTertiary = MonoPalette.PureWhite,
    tertiaryContainer = MonoPalette.SubtleGray,
    onTertiaryContainer = MonoPalette.InkBlack,
    background = MonoPalette.PaperWhite,
    onBackground = MonoPalette.InkBlack,
    surface = MonoPalette.PureWhite,
    onSurface = MonoPalette.InkBlack,
    surfaceVariant = MonoPalette.SubtleGray,
    onSurfaceVariant = MonoPalette.MutedGray,
    outline = MonoPalette.MutedGray,
    outlineVariant = MonoPalette.BorderGray,
    surfaceContainerHigh = MonoPalette.PureWhite,
    error = MonoPalette.InkBlack,
    onError = MonoPalette.PureWhite,
    errorContainer = MonoPalette.SubtleGray,
    onErrorContainer = MonoPalette.InkBlack
)

private val MonochromeTypography = Typography(
    headlineLarge = TextStyle(
        fontWeight = FontWeight.Black,
        fontSize = 36.sp,
        lineHeight = 43.sp,
        letterSpacing = (-1).sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.5.sp
    )
)

@Composable
fun AircraftWarTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MonochromeColorScheme,
        typography = MonochromeTypography,
        shapes = Shapes(
            small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(24.dp),
            extraLarge = RoundedCornerShape(32.dp)
        ),
        content = content
    )
}
