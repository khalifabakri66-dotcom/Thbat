package com.quran.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quran.app.data.preferences.QuranUserPreferences
import com.quran.app.data.preferences.ThemeMode
import com.quran.app.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.launch

@Composable
fun AppearanceSettingsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = remember(context) { UserPreferencesRepository(context) }
    val preferences by repository.preferences.collectAsStateWithLifecycle(
        initialValue = QuranUserPreferences()
    )
    val scope = rememberCoroutineScope()

    Column(
        modifier = modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text("المظهر والقراءة", style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold)
        Text("المظهر", style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold)
        ThemeMode.entries.forEach { mode ->
            val label = when (mode) {
                ThemeMode.SYSTEM -> "حسب إعدادات الجهاز"
                ThemeMode.LIGHT -> "فاتح"
                ThemeMode.DARK -> "داكن"
            }
            Row(
                modifier = Modifier.fillMaxWidth()
                    .clickable { scope.launch { repository.setThemeMode(mode) } }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = preferences.themeMode == mode,
                    onClick = { scope.launch { repository.setThemeMode(mode) } }
                )
                Text(label, modifier = Modifier.padding(start = 8.dp),
                    style = MaterialTheme.typography.bodyLarge)
            }
        }
        Text("خيارات القراءة", style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f).padding(end = 12.dp)) {
                Text("إظهار التفسير افتراضياً", style = MaterialTheme.typography.bodyLarge)
                Text("يمكنك تغييره أيضاً من شاشة القراءة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = preferences.showTafsirByDefault,
                onCheckedChange = { enabled ->
                    scope.launch { repository.setShowTafsirByDefault(enabled) }
                }
            )
        }
        Text("لغة الواجهة: العربية",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("اللغة العربية هي اللغة المتاحة حالياً في هذا الإصدار.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
