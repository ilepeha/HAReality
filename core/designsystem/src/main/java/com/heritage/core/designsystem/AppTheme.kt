package com.heritage.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val LightScheme = lightColorScheme(
    primary = Color(0xFF4A5A58),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF6B7471),
    onSecondary = Color(0xFFFFFFFF),
    tertiary = Color(0xFF7A837F),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF3F4F2),
    onBackground = Color(0xFF1A1D1C),
    surface = Color(0xFFF8F9F7),
    onSurface = Color(0xFF1C1F1E),
    surfaceContainer = Color(0xFFECEEEB),
    surfaceContainerHigh = Color(0xFFE4E7E3),
    surfaceContainerHighest = Color(0xFFDBDFDA),
    onSurfaceVariant = Color(0xFF58605D),
    outline = Color(0xFFB9C0BC),
    error = Color(0xFF9A3B3F)
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFFB5C5C1),
    onPrimary = Color(0xFF202624),
    secondary = Color(0xFFAAB4B0),
    onSecondary = Color(0xFF1F2523),
    tertiary = Color(0xFF9FAAA6),
    onTertiary = Color(0xFF1E2422),
    background = Color(0xFF121514),
    onBackground = Color(0xFFE3E7E4),
    surface = Color(0xFF171A19),
    onSurface = Color(0xFFE6EAE7),
    surfaceContainer = Color(0xFF212625),
    surfaceContainerHigh = Color(0xFF282E2C),
    surfaceContainerHighest = Color(0xFF303734),
    onSurfaceVariant = Color(0xFFC0C8C4),
    outline = Color(0xFF7B8581),
    error = Color(0xFFFFB3B0)
)

private val HeritageTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 30.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp
    ),
    titleMedium = TextStyle(
        fontSize = 17.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Medium
    ),
    titleSmall = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 13.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp
    )
)

private val HeritageShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun HeritageTheme(
    darkTheme: Boolean? = null,
    content: @Composable () -> Unit
) {
    val useDarkTheme = darkTheme ?: isSystemInDarkTheme()
    MaterialTheme(
        colorScheme = if (useDarkTheme) DarkScheme else LightScheme,
        typography = HeritageTypography,
        shapes = HeritageShapes,
        content = content
    )
}
