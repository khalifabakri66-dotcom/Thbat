package com.thabat.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Green = Color(0xFF174638)
private val Gold = Color(0xFFB18A43)
@Composable fun ThabatTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = lightColorScheme(primary=Green, secondary=Gold, background=Color(0xFFF5F3EC), surface=Color.White), content=content)
}
