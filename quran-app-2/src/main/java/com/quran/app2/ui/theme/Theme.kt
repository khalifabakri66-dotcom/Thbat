package com.quran.app2.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val QuranLightColors = lightColorScheme(
    primary = Color(0xFF176B50), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD5EBDD), onPrimaryContainer = Color(0xFF082F24),
    secondary = Color(0xFF80652B), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF2E4BD), onSecondaryContainer = Color(0xFF2B2108),
    tertiary = Color(0xFF536B55), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD7E8D5), onTertiaryContainer = Color(0xFF102B15),
    background = Color(0xFFF8F7F0), onBackground = Color(0xFF1A211D),
    surface = Color(0xFFFFFEFA), onSurface = Color(0xFF1A211D),
    surfaceVariant = Color(0xFFE8EAE2), onSurfaceVariant = Color(0xFF454D47),
    outline = Color(0xFF747D75), outlineVariant = Color(0xFFC7CEC6),
    error = Color(0xFFBA1A1A), onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
    inverseSurface = Color(0xFF2F3631), inverseOnSurface = Color(0xFFF0F1EA),
    inversePrimary = Color(0xFF9DD4B9), scrim = Color(0x99000000)
)

private val QuranDarkColors = darkColorScheme(
    primary = Color(0xFF9DD4B9), onPrimary = Color(0xFF073B2B),
    primaryContainer = Color(0xFF14513D), onPrimaryContainer = Color(0xFFD5EBDD),
    secondary = Color(0xFFE2C477), onSecondary = Color(0xFF3F2F08),
    secondaryContainer = Color(0xFF5C4718), onSecondaryContainer = Color(0xFFF2E4BD),
    tertiary = Color(0xFFBBD2B7), onTertiary = Color(0xFF253B27),
    tertiaryContainer = Color(0xFF3B523D), onTertiaryContainer = Color(0xFFD7E8D5),
    background = Color(0xFF101713), onBackground = Color(0xFFE2E9E2),
    surface = Color(0xFF171F1A), onSurface = Color(0xFFE2E9E2),
    surfaceVariant = Color(0xFF303A33), onSurfaceVariant = Color(0xFFC0C9C0),
    outline = Color(0xFF89958B), outlineVariant = Color(0xFF414C43),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
    inverseSurface = Color(0xFFE2E9E2), inverseOnSurface = Color(0xFF2F3631),
    inversePrimary = Color(0xFF176B50), scrim = Color(0xB3000000)
)

/** Central app theme. Follows Android light/dark setting by default. */
@Composable
fun QuranAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) QuranDarkColors else QuranLightColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as android.app.Activity).window
            window.statusBarColor = colors.background.toArgb()
            window.navigationBarColor = colors.background.toArgb()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isStatusBarContrastEnforced = false
                window.isNavigationBarContrastEnforced = false
            }
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    MaterialTheme(colorScheme = colors, typography = QuranTypography, content = content)
}
