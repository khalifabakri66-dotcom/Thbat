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
import androidx.compose.foundation.layout.weight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import com.quran.app.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.launch

private val riwayaChoices = listOf(
    "hafs" to "حفص عن عاصم",
    "shuba" to "شعبة عن عاصم",
    "warsh" to "ورش عن نافع",
    "qaloon" to "قالون عن نافع",
    "duri_abu_amr" to "الدوري عن أبي عمرو",
    "susi" to "السوسي عن أبي عمرو"
)

private val reciterChoices = listOf(
    "husary" to "محمود خليل الحصري",
    "minshawi" to "محمد صديق المنشاوي",
    "abdulbasit" to "عبد الباسط عبد الصمد",
    "afasy" to "مشاري العفاسي",
    "muaiqly" to "ماهر المعيقلي",
    "sudais" to "عبد الرحمن السديس"
)

@Composable
fun QuranChoicesSettingsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = remember(context) { UserPreferencesRepository(context) }
    val preferences by repository.preferences.collectAsState(
        initial = com.quran.app.data.preferences.QuranUserPreferences()
    )
    val scope = rememberCoroutineScope()
    var reciterExpanded by remember { mutableStateOf(false) }

    val selectedRiwaya = preferences.preferredRiwaya
    val selectedReciter = preferences.preferredReciter
    val reciterName = reciterChoices.firstOrNull { it.first == selectedReciter }?.second
        ?: reciterChoices.first().second

    Column(
        modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            "تفضيلات القراءة والاستماع",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            "اختر الرواية المفضلة؛ سيستخدمها التطبيق تلقائياً عند فتح السور.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text("الرواية المفضلة", fontWeight = FontWeight.SemiBold)
        RiwayaRow(
            first = riwayaChoices[0],
            second = riwayaChoices[1],
            selected = selectedRiwaya,
            onSelect = { id -> scope.launch { repository.setPreferredRiwaya(id) } }
        )
        RiwayaRow(
            first = riwayaChoices[2],
            second = riwayaChoices[3],
            selected = selectedRiwaya,
            onSelect = { id -> scope.launch { repository.setPreferredRiwaya(id) } }
        )
        RiwayaRow(
            first = riwayaChoices[4],
            second = riwayaChoices[5],
            selected = selectedRiwaya,
            onSelect = { id -> scope.launch { repository.setPreferredRiwaya(id) } }
        )

        Spacer(Modifier.height(4.dp))
        Text("القارئ المفضل", fontWeight = FontWeight.SemiBold)
        Card(
            Modifier.fillMaxWidth().clickable { reciterExpanded = true },
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(reciterName, modifier = Modifier.weight(1f))
                Text("تغيير", color = MaterialTheme.colorScheme.primary)
            }
        }
        DropdownMenu(
            expanded = reciterExpanded,
            onDismissRequest = { reciterExpanded = false }
        ) {
            reciterChoices.forEach { (id, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        reciterExpanded = false
                        scope.launch { repository.setPreferredReciter(id) }
                    }
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Text(
            "تنبيه: اختيار الرواية يحفظ تفضيلك فقط؛ لا يُتاح التشغيل إلا عند توثيق نص الرواية والتسجيل الصوتي وتوافقهما.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RiwayaRow(
    first: Pair<String, String>,
    second: Pair<String, String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        RiwayaChoiceCard(
            option = first,
            selected = selected == first.first,
            modifier = Modifier.weight(1f),
            onClick = { onSelect(first.first) }
        )
        RiwayaChoiceCard(
            option = second,
            selected = selected == second.first,
            modifier = Modifier.weight(1f),
            onClick = { onSelect(second.first) }
        )
    }
}

@Composable
private fun RiwayaChoiceCard(
    option: Pair<String, String>,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier.height(58.dp).clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        BoxlessRiwayaLabel(option.second, selected)
    }
}

@Composable
private fun BoxlessRiwayaLabel(name: String, selected: Boolean) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            name,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
        if (selected) {
            Text(
                "✓ محددة",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
