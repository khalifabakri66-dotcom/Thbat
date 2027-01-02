package com.quran.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.app.R

private val QuranFontFamily = FontFamily(
    Font(R.font.noto_kufi_arabic, weight = FontWeight.Normal)
)

private fun quranStyle(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    fontFamily = QuranFontFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = 0.sp
)

private val QuranTypography = Typography().copy(
    displayLarge = quranStyle(32, 44, FontWeight.Bold),
    displayMedium = quranStyle(28, 40, FontWeight.Bold),
    displaySmall = quranStyle(24, 36, FontWeight.Bold),
    headlineLarge = quranStyle(24, 36, FontWeight.Bold),
    headlineMedium = quranStyle(22, 34, FontWeight.SemiBold),
    headlineSmall = quranStyle(20, 32, FontWeight.SemiBold),
    titleLarge = quranStyle(20, 32, FontWeight.SemiBold),
    titleMedium = quranStyle(18, 28, FontWeight.Medium),
    titleSmall = quranStyle(16, 26, FontWeight.Medium),
    bodyLarge = quranStyle(16, 30),
    bodyMedium = quranStyle(14, 26),
    bodySmall = quranStyle(12, 22),
    labelLarge = quranStyle(14, 24, FontWeight.Medium),
    labelMedium = quranStyle(12, 20, FontWeight.Medium),
    labelSmall = quranStyle(11, 18, FontWeight.Medium)
)

private val QuranShapes = Shapes(
    extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
    medium = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
    large = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
    extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(28.dp)
)

private val Emerald = Color(0xFF176B4D)
private val Gold = Color(0xFFB18A42)
private val Ivory = Color(0xFFFFFCF5)
private val DarkGreen = Color(0xFF102C25)

@Composable
fun QuranTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) {
        darkColorScheme(
            primary = Color(0xFF83C9A7),
            onPrimary = Color(0xFF073B2A),
            primaryContainer = Color(0xFF21483B),
            onPrimaryContainer = Color(0xFFF2F5EC),
            secondary = Color(0xFFE0BD75),
            onSecondary = Color(0xFF392900),
            background = DarkGreen,
            onBackground = Ivory,
            surface = Color(0xFF183B31),
            onSurface = Ivory,
            surfaceVariant = Color(0xFF21483B),
            onSurfaceVariant = Color(0xFFD0DED5),
            secondaryContainer = Color(0xFF59451F),
            onSecondaryContainer = Color(0xFFFFE8B4)
        )
    } else {
        lightColorScheme(
            primary = Emerald,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFDCECE2),
            onPrimaryContainer = Color(0xFF12392B),
            secondary = Gold,
            onSecondary = Color(0xFF241800),
            background = Ivory,
            onBackground = Color(0xFF17251F),
            surface = Color.White,
            onSurface = Color(0xFF17251F),
            surfaceVariant = Color(0xFFEAF1EB),
            onSurfaceVariant = Color(0xFF53645A),
            secondaryContainer = Color(0xFFF2E6C9),
            onSecondaryContainer = Color(0xFF3C2D0B)
        )
    }
    MaterialTheme(
        colorScheme = colors,
        typography = QuranTypography,
        shapes = QuranShapes,
        content = content
    )
}
