package com.quran.app2.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.quran.app2.R

/**
 * الخط الموحد للتطبيق. ملف الخط متغير ويدعم أوزاناً من 100 إلى 900.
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
 * أحجام وأوزان الطباعة الأساسية الموحدة لكل واجهات Material 3.
 * يمكن للشاشات تخصيص الحجم عند الحاجة مع الاحتفاظ بعائلة الخط.
 */
val QuranTypography = Typography(
    displayLarge = Typography().displayLarge.withQuranFont(),
    displayMedium = Typography().displayMedium.withQuranFont(),
    displaySmall = Typography().displaySmall.withQuranFont(),
    headlineLarge = Typography().headlineLarge.withQuranFont(),
    headlineMedium = Typography().headlineMedium.withQuranFont(),
    headlineSmall = Typography().headlineSmall.withQuranFont(),
    titleLarge = Typography().titleLarge.withQuranFont(),
    titleMedium = Typography().titleMedium.withQuranFont(),
    titleSmall = Typography().titleSmall.withQuranFont(),
    bodyLarge = Typography().bodyLarge.withQuranFont(),
    bodyMedium = Typography().bodyMedium.withQuranFont(),
    bodySmall = Typography().bodySmall.withQuranFont(),
    labelLarge = Typography().labelLarge.withQuranFont(),
    labelMedium = Typography().labelMedium.withQuranFont(),
    labelSmall = Typography().labelSmall.withQuranFont()
)
