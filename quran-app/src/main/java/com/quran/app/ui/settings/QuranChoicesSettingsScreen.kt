package com.quran.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.quran.app.QuranApplication
import com.quran.app.data.preferences.QuranUserPreferences
import com.quran.app.data.preferences.UserPreferencesRepository
import com.quran.app.data.remote.AudioReciterEdition
import kotlinx.coroutines.launch

private val riwayaChoices = listOf(
    "hafs" to "حفص عن عاصم",
    "shuba" to "شعبة عن عاصم",
    "warsh" to "ورش عن نافع",
    "qaloon" to "قالون عن نافع",
    "duri_abu_amr" to "الدوري عن أبي عمرو",
    "susi" to "السوسي عن أبي عمرو"
)

@Composable
fun RiwayaPreferenceScreen(modifier: Modifier = Modifier, initialSetup: Boolean = false) {
    val context = LocalContext.current
    val repository = remember(context) { UserPreferencesRepository(context) }
    val preferences by repository.preferences.collectAsStateWithLifecycle(initialValue = QuranUserPreferences())
    val scope = rememberCoroutineScope()

    Column(
        modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("الرواية المفضلة", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            "اختر الرواية التي تريدها. سيعرض التطبيق القراء الذين تتوفر لهم تسجيلات كاملة للسور الـ114 وفق مصدر كل رواية.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        riwayaChoices.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { (id, name) ->
                    RiwayaChoiceCard(
                        option = id to name,
                        selected = preferences.preferredRiwaya == id,
                        enabled = true,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            scope.launch {
                                if (preferences.preferredRiwaya != id) {
                                    repository.setPreferredRiwaya(id)
                                    repository.setPreferredReciter("")
                                    repository.setReciterSelectionCompleted(false)
                                }
                            }
                        }
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (initialSetup) {
            Text(
                "يمكنك اختيار أي من الروايات الست. بعد ذلك تُحمّل قائمة قرائها، ولا يظهر فيها إلا من اكتملت تسجيلاته للسور الـ114.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = {
                    scope.launch {
                        repository.setPreferredRiwaya(preferences.preferredRiwaya)
                        repository.setRiwayaSelectionCompleted(true)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("اعتماد الرواية والمتابعة") }
        }
    }
}

@Composable
fun ReciterPreferenceScreen(
    modifier: Modifier = Modifier,
    initialSetup: Boolean = false,
    riwayaId: String? = null
) {
    val context = LocalContext.current
    val app = remember(context) { context.applicationContext as QuranApplication }
    val preferencesRepository = app.container.userPreferencesRepository
    val preferences by preferencesRepository.preferences.collectAsStateWithLifecycle(
        initialValue = QuranUserPreferences()
    )
    val activeRiwayaId = riwayaId ?: preferences.preferredRiwaya
    val viewModel: ReciterCatalogueViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
        key = "reciter-catalogue-$activeRiwayaId",
        factory = remember(app) {
            ReciterCatalogueViewModel.Factory(
                app.container.reciterCatalogueRepository,
                preferencesRepository
            )
        }
    )
    val catalogueState by viewModel.uiState.collectAsStateWithLifecycle()
    var search by remember { mutableStateOf("") }

    LaunchedEffect(activeRiwayaId) {
        viewModel.loadForRiwaya(activeRiwayaId)
    }

    val selectedId = canonicalEditionId(preferences.preferredReciter)
    val riwayaName = riwayaChoices.firstOrNull { it.first == activeRiwayaId }?.second
        ?: activeRiwayaId
    val compatibleEditions = catalogueState.compatibleEditions
    val query = search.trim()
    val visibleEditions = remember(compatibleEditions, query) {
        if (query.isBlank()) compatibleEditions else compatibleEditions.filter { edition ->
            edition.name.contains(query, ignoreCase = true) ||
                edition.englishName.contains(query, ignoreCase = true) ||
                edition.identifier.contains(query, ignoreCase = true)
        }
    }

    Column(
        modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("القارئ المفضل · ${catalogueState.completeReciterCount} قارئاً مكتملاً", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            "الرواية المختارة: $riwayaName. تعرض القائمة القراء الذين ثبت توفر تسجيلاتهم لجميع السور الـ114 من مصدر هذه الرواية.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (selectedId.isNotBlank() && !catalogueState.isLoading &&
            catalogueState.error == null &&
            compatibleEditions.none { it.identifier == selectedId }
        ) {
            Text(
                "القارئ المحفوظ لا يوجد له إصدار متحقق التوافق مع الرواية الحالية. اختر إصداراً متوافقاً مع الرواية المختارة.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("ابحث عن قارئ") }
        )
        when {
            catalogueState.isLoading -> Column(
                Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
                Text("جارٍ تحميل قائمة القراء…", modifier = Modifier.padding(top = 12.dp))
            }
            catalogueState.error != null -> Column(
                Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(catalogueState.error.orEmpty(), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                TextButton(onClick = { viewModel.refresh(activeRiwayaId) }) {
                    Text("إعادة المحاولة")
                }
            }
            visibleEditions.isEmpty() -> Column(
                Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    when {
                        catalogueState.editions.isEmpty() -> "لا توجد إصدارات صوتية متاحة حالياً"
                        compatibleEditions.isEmpty() -> "لا توجد حالياً إصدارات ثبت توافقها مع $riwayaName"
                        else -> "لا توجد نتائج مطابقة"
                    },
                    textAlign = TextAlign.Center
                )
                if (catalogueState.editions.isEmpty()) {
                    TextButton(onClick = { viewModel.refresh(activeRiwayaId) }) {
                        Text("تحديث القائمة")
                    }
                }
            }
            else -> LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(visibleEditions, key = { it.identifier }) { edition ->
                    ReciterEditionCard(
                        edition = edition,
                        selected = selectedId == edition.identifier,
                        onClick = { viewModel.selectReciter(edition.identifier) }
                    )
                }
            }
        }
        if (initialSetup) {
            Button(
                onClick = { viewModel.completeSelection(selectedId) },
                modifier = Modifier.fillMaxWidth(),
                enabled = compatibleEditions.any { it.identifier == selectedId } &&
                    !catalogueState.isLoading && catalogueState.error == null
            ) { Text("اعتماد القارئ والمتابعة") }
        }
        Text(
            "مصدر حفص: AlQuran Cloud. مصدر فهرسة الروايات الأخرى: Quranpedia، وملفات الصوت من MP3Quran.net. لا يظهر القارئ هنا إلا بعد التحقق من وجود ملفات السور الـ114.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}


/** Six dedicated reader-selection screens sharing the same verified catalogue UI. */
@Composable
fun HafsReciterPreferenceScreen(modifier: Modifier = Modifier, initialSetup: Boolean = false) =
    ReciterPreferenceScreen(modifier, initialSetup, "hafs")

@Composable
fun ShubahReciterPreferenceScreen(modifier: Modifier = Modifier, initialSetup: Boolean = false) =
    ReciterPreferenceScreen(modifier, initialSetup, "shuba")

@Composable
fun WarshReciterPreferenceScreen(modifier: Modifier = Modifier, initialSetup: Boolean = false) =
    ReciterPreferenceScreen(modifier, initialSetup, "warsh")

@Composable
fun QalunReciterPreferenceScreen(modifier: Modifier = Modifier, initialSetup: Boolean = false) =
    ReciterPreferenceScreen(modifier, initialSetup, "qaloon")

@Composable
fun DuriReciterPreferenceScreen(modifier: Modifier = Modifier, initialSetup: Boolean = false) =
    ReciterPreferenceScreen(modifier, initialSetup, "duri_abu_amr")

@Composable
fun SusiReciterPreferenceScreen(modifier: Modifier = Modifier, initialSetup: Boolean = false) =
    ReciterPreferenceScreen(modifier, initialSetup, "susi")

@Composable
fun SelectedRiwayaReciterPreferenceScreen(
    modifier: Modifier = Modifier,
    initialSetup: Boolean = false
) {
    val context = LocalContext.current
    val app = remember(context) { context.applicationContext as QuranApplication }
    val preferences by app.container.userPreferencesRepository.preferences.collectAsStateWithLifecycle(
        initialValue = QuranUserPreferences()
    )
    when (preferences.preferredRiwaya) {
        "shuba" -> ShubahReciterPreferenceScreen(modifier, initialSetup)
        "warsh" -> WarshReciterPreferenceScreen(modifier, initialSetup)
        "qaloon" -> QalunReciterPreferenceScreen(modifier, initialSetup)
        "duri_abu_amr" -> DuriReciterPreferenceScreen(modifier, initialSetup)
        "susi" -> SusiReciterPreferenceScreen(modifier, initialSetup)
        else -> HafsReciterPreferenceScreen(modifier, initialSetup)
    }
}

@Composable
private fun ReciterEditionCard(
    edition: AudioReciterEdition,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    edition.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                )
                Text(
                    listOfNotNull(
                        edition.recitationStyle?.let { style ->
                            when (style) {
                                "murattal" -> "مرتل"
                                "mujawwad" -> "مجود"
                                "muallim" -> "معلّم"
                                else -> style
                            }
                        },
                        "${edition.sourceId} · ${edition.surahNumbers.size}/114 سورة"
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selected) Text("✓ محدد", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun RiwayaChoiceCard(
    option: Pair<String, String>,
    selected: Boolean,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.height(58.dp).clickable(enabled = enabled, onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                option.second,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
            if (selected) Text("✓ محددة", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

private fun canonicalEditionId(storedId: String): String = when (storedId) {
    "husary" -> "ar.husary"
    "minshawi" -> "ar.minshawi"
    "abdulbasit" -> "ar.abdulbasit"
    "afasy" -> "ar.alafasy"
    "muaiqly" -> "ar.mahermuaiqly"
    "sudais" -> "ar.sudais"
    else -> storedId
}
