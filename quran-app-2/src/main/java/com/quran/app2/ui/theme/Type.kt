package com.quran.app2.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.quran.app2.R

/**
 * عائلة Noto Kufi Arabic المتغيرة.
 * نحدد محور wght صراحة لكل وزن حتى يستخدم Compose المحور الحقيقي داخل ملف الخط.
 * ملف الخط متغير ويدعم الأوزان من 100 إلى 900.
 */
@OptIn(ExperimentalTextApi::class)
val QuranFontFamily = FontFamily(
    Font(R.font.notokufi_arabic, weight = FontWeight.W100,
        variationSettings = FontVariation.Settings(FontVariation.weight(100f))),
    Font(R.font.notokufi_arabic, weight = FontWeight.W200,
        variationSettings = FontVariation.Settings(FontVariation.weight(200f))),
    Font(R.font.notokufi_arabic, weight = FontWeight.W300,
        variationSettings = FontVariation.Settings(FontVariation.weight(300f))),
    Font(R.font.notokufi_arabic, weight = FontWeight.W400,
        variationSettings = FontVariation.Settings(FontVariation.weight(400f))),
    Font(R.font.notokufi_arabic, weight = FontWeight.W500,
        variationSettings = FontVariation.Settings(FontVariation.weight(500f))),
    Font(R.font.notokufi_arabic, weight = FontWeight.W600,
        variationSettings = FontVariation.Settings(FontVariation.weight(600f))),
    Font(R.font.notokufi_arabic, weight = FontWeight.W700,
        variationSettings = FontVariation.Settings(FontVariation.weight(700f))),
    Font(R.font.notokufi_arabic, weight = FontWeight.W800,
        variationSettings = FontVariation.Settings(FontVariation.weight(800f))),
    Font(R.font.notokufi_arabic, weight = FontWeight.W900,
        variationSettings = FontVariation.Settings(FontVariation.weight(900f)))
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
