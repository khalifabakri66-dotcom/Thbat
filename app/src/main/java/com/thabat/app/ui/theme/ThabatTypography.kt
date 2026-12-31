package com.thabat.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.thabat.app.R

/** Bundled Arabic font families; all fonts are local and work offline. */
val ThabatNaskh = FontFamily(Font(R.font.amiri_regular, FontWeight.Normal))
val ThabatKufi = FontFamily(Font(R.font.noto_kufi_arabic_variable, FontWeight.Normal))
val ThabatScheherazade = FontFamily(Font(R.font.scheherazade_new_regular, FontWeight.Normal))
val ThabatRuqaa = FontFamily(Font(R.font.aref_ruqaa_regular, FontWeight.Normal))
val ThabatKatibeh = FontFamily(Font(R.font.katibeh_regular, FontWeight.Normal))
val ThabatTholoth = FontFamily(Font(R.font.tholoth_regular, FontWeight.Normal))

val ThabatTypography = Typography(
    bodyLarge = TextStyle(fontFamily = ThabatNaskh, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = ThabatNaskh, fontSize = 14.sp),
    bodySmall = TextStyle(fontFamily = ThabatNaskh, fontSize = 12.sp),
    titleLarge = TextStyle(fontFamily = ThabatKufi, fontWeight = FontWeight.Bold, fontSize = 22.sp),
    titleMedium = TextStyle(fontFamily = ThabatKufi, fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
    titleSmall = TextStyle(fontFamily = ThabatKufi, fontWeight = FontWeight.Medium, fontSize = 14.sp),
    headlineSmall = TextStyle(fontFamily = ThabatKufi, fontWeight = FontWeight.Bold, fontSize = 26.sp)
)
