package com.moonyeonsig.parentsradio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val RadioColorScheme = lightColorScheme(
    primary = RadioBlue,
    onPrimary = Color.White,
    primaryContainer = RadioBlueContainer,
    onPrimaryContainer = RadioOnBlueContainer,
    secondary = RadioBlueDark,
    onSecondary = Color.White,
    secondaryContainer = RadioBlueContainer,
    onSecondaryContainer = RadioOnBlueContainer,
    background = RadioBackground,
    onBackground = RadioOnSurface,
    surface = RadioSurface,
    onSurface = RadioOnSurface,
    surfaceVariant = RadioSurfaceVariant,
    onSurfaceVariant = RadioOnSurfaceVariant,
    outline = RadioOutline,
    outlineVariant = RadioOutlineVariant,
    error = RadioError,
    onError = Color.White,
    errorContainer = RadioErrorContainer,
    onErrorContainer = RadioOnErrorContainer
)

// 기본 글자 크기도 일반 앱보다 넉넉하게 잡아 둔다.
private val RadioTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp,
        lineHeight = 40.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 36.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 30.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 26.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 26.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    )
)

@Composable
fun ParentsRadioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RadioColorScheme,
        typography = RadioTypography,
        content = content
    )
}
