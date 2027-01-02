package com.quran.app2

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * شاشة الإعدادات.
 * الشاشة متروكة فارغة حسب التصميم المعتمد حالياً.
 * الرجوع يتم بزر النظام ليعيد المستخدم إلى الشاشة الرئيسية.
 */
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        // مساحة الإعدادات فارغة عمداً في هذه المرحلة.
    }
}
