package com.quran.app2.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.quran.app2.R

/**
 * عائلة Noto Kufi Arabic المتغيرة.
 * نحدد محور wght صراحة لكل وزن حتى يستخدم Compose المحور الحقيقي داخل ملف الخط.
 * ملف الخط متغير ويدعم الأوزان من 100 إلى 900.
 */
val QuranFontFamily = FontFamily(
    Font(R.font.notokufi_arabic, weight = FontWeight.W100),
    Font(R.font.notokufi_arabic, weight = FontWeight.W200),
    Font(R.font.notokufi_arabic, weight = FontWeight.W300),
    Font(R.font.notokufi_arabic, weight = FontWeight.W400),
    Font(R.font.notokufi_arabic, weight = FontWeight.W500),
    Font(R.font.notokufi_arabic, weight = FontWeight.W600),
    Font(R.font.notokufi_arabic, weight = FontWeight.W700),
    Font(R.font.notokufi_arabic, weight = FontWeight.W800),
    Font(R.font.notokufi_arabic, weight = FontWeight.W900)
)

private fun TextStyle.withQuranFont() = copy(fontFamily = QuranFontFamily)

/**
 * مقياس الطباعة الأساسي الموحد للتطبيق.
 * الأنماط الافتراضية لـ Material 3 محفوظة من حيث الأحجام وارتفاعات الأسطر،
 * مع استبدال عائلة الخط فقط.
 */
private val MaterialTypography = Typography()

val QuranTypography = Typography(
    displayLarge = MaterialTypography.displayLarge.withQuranFont(),
    displayMedium = MaterialTypography.displayMedium.withQuranFont(),
    displaySmall = MaterialTypography.displaySmall.withQuranFont(),
    headlineLarge = MaterialTypography.headlineLarge.withQuranFont(),
    headlineMedium = MaterialTypography.headlineMedium.withQuranFont(),
    headlineSmall = MaterialTypography.headlineSmall.withQuranFont(),
    titleLarge = MaterialTypography.titleLarge.withQuranFont(),
    titleMedium = MaterialTypography.titleMedium.withQuranFont(),
    titleSmall = MaterialTypography.titleSmall.withQuranFont(),
    bodyLarge = MaterialTypography.bodyLarge.withQuranFont(),
    bodyMedium = MaterialTypography.bodyMedium.withQuranFont(),
    bodySmall = MaterialTypography.bodySmall.withQuranFont(),
    labelLarge = MaterialTypography.labelLarge.withQuranFont(),
    labelMedium = MaterialTypography.labelMedium.withQuranFont(),
    labelSmall = MaterialTypography.labelSmall.withQuranFont()
)
