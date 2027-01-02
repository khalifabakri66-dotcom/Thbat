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
import com.quran.app.data.preferences.QuranUserPreferences
import com.quran.app.data.preferences.UserPreferencesRepository
import com.quran.app.data.remote.AlQuranCloudRecitersRepository
import com.quran.app.data.remote.AudioReciterEdition
import com.quran.app.data.remote.QuranAudioEditionPolicy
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
            "اختر الرواية التي يستخدمها التطبيق تلقائياً عند فتح السور. لا يعني اختيارها أن نصها أو تسجيلاتها متاحة.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        riwayaChoices.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { (id, name) ->
                    RiwayaChoiceCard(
                        option = id to name,
                        selected = preferences.preferredRiwaya == id,
                        enabled = !initialSetup || id == "hafs",
                        modifier = Modifier.weight(1f),
                        onClick = { scope.launch { repository.setPreferredRiwaya(id) } }
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (initialSetup) {
            Text(
                "حالياً الرواية المدعومة في تشغيل النص والتلاوة هي حفص عن عاصم. ستظهر الروايات الأخرى عند اكتمال التحقق من نصوصها وتسجيلاتها.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = {
                    scope.launch {
                        repository.setPreferredRiwaya("hafs")
                        repository.setRiwayaSelectionCompleted(true)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("اعتماد الرواية والمتابعة") }
        }
    }
}

@Composable
fun ReciterPreferenceScreen(modifier: Modifier = Modifier, initialSetup: Boolean = false) {
    val context = LocalContext.current
    val preferencesRepository = remember(context) { UserPreferencesRepository(context) }
    val preferences by preferencesRepository.preferences.collectAsStateWithLifecycle(initialValue = QuranUserPreferences())
    val catalogueRepository = remember { AlQuranCloudRecitersRepository() }
    val scope = rememberCoroutineScope()
    var editions by remember { mutableStateOf<List<AudioReciterEdition>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var search by remember { mutableStateOf("") }

    suspend fun loadCatalogue() {
        loading = true
        error = null
        try {
            // Refresh the provider catalogue whenever the selected riwaya changes.
            // Compatibility filtering below remains evidence-based and preserves provider order.
            editions = catalogueRepository.getArabicVerseByVerseEditions()
        } catch (failure: Exception) {
            error = failure.message ?: "تعذر تحميل قائمة القراء"
        } finally {
            loading = false
        }
    }

    LaunchedEffect(preferences.preferredRiwaya) {
        loadCatalogue()
    }

    val selectedId = canonicalEditionId(preferences.preferredReciter)
    val supportedIds = remember(preferences.preferredRiwaya) {
        QuranAudioEditionPolicy.supportedEditionIdsFor(preferences.preferredRiwaya)
    }
    val riwayaName = riwayaChoices.firstOrNull { it.first == preferences.preferredRiwaya }?.second
        ?: preferences.preferredRiwaya
    val compatibleEditions = remember(editions, preferences.preferredRiwaya) {
        QuranAudioEditionPolicy.compatibleEditions(editions, preferences.preferredRiwaya)
    }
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
        Text("القارئ المفضل", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            "الرواية المختارة: $riwayaName. تتغير القائمة تلقائياً لتعرض الإصدارات التي سجل التطبيق توافقها مع هذه الرواية فقط، مع الحفاظ على ترتيب AlQuran Cloud الأصلي.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (selectedId.isNotBlank() && selectedId !in supportedIds) {
            Text(
                "القارئ المحفوظ لا يوجد له إصدار متحقق التوافق مع الرواية الحالية. اختر قارئاً من القائمة؛ سيظل تفضيلك السابق محفوظاً إذا عدت إلى روايته.",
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
            loading -> Column(
                Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator()
                Text("جارٍ تحميل قائمة القراء…", modifier = Modifier.padding(top = 12.dp))
            }
            error != null -> Column(
                Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                TextButton(onClick = { scope.launch { loadCatalogue() } }) { Text("إعادة المحاولة") }
            }
            visibleEditions.isEmpty() -> Column(
                Modifier.fillMaxWidth().weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    when {
                        editions.isEmpty() -> "لا توجد إصدارات صوتية متاحة حالياً"
                        compatibleEditions.isEmpty() -> "لا توجد حالياً إصدارات ثبت توافقها مع $riwayaName"
                        else -> "لا توجد نتائج مطابقة"
                    },
                    textAlign = TextAlign.Center
                )
                if (editions.isEmpty()) TextButton(onClick = { scope.launch { loadCatalogue() } }) { Text("تحديث القائمة") }
            }
            else -> LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(visibleEditions, key = { it.identifier }) { edition ->
                    ReciterEditionCard(
                        edition = edition,
                        selected = selectedId == edition.identifier,
                        onClick = {
                            scope.launch { preferencesRepository.setPreferredReciter(edition.identifier) }
                        }
                    )
                }
            }
        }
        if (initialSetup) {
            Button(
                onClick = {
                    scope.launch { preferencesRepository.setReciterSelectionCompleted(true) }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = selectedId in supportedIds && !loading && error == null
            ) { Text("اعتماد القارئ والمتابعة") }
        }
        Text(
            "لا يوفّر فهرس AlQuran Cloud حقلاً موثوقاً للرواية؛ لذلك لا نستنتج التوافق من وجود التسجيل أو اسمه. الإصدارات غير المتحقق منها لا تظهر ضمن هذه القائمة.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
                    edition.identifier,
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
