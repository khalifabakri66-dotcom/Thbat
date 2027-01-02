package com.quran.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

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
            secondary = Color(0xFFE0BD75),
            background = DarkGreen,
            surface = Color(0xFF183B31),
            surfaceVariant = Color(0xFF21483B)
        )
    } else {
        lightColorScheme(
            primary = Emerald,
            secondary = Gold,
            background = Ivory,
            surface = Ivory,
            surfaceVariant = Color(0xFFEAF1EB)
        )
    }
    MaterialTheme(colorScheme = colors, content = content)
}
