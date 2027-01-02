package com.quran.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.quran.app.QuranApplication
import com.quran.app.data.preferences.QuranUserPreferences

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
    val viewModel: TafsirCatalogueViewModel = viewModel(
        factory = remember(app) {
            TafsirCatalogueViewModel.Factory(
                app.container.tafsirEditionsRepository,
                preferencesRepository
            )
        }
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(preferences.preferredTafsir, preferences.preferredTafsirName) {
        viewModel.loadIfNeeded(
            preferences.preferredTafsir,
            preferences.preferredTafsirName
        )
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
            "تُجلب قائمة المفسّرين من فهرس AlQuran Cloud للتفاسير العربية النصية، مع الحفاظ على ترتيب المصدر. ولا يرتبط اختيار المفسّر بالرواية أو القارئ.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        when {
            state.isLoading || (!state.hasLoaded && state.error == null) -> Column(
                Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
                Text("جارٍ تحميل قائمة المفسّرين…", modifier = Modifier.padding(top = 12.dp))
            }

            state.error != null && state.editions.isEmpty() -> Column(
                Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    state.error.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
                TextButton(
                    onClick = {
                        viewModel.refresh(
                            preferences.preferredTafsir,
                            preferences.preferredTafsirName
                        )
                    }
                ) { Text("إعادة المحاولة") }
                if (initialSetup) {
                    Text(
                        "يمكنك المتابعة بالتفسير الميسّر الافتراضي، وتغيير المفسّر لاحقاً من الإعدادات.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { viewModel.continueWithDefaultTafsir() },
                        enabled = !state.isSaving
                    ) {
                        Text(if (state.isSaving) "جارٍ الحفظ…" else "المتابعة بالتفسير الميسّر")
                    }
                }
            }

            state.editions.isEmpty() -> Column(
                Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text("لا توجد تفاسير عربية نصية متاحة حالياً.")
                TextButton(
                    onClick = {
                        viewModel.refresh(
                            preferences.preferredTafsir,
                            preferences.preferredTafsirName
                        )
                    }
                ) { Text("تحديث القائمة") }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.editions, key = { it.identifier }) { edition ->
                        val selected = state.selectedId == edition.identifier
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable {
                                viewModel.selectTafsir(
                                    edition = edition,
                                    persistImmediately = !initialSetup
                                )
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
                                Column(
                                    Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        edition.displayName,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Text(
                                        edition.identifier,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (edition.englishName.isNotBlank()) {
                                        Text(
                                            edition.englishName,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (selected) {
                                    Text("✓ محدد", color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
                if (initialSetup) {
                    Button(
                        onClick = { viewModel.confirmSelection(completeInitialSetup = true) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.isSaving && state.selectedId.isNotBlank() &&
                            state.editions.any { it.identifier == state.selectedId }
                    ) {
                        Text(if (state.isSaving) "جارٍ الحفظ…" else "اعتماد المفسّر والمتابعة")
                    }
                }
            }
        }

        if (state.error != null && state.editions.isNotEmpty()) {
            Text(
                state.error.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Text(
            "اختيار المفسّر لا يغيّر نص الآيات أو الرواية أو القارئ. ويُتحقق من اكتمال التفسير وترقيم الآيات قبل عرضه.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
