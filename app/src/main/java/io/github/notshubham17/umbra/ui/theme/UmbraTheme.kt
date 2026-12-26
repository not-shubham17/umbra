package io.github.notshubham17.umbra.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object UmbraPalette {
    val PureBlack = Color(0xFF000000)
    val Surface = Color(0xFF0D0D10)
    val Card = Color(0xFF141418)
    val CardElevated = Color(0xFF1C1C22)
    val Divider = Color(0x1FFFFFFF)

    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFA2A2AA)
    val TextMuted = Color(0xFF6B6B73)

    // Restrained functional status accents (Apple / Nothing aligned)
    val LiveGreen = Color(0xFF30D158)
    val AlertRed = Color(0xFFFF453A)
    val WarningAmber = Color(0xFFFFD60A)
    val NavBlue = Color(0xFF0A84FF)
    val TimerOrange = Color(0xFFFF9F0A)
}

private val UmbraColorScheme = darkColorScheme(
    primary = UmbraPalette.TextPrimary,
    onPrimary = UmbraPalette.PureBlack,
    background = UmbraPalette.PureBlack,
    onBackground = UmbraPalette.TextPrimary,
    surface = UmbraPalette.Surface,
    onSurface = UmbraPalette.TextPrimary,
    surfaceVariant = UmbraPalette.Card,
    onSurfaceVariant = UmbraPalette.TextSecondary,
    outline = UmbraPalette.Divider,
    error = UmbraPalette.AlertRed
)

private val UmbraTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.8.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 10.sp,
        letterSpacing = 1.sp
    )
)

@Composable
fun UmbraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = UmbraColorScheme,
        typography = UmbraTypography,
        content = content
    )
}
