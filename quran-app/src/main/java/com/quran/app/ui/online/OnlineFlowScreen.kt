package com.quran.app.ui.online

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.quran.app.data.remote.AlQuranCloudRepository
import com.quran.app.data.remote.CloudAyah
import com.quran.app.data.remote.CloudSurah
import com.quran.app.data.preferences.QuranUserPreferences
import com.quran.app.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.launch

private enum class OnlineStage { CONNECTION, SURAH, RIWAYA, RECITER, READER }

private data class NetworkCheck(
    val connected: Boolean,
    val validated: Boolean,
    val downstreamKbps: Int,
    val quality: String
)

private data class RiwayaOption(val id: String, val title: String, val narrator: String)
private data class ReciterOption(val id: String, val name: String)

private val riwayat = listOf(
    RiwayaOption("hafs", "حفص عن عاصم", "حفص بن سليمان"),
    RiwayaOption("shuba", "شعبة عن عاصم", "شعبة بن عياش"),
    RiwayaOption("warsh", "ورش عن نافع", "ورش"),
    RiwayaOption("qaloon", "قالون عن نافع", "قالون"),
    RiwayaOption("duri_abu_amr", "الدوري عن أبي عمرو", "الدوري"),
    RiwayaOption("susi", "السوسي عن أبي عمرو", "السوسي")
)

private val reciters = listOf(
    ReciterOption("husary", "محمود خليل الحصري"),
    ReciterOption("minshawi", "محمد صديق المنشاوي"),
    ReciterOption("abdulbasit", "عبد الباسط عبد الصمد"),
    ReciterOption("afasy", "مشاري العفاسي"),
    ReciterOption("muaiqly", "ماهر المعيقلي"),
    ReciterOption("sudais", "عبد الرحمن السديس")
)

private val surahNames = listOf(
    "الفاتحة", "البقرة", "آل عمران", "النساء", "المائدة", "الأنعام", "الأعراف", "الأنفال",
    "التوبة", "يونس", "هود", "يوسف", "الرعد", "إبراهيم", "الحجر", "النحل", "الإسراء",
    "الكهف", "مريم", "طه", "الأنبياء", "الحج", "المؤمنون", "النور", "الفرقان", "الشعراء",
    "النمل", "القصص", "العنكبوت", "الروم", "لقمان", "السجدة", "الأحزاب", "سبأ", "فاطر",
    "يس", "الصافات", "ص", "الزمر", "غافر", "فصلت", "الشورى", "الزخرف", "الدخان",
    "الجاثية", "الأحقاف", "محمد", "الفتح", "الحجرات", "ق", "الذاريات", "الطور", "النجم",
    "القمر", "الرحمن", "الواقعة", "الحديد", "المجادلة", "الحشر", "الممتحنة", "الصف",
    "الجمعة", "المنافقون", "التغابن", "الطلاق", "التحريم", "الملك", "القلم", "الحاقة",
    "المعارج", "نوح", "الجن", "المزمل", "المدثر", "القيامة", "الإنسان", "المرسلات",
    "النبأ", "النازعات", "عبس", "التكوير", "الانفطار", "المطففين", "الانشقاق", "البروج",
    "الطارق", "الأعلى", "الغاشية", "الفجر", "البلد", "الشمس", "الليل", "الضحى",
    "الشرح", "التين", "العلق", "القدر", "البينة", "الزلزلة", "العاديات", "القارعة",
    "التكاثر", "العصر", "الهمزة", "الفيل", "قريش", "الماعون", "الكوثر", "الكافرون",
    "النصر", "المسد", "الإخلاص", "الفلق", "الناس"
)

@Composable
fun OnlineFlowScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val preferences = remember { UserPreferencesRepository(context) }
    val scope = rememberCoroutineScope()
    val savedPreferences by preferences.preferences.collectAsState(initial = QuranUserPreferences())
    var stage by remember { mutableStateOf(OnlineStage.CONNECTION) }
    val selectedModeTitle = "قراءة واستماع"
    var network by remember { mutableStateOf<NetworkCheck?>(null) }
    var apiAvailable by remember { mutableStateOf<Boolean?>(null) }
    var selectedSurah by remember { mutableStateOf<String?>(null) }
    var selectedSurahNumber by remember { mutableStateOf(1) }
    var cloudSurahs by remember { mutableStateOf<List<CloudSurah>>(emptyList()) }
    var loadingSurahs by remember { mutableStateOf(false) }
    var surahCatalogError by remember { mutableStateOf<String?>(null) }
    val cloudRepository = remember { AlQuranCloudRepository() }
    var search by remember { mutableStateOf("") }

    LaunchedEffect(stage) {
        if (stage == OnlineStage.SURAH && cloudSurahs.isEmpty()) {
            loadingSurahs = true
            surahCatalogError = null
            try {
                cloudSurahs = cloudRepository.getSurahs()
            } catch (error: Exception) {
                surahCatalogError = error.message ?: "تعذر تحميل فهرس السور"
            } finally {
                loadingSurahs = false
            }
        }
    }
    var selectedRiwaya by remember(savedPreferences.preferredRiwaya) { mutableStateOf(savedPreferences.preferredRiwaya) }
    var selectedReciter by remember(savedPreferences.preferredReciter) { mutableStateOf(savedPreferences.preferredReciter) }
    var showTafsir by remember(savedPreferences.showTafsirByDefault) { mutableStateOf(savedPreferences.showTafsirByDefault) }
    var notice by remember { mutableStateOf<String?>(null) }
    var showDownloadConsent by remember { mutableStateOf(false) }
    var tourCompleted by remember { mutableStateOf(context.getSharedPreferences("quran_first_run", Context.MODE_PRIVATE).getBoolean("reader_tour_completed", false)) }
    var tourStep by remember { mutableStateOf(0) }

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(onClick = {
                when (stage) {
                    OnlineStage.CONNECTION -> onBack()
                    OnlineStage.SURAH -> stage = OnlineStage.CONNECTION
                    OnlineStage.RIWAYA -> stage = OnlineStage.SURAH
                    OnlineStage.RECITER -> stage = OnlineStage.RIWAYA
                    OnlineStage.READER -> stage = OnlineStage.RECITER
                }
            }) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "رجوع")
                Text("رجوع")
            }
            Spacer(Modifier.weight(1f))
            Text(
                when (stage) {
                    OnlineStage.CONNECTION -> "فحص الاتصال"
                    OnlineStage.SURAH -> "اختيار السورة"
                    OnlineStage.RIWAYA -> "اختيار الرواية"
                    OnlineStage.RECITER -> "اختيار القارئ"
                    OnlineStage.READER -> selectedModeTitle
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        when (stage) {
            OnlineStage.CONNECTION -> ConnectionStep(
                network = network,
                apiAvailable = apiAvailable,
                onCheck = {
                    scope.launch {
                        val status = inspectNetwork(context)
                        network = status
                        apiAvailable = false
                        if (status.validated) {
                            try {
                                val catalogue = cloudRepository.getSurahs()
                                cloudSurahs = catalogue
                                apiAvailable = catalogue.size == 114
                            } catch (_: Exception) {
                                apiAvailable = false
                            }
                        }
                    }
                },
                onContinue = { stage = OnlineStage.SURAH }
            )
            OnlineStage.SURAH -> SurahStep(
                search = search,
                surahs = cloudSurahs,
                loading = loadingSurahs,
                error = surahCatalogError,
                onRetry = {
                    scope.launch {
                        loadingSurahs = true
                        surahCatalogError = null
                        try {
                            cloudSurahs = cloudRepository.getSurahs()
                        } catch (error: Exception) {
                            surahCatalogError = error.message ?: "تعذر تحميل فهرس السور"
                        } finally {
                            loadingSurahs = false
                        }
                    }
                },
                onSearch = { search = it },
                onSelect = {
                    selectedSurah = it.arabicName
                    selectedSurahNumber = it.number
                    stage = OnlineStage.RIWAYA
                }
            )
            OnlineStage.RIWAYA -> RiwayaStep(
                selected = selectedRiwaya,
                onSelect = {
                    selectedRiwaya = it
                    scope.launch { preferences.setPreferredRiwaya(it) }
                    stage = OnlineStage.RECITER
                }
            )
            OnlineStage.RECITER -> ReciterStep(
                selected = selectedReciter,
                onSelect = {
                    selectedReciter = it
                    scope.launch { preferences.setPreferredReciter(it) }
                },
                onContinue = { stage = OnlineStage.READER }
            )
            OnlineStage.READER -> ReaderStep(
                modeTitle = selectedModeTitle,
                surah = selectedSurah.orEmpty(),
                surahNumber = selectedSurahNumber,
                riwaya = riwayat.first { it.id == selectedRiwaya }.title,
                reciter = reciters.first { it.id == selectedReciter }.name,
                showTafsir = showTafsir,
                onToggleTafsir = { showTafsir = !showTafsir },
                onDownload = { showDownloadConsent = true },
                onShare = { notice = "ستتاح مشاركة الآيات كصورة بعد ربط نص قرآني موثّق وعرضه في الشاشة." },
                tourVisible = !tourCompleted,
                tourStep = tourStep,
                onTourStep = { tourStep = it },
                onTourFinished = {
                    tourCompleted = true
                    context.getSharedPreferences("quran_first_run", Context.MODE_PRIVATE)
                        .edit().putBoolean("reader_tour_completed", true).apply()
                }
            )
        }
    }

    if (showDownloadConsent) {
        AlertDialog(
            onDismissRequest = { showDownloadConsent = false },
            title = { Text("تنزيل السورة") },
            text = { Text("سيُنزّل التطبيق نص السورة وتفسيرها والتلاوة المتوافقة مع الرواية والقارئ المختارين، ويعرض تقدم التنزيل في إشعار عند توفر المصدر. Android لا يوفّر إذناً عاماً مستقلاً للتنزيل في الخلفية؛ سيستخدم التطبيق آلية النقل التي تناسب إصدار النظام.") },
            confirmButton = {
                TextButton(onClick = {
                    showDownloadConsent = false
                    notice = "لم يبدأ التنزيل بعد؛ لم تُربط حتى الآن مصادر موثوقة ومكتملة للنص والتفسير والتلاوة، ولن ننشئ روابط أو ملفات غير متحقق منها."
                }) { Text("موافقة والمتابعة") }
            },
            dismissButton = {
                TextButton(onClick = { showDownloadConsent = false }) { Text("إلغاء") }
            }
        )
    }

    notice?.let { message ->
        AlertDialog(
            onDismissRequest = { notice = null },
            confirmButton = { TextButton(onClick = { notice = null }) { Text("حسناً") } },
            title = { Text("تنبيه") },
            text = { Text(message) }
        )
    }
}

@Composable
private fun ConnectionStep(
    network: NetworkCheck?,
    apiAvailable: Boolean?,
    onCheck: () -> Unit,
    onContinue: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Surface(shape = RoundedCornerShape(64.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
            Icon(Icons.Rounded.Wifi, null, Modifier.padding(28.dp).size(54.dp), tint = MaterialTheme.colorScheme.primary)
        }
        Text("التحقق من الاتصال", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("نتحقق من وجود اتصال فعلي بالإنترنت قبل فتح محتوى القرآن.", textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                StatusLine("الاتصال بالشبكة", network?.let { if (it.connected) "متصل" else "غير متصل" } ?: "لم يُفحص بعد")
                Divider()
                StatusLine("الوصول إلى الإنترنت", network?.let { if (it.validated) "تم التحقق" else "غير مؤكد" } ?: "بانتظار الفحص")
                Divider()
                StatusLine("خادم القرآن AlQuran Cloud", when (apiAvailable) {
                    true -> "متاح"
                    false -> "غير متاح"
                    null -> "بانتظار الاختبار"
                })
                Divider()
                StatusLine("تقدير جودة الشبكة", network?.quality ?: "بانتظار الفحص")
                if (network != null && network.validated) {
                    Text("تقدير الجودة يعتمد على معلومات الشبكة التي يوفرها Android، وليس اختبار سرعة شاملًا.", 
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Button(onClick = onCheck, modifier = Modifier.fillMaxWidth()) { Text("فحص الاتصال") }
        if (network?.validated == true && apiAvailable == true) {
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) { Text("متابعة إلى اختيار السورة") }
        } else if (network != null) {
            Text(
                if (network.validated) "تعذر الوصول إلى خادم القرآن. تحقق من الاتصال ثم أعد الفحص."
                else "تحقق من اتصال Wi-Fi أو بيانات الهاتف ثم أعد الفحص.",
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun StatusLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.SemiBold)
    }
}

private fun inspectNetwork(context: Context): NetworkCheck {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val active = manager.activeNetwork
    val capabilities = active?.let { manager.getNetworkCapabilities(it) }
    val connected = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    val validated = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    val bandwidth = capabilities?.linkDownstreamBandwidthKbps ?: 0
    val quality = when {
        !validated -> "غير متاح"
        bandwidth >= 10_000 -> "تقدير مرتفع"
        bandwidth >= 1_500 -> "تقدير متوسط"
        bandwidth > 0 -> "تقدير منخفض"
        else -> "متصل؛ الجودة غير محددة"
    }
    return NetworkCheck(connected, validated, bandwidth, quality)
}

@Composable
private fun SurahStep(
    search: String,
    surahs: List<CloudSurah>,
    loading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onSearch: (String) -> Unit,
    onSelect: (CloudSurah) -> Unit
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("اختر السورة", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("فهرس السور وأعداد الآيات من AlQuran Cloud.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(
            value = search, onValueChange = onSearch, modifier = Modifier.fillMaxWidth(),
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            placeholder = { Text("ابحث باسم السورة") },
            singleLine = true
        )
        when {
            loading -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator()
                    Text("جارٍ تحميل فهرس السور")
                }
            }
            error != null -> Column(
                Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("تعذر تحميل فهرس السور", color = MaterialTheme.colorScheme.error)
                Text(error, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = onRetry) { Text("إعادة المحاولة") }
            }
            else -> {
                val filtered = surahs.filter {
                    it.arabicName.contains(search.trim(), ignoreCase = true) ||
                        it.englishName.contains(search.trim(), ignoreCase = true) ||
                        it.number.toString() == search.trim()
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(9.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    items(filtered) { item ->
                        Card(
                            Modifier.fillMaxWidth().clickable { onSelect(item) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("السورة ${item.number}", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary)
                                Text(item.arabicName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${item.verseCount} آية", style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RiwayaStep(selected: String, onSelect: (String) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("اختر الرواية", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("الرواية المفضلة أولاً، ويمكنك تغيير اختيارك في أي وقت من الإعدادات.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        val orderedRiwayat = listOfNotNull(riwayat.firstOrNull { it.id == selected }) + riwayat.filterNot { it.id == selected }
    orderedRiwayat.forEachIndexed { index, option ->
            Card(
                Modifier.fillMaxWidth().clickable { onSelect(option.id) },
                colors = CardDefaults.cardColors(
                    containerColor = if (selected == option.id) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(option.title, fontWeight = FontWeight.Bold)
                        Text("عن ${option.narrator}", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (selected == option.id) Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                    if (index == 0) Text("المفضلة", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
private fun ReciterStep(selected: String, onSelect: (String) -> Unit, onContinue: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("اختر القارئ", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("اختر قارئاً مفضلاً. تُحفظ اختياراتك للمرات القادمة. لا تتاح العينة الصوتية أو التلاوة إلا بعد توثيق توافق القارئ مع الرواية ومصدر التسجيل.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        val orderedReciters = listOfNotNull(reciters.firstOrNull { it.id == selected }) + reciters.filterNot { it.id == selected }
    orderedReciters.forEach { reciter ->
            Card(
                Modifier.fillMaxWidth().clickable { onSelect(reciter.id) },
                colors = CardDefaults.cardColors(
                    containerColor = if (selected == reciter.id) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Mic, null, tint = MaterialTheme.colorScheme.primary)
                        Text(reciter.name, Modifier.weight(1f).padding(horizontal = 10.dp), fontWeight = FontWeight.SemiBold)
                        if (selected == reciter.id) Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                    }
                    OutlinedButton(onClick = { }, enabled = false, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.PlayArrow, null)
                        Text("عينة صوتية · 7 ثوانٍ (تُتاح بعد توثيق التسجيل)")
                    }
                }
            }
        }
        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) { Text("متابعة بالقارئ المختار") }
    }
}

@Composable
private fun ReaderStep(
    modeTitle: String,
    surah: String,
    surahNumber: Int,
    riwaya: String,
    reciter: String,
    showTafsir: Boolean,
    onToggleTafsir: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    tourVisible: Boolean,
    tourStep: Int,
    onTourStep: (Int) -> Unit,
    onTourFinished: () -> Unit
) {
    val repository = remember { AlQuranCloudRepository() }
    var ayahs by remember(surahNumber) { mutableStateOf<List<CloudAyah>>(emptyList()) }
    var loadingAyahs by remember(surahNumber) { mutableStateOf(true) }
    var ayahError by remember(surahNumber) { mutableStateOf<String?>(null) }

    LaunchedEffect(surahNumber) {
        loadingAyahs = true
        ayahError = null
        try {
            ayahs = repository.getSurahText(surahNumber)
        } catch (error: Exception) {
            ayahError = error.message ?: "تعذر تحميل نص السورة"
        } finally {
            loadingAyahs = false
        }
    }

    val tour = listOf(
        "عرض الآيات" to "هذه الآيات محمّلة من AlQuran Cloud. أدوات التنقل المتقدمة ستُفعّل في مرحلة القراءة التالية.",
        "إظهار التفسير وإخفاؤه" to "يظهر التفسير أسفل الآيات. عند إخفائه تختفي مساحته وتتوسع مساحة عرض الآيات تلقائياً.",
        "تشغيل التلاوة وإيقافها" to "توجد أدوات تشغيل التلاوة وإيقافها مؤقتاً والتنقل بين الآيات. ستعمل عند ربط تسجيل موثوق ومتوافق.",
        "مشاركة الآيات" to "يمكنك إنشاء صورة للآية أو الآيات المعروضة، مع اختيار تضمين التفسير أو استبعاده.",
        "تنزيل السورة" to "نزّل محتوى السورة المتاح والمتوافق مع الرواية والقارئ المختارين لاستخدامه دون إنترنت."
    )
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text(surah, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                TextButton(onClick = onDownload) {
                    Icon(Icons.Rounded.CloudDownload, null)
                    Text("تنزيل السورة")
                }
            }
            Text("$riwaya · $reciter", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(modeTitle, style = MaterialTheme.typography.labelLarge)
                Text("عرض الآيات", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary)
            }
            Card(Modifier.weight(if (showTafsir) 0.68f else 1f).fillMaxWidth(), colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )) {
                when {
                    loadingAyahs -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator()
                            Text("جارٍ تحميل نص السورة من AlQuran Cloud")
                        }
                    }
                    ayahError != null -> Column(
                        Modifier.fillMaxSize().padding(20.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("تعذر تحميل السورة", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        Text(ayahError.orEmpty(), textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    else -> Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ayahs.forEach { ayah ->
                            Text(
                                text = "${ayah.text} ۞ ${ayah.numberInSurah}",
                                style = MaterialTheme.typography.headlineSmall,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            "المصدر: AlQuran Cloud · الإصدار: quran-uthmani",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (showTafsir) {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text("التفسير الميسر", fontWeight = FontWeight.Bold)
                        Text("سيظهر تفسير الآية بعد توثيق مصدر التفسير وحقوق استخدامه.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = onToggleTafsir) {
                    Text(if (showTafsir) "إخفاء التفسير" else "إظهار التفسير")
                }
                OutlinedButton(onClick = onShare) {
                    Icon(Icons.Rounded.Share, null)
                    Text("مشاركة الآيات")
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("مشغل التلاوة", fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {}, enabled = false) { Text("السابق") }
                        OutlinedButton(onClick = {}, enabled = false) { Text("تشغيل / إيقاف مؤقت") }
                        TextButton(onClick = {}, enabled = false) { Text("التالي") }
                    }
                    Text("تُفعّل أدوات الصوت بعد ربط تسجيل موثوق ومكتمل.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
            }
        }
        if (tourVisible) {
            Card(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("جولة شاشة القرآن · ${tourStep + 1} من ${tour.size}",
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(tour[tourStep].first, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(tour[tourStep].second, style = MaterialTheme.typography.bodyMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = onTourFinished) { Text("تخطي الجولة") }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (tourStep > 0) {
                                TextButton(onClick = { onTourStep(tourStep - 1) }) { Text("السابق") }
                            }
                            Button(onClick = {
                                if (tourStep == tour.lastIndex) onTourFinished()
                                else onTourStep(tourStep + 1)
                            }) { Text(if (tourStep == tour.lastIndex) "إنهاء" else "التالي") }
                        }
                    }
                }
            }
        }
    }
}
