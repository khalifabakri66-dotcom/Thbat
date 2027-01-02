package com.quran.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.quran.app.QuranApplication
import com.quran.app.data.preferences.QuranUserPreferences
import com.quran.app.data.remote.AlQuranCloudTafsirEditionsRepository
import com.quran.app.data.remote.TafsirEdition
import kotlinx.coroutines.launch

@Composable
fun TafsirPreferenceScreen(
    modifier: Modifier = Modifier,
    initialSetup: Boolean = false
) {
    val context = LocalContext.current
    val app = remember(context) { context.applicationContext as QuranApplication }
    val preferencesRepository = app.container.userPreferencesRepository
    val preferences by preferencesRepository.preferences.collectAsStateWithLifecycle(
        initialValue = QuranUserPreferences()
    )
    val catalogue = remember { AlQuranCloudTafsirEditionsRepository() }
    val scope = rememberCoroutineScope()
    var editions by remember { mutableStateOf<List<TafsirEdition>>(emptyList()) }
    var selectedId by remember(preferences.preferredTafsir) { mutableStateOf(preferences.preferredTafsir) }
    var selectedName by remember(preferences.preferredTafsirName) { mutableStateOf(preferences.preferredTafsirName) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    fun loadEditions() {
        scope.launch {
            loading = true
            error = null
            try {
                editions = catalogue.getArabicTafsirEditions()
                if (editions.none { it.identifier == selectedId }) {
                    val fallback = editions.firstOrNull {
                        it.identifier == AlQuranCloudTafsirEditionsRepository.DEFAULT_EDITION_ID
                    } ?: editions.first()
                    selectedId = fallback.identifier
                    selectedName = fallback.displayName
                }
            } catch (failure: Exception) {
                error = failure.message ?: "تعذر تحميل قائمة المفسّرين"
            } finally { loading = false }
        }
    }

    LaunchedEffect(Unit) { loadEditions() }

    fun saveAndFinish() {
        scope.launch {
            saving = true
            try {
                preferencesRepository.setPreferredTafsir(selectedId, selectedName)
                if (initialSetup) preferencesRepository.setTafsirSelectionCompleted(true)
            } finally { saving = false }
        }
    }

    Column(
        modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (initialSetup) "اختيار المفسّر" else "المفسّر المعتمد",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            "تُجلب القائمة من فهرس AlQuran Cloud للتفاسير العربية النصية، ويُحافظ على ترتيب المصدر.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        when {
            loading -> Column(
                Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
                Text("جارٍ تحميل قائمة المفسّرين…", modifier = Modifier.padding(top = 12.dp))
            }
            error != null && editions.isEmpty() -> Column(
                Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                TextButton(onClick = { loadEditions() }) { Text("إعادة المحاولة") }
                if (initialSetup) {
                    Text(
                        "يمكنك المتابعة بالتفسير الميسّر الافتراضي، وتغيير المفسّر لاحقاً من الإعدادات.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            selectedId = AlQuranCloudTafsirEditionsRepository.DEFAULT_EDITION_ID
                            selectedName = AlQuranCloudTafsirEditionsRepository.DEFAULT_EDITION_NAME
                            saveAndFinish()
                        },
                        enabled = !saving
                    ) { Text("المتابعة بالتفسير الميسّر") }
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(editions, key = { it.identifier }) { edition ->
                        val selected = selectedId == edition.identifier
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable {
                                selectedId = edition.identifier
                                selectedName = edition.displayName
                                if (!initialSetup) {
                                    scope.launch {
                                        preferencesRepository.setPreferredTafsir(edition.identifier, edition.displayName)
                                    }
                                }
                            },
                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(edition.displayName, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                                    Text(edition.identifier, style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (edition.englishName.isNotBlank()) Text(
                                        edition.englishName, style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (selected) Text("✓ محدد", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                if (initialSetup) {
                    Button(
                        onClick = { saveAndFinish() },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !saving && selectedId.isNotBlank()
                    ) { Text(if (saving) "جارٍ الحفظ…" else "اعتماد المفسّر والمتابعة") }
                }
            }
        }
        Text(
            "اختيار المفسّر لا يغيّر نص الآيات أو الرواية أو القارئ. ويُتحقق من اكتمال التفسير وترقيم الآيات قبل عرضه.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
