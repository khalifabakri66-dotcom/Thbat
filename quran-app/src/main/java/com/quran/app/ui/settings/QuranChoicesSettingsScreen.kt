package com.quran.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
    val preferences by repository.preferences.collectAsState(initial = com.quran.app.data.preferences.QuranUserPreferences())
    val scope = rememberCoroutineScope()
    var riwayaExpanded by remember { mutableStateOf(false) }
    var reciterExpanded by remember { mutableStateOf(false) }
    val riwayaName = riwayaChoices.firstOrNull { it.first == preferences.preferredRiwaya }?.second ?: riwayaChoices.first().second
    val reciterName = reciterChoices.firstOrNull { it.first == preferences.preferredReciter }?.second ?: reciterChoices.first().second

    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("تفضيلات القراءة والاستماع", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("سيستخدم التطبيق هذين الاختيارين تلقائياً في المرات القادمة. تأكد دائماً من توافق التسجيل المتاح مع الرواية المختارة.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Column {
            Text("الرواية المفضلة", fontWeight = FontWeight.SemiBold)
            Card(Modifier.fillMaxWidth().padding(top = 8.dp).clickable { riwayaExpanded = true },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(riwayaName, modifier = Modifier.weight(1f))
                    Text("تغيير", color = MaterialTheme.colorScheme.primary)
                }
            }
            DropdownMenu(expanded = riwayaExpanded, onDismissRequest = { riwayaExpanded = false }) {
                riwayaChoices.forEach { (id, name) ->
                    DropdownMenuItem(text = { Text(name) }, onClick = {
                        riwayaExpanded = false
                        scope.launch { repository.setPreferredRiwaya(id) }
                    })
                }
            }
        }
        Column {
            Text("القارئ المفضل", fontWeight = FontWeight.SemiBold)
            Card(Modifier.fillMaxWidth().padding(top = 8.dp).clickable { reciterExpanded = true },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(reciterName, modifier = Modifier.weight(1f))
                    Text("تغيير", color = MaterialTheme.colorScheme.primary)
                }
            }
            DropdownMenu(expanded = reciterExpanded, onDismissRequest = { reciterExpanded = false }) {
                reciterChoices.forEach { (id, name) ->
                    DropdownMenuItem(text = { Text(name) }, onClick = {
                        reciterExpanded = false
                        scope.launch { repository.setPreferredReciter(id) }
                    })
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Text("لا يعني اختيار القارئ أن جميع تسجيلاته متاحة لكل الروايات؛ سيُعرض التشغيل فقط عند توثيق التوافق والمصدر.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
