package com.quran.app.ui.online

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.quran.app.data.remote.AlQuranCloudTafsirRepository
import com.quran.app.data.local.PlaybackAutoSaveStore
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quran.app.data.remote.AlQuranCloudRepository
import com.quran.app.data.remote.ExpectedAyah
import com.quran.app.data.remote.QuranAudioEditionPolicy
import com.quran.app.data.remote.QuranpediaRiwayaTextRepository
import com.quran.app.data.remote.CloudAyah
import com.quran.app.data.remote.CloudSurah
import com.quran.app.data.preferences.QuranUserPreferences
import com.quran.app.QuranApplication
import com.quran.app.playback.QuranPlaybackController
import androidx.media3.common.util.UnstableApi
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
    RiwayaOption("warsh", "ورش عن نافع", "ورش بن سعيد"),
    RiwayaOption("qaloon", "قالون عن نافع", "قالون بن عيسى"),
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

@OptIn(UnstableApi::class)
@Composable
fun OnlineFlowScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    playbackController: QuranPlaybackController
) {
    val context = LocalContext.current
    val playbackState by playbackController.state.collectAsStateWithLifecycle()
    val app = remember(context) { context.applicationContext as QuranApplication }
    val preferences = app.container.userPreferencesRepository
    val scope = rememberCoroutineScope()
    val savedPreferences by preferences.preferences.collectAsStateWithLifecycle(initialValue = QuranUserPreferences())
    var stage by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(OnlineStage.CONNECTION) }
    val selectedModeTitle = "قراءة واستماع"
    var network by remember { mutableStateOf<NetworkCheck?>(null) }
    var apiAvailable by remember { mutableStateOf<Boolean?>(null) }
    var checkingConnection by remember { mutableStateOf(false) }
    var selectedSurah by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    var selectedSurahNumber by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(1) }
    var cloudSurahs by remember { mutableStateOf<List<CloudSurah>>(emptyList()) }
    var loadingSurahs by remember { mutableStateOf(false) }
    var surahCatalogError by remember { mutableStateOf<String?>(null) }
    val cloudRepository = remember { AlQuranCloudRepository() }
    var search by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }

    // Reopen the active reading session when the mini-player is tapped.
    LaunchedEffect(playbackState.hasMediaItem, playbackState.currentSurahNumber) {
        val playingSurah = playbackState.currentSurahNumber
        if (playbackState.hasMediaItem && playingSurah in 1..surahNames.size) {
            selectedSurahNumber = playingSurah
            selectedSurah = surahNames[playingSurah - 1]
            stage = OnlineStage.READER
        }
    }

    LaunchedEffect(stage) {
        if (stage == OnlineStage.CONNECTION) {
            checkingConnection = true
            network = null
            apiAvailable = null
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
            checkingConnection = false
            if (status.validated && apiAvailable == true) stage = OnlineStage.SURAH
        }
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
    var selectedRiwaya by remember(savedPreferences.preferredRiwaya) {
        mutableStateOf(savedPreferences.preferredRiwaya)
    }
    var selectedReciter by remember(savedPreferences.preferredReciter) { mutableStateOf(savedPreferences.preferredReciter) }
    var showTafsir by remember(savedPreferences.showTafsirByDefault) { mutableStateOf(savedPreferences.showTafsirByDefault) }
    var notice by remember { mutableStateOf<String?>(null) }

    val handleFlowBack: () -> Unit = {
        when (stage) {
            OnlineStage.CONNECTION, OnlineStage.SURAH -> onBack()
            OnlineStage.RIWAYA -> stage = OnlineStage.SURAH
            OnlineStage.RECITER -> stage = OnlineStage.RIWAYA
            OnlineStage.READER -> stage = OnlineStage.SURAH
        }
    }
    BackHandler(enabled = stage != OnlineStage.CONNECTION) {
        handleFlowBack()
    }

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        if (stage != OnlineStage.CONNECTION) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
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
        }

        AnimatedContent(
            targetState = stage,
            transitionSpec = {
                (fadeIn(tween(200)) + slideInHorizontally(tween(240)) { it / 16 }) togetherWith
                    (fadeOut(tween(150)) + slideOutHorizontally(tween(200)) { -it / 20 })
            },
            label = "online-flow-stage"
        ) { currentStage ->
        when (currentStage) {
            OnlineStage.CONNECTION -> ConnectionStep(
                checking = checkingConnection,
                failed = !checkingConnection && network != null &&
                    (!network!!.validated || apiAvailable != true),
                onRetry = {
                    scope.launch {
                        checkingConnection = true
                        network = null
                        apiAvailable = null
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
                        checkingConnection = false
                        if (status.validated && apiAvailable == true) stage = OnlineStage.SURAH
                    }
                }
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
                    // Reader and riwaya preferences are changed only in Settings.
                    stage = OnlineStage.READER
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
                riwaya = riwayat.firstOrNull { it.id == selectedRiwaya }?.title ?: selectedRiwaya,
                riwayaId = selectedRiwaya,
                reciterId = selectedReciter,
                reciterName = reciters.firstOrNull { it.id == selectedReciter }?.name
                    ?: QuranAudioEditionPolicy.reciterNameFor(selectedReciter) ?: selectedReciter,
                showTafsir = showTafsir,
                onToggleTafsir = { showTafsir = !showTafsir },
                onDownload = {
                    notice = "التنزيل الصوتي المحلي لم يُفعّل بعد؛ نحتاج تأكيد حق حفظ كل تسجيل من صاحبه أو مصدره. التشغيل المباشر متاح عند اكتمال التحقق."
                },
                onShare = { notice = "ستتاح مشاركة الآيات كصورة بعد ربط نص قرآني موثّق وعرضه في الشاشة." },
                playbackController = playbackController
            )
        }
        }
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
    checking: Boolean,
    failed: Boolean,
    onRetry: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "إِنَّ اللَّهَ مَعَ الصَّابِرِينَ",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "البقرة: ١٥٣",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(28.dp))
        if (checking) {
            CircularProgressIndicator()
        } else if (failed) {
            Text(
                "تعذّر الاتصال بمصدر القرآن. أعد المحاولة عند توفر الإنترنت.",
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(14.dp))
            OutlinedButton(onClick = onRetry) { Text("إعادة المحاولة") }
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
                            Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).clickable { onSelect(item) },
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
        Text("المتاح حالياً للنص المتصل هو حفص عن عاصم فقط. لن نعرض روايات أخرى قبل التحقق من نصوصها ومطابقتها.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        val orderedRiwayat = listOfNotNull(riwayat.firstOrNull { it.id == selected }) + riwayat.filterNot { it.id == selected }
    orderedRiwayat.forEachIndexed { index, option ->
            Card(
                Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).clickable { onSelect(option.id) },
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
    var hasChosenReciter by remember { mutableStateOf(false) }
    val selectedReciterName = reciters.firstOrNull { it.id == selected }?.name.orEmpty()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("اختر القارئ", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("يمكنك حفظ تفضيل القارئ، لكن هذا لا يعني أن تسجيله متاح حالياً. لن تتاح العينة أو التلاوة حتى نتحقق من تسجيل السورة كاملاً وتوافقه مع الرواية ومصدره.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        val orderedReciters = listOfNotNull(reciters.firstOrNull { it.id == selected }) + reciters.filterNot { it.id == selected }
    orderedReciters.forEach { reciter ->
            Card(
                Modifier.fillMaxWidth().sizeIn(minHeight = 48.dp).clickable {
                    onSelect(reciter.id)
                    hasChosenReciter = true
                },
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
        if (hasChosenReciter) {
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
                Text("متابعة بالقارئ: $selectedReciterName")
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ReaderStep(
    modeTitle: String,
    surah: String,
    surahNumber: Int,
    riwaya: String,
    riwayaId: String,
    reciterId: String,
    reciterName: String,
    showTafsir: Boolean,
    onToggleTafsir: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    playbackController: QuranPlaybackController
) {
    val playbackState by playbackController.state.collectAsStateWithLifecycle()
    val repository = remember { AlQuranCloudRepository() }
    val riwayaTextRepository = remember { QuranpediaRiwayaTextRepository() }
    var activeReciterName by remember(reciterId, riwayaId) { mutableStateOf(reciterName) }
    var quranFontFamily by remember(riwayaId) { mutableStateOf<FontFamily>(FontFamily.Default) }
    val context = LocalContext.current
    val app = remember(context) { context.applicationContext as QuranApplication }
    val userPreferences by app.container.userPreferencesRepository.preferences.collectAsStateWithLifecycle(
        initialValue = QuranUserPreferences()
    )
    val tafsirRepository = remember(context, userPreferences.preferredTafsir) {
        AlQuranCloudTafsirRepository(context.applicationContext, userPreferences.preferredTafsir)
    }
    val tafsirViewModel: TafsirViewModel = viewModel(
        key = "tafsir-$surahNumber-${userPreferences.preferredTafsir}",
        factory = remember(tafsirRepository) { TafsirViewModelFactory(tafsirRepository) }
    )
    val tafsirState by tafsirViewModel.uiState.collectAsStateWithLifecycle()
    var selectedVerseNumber by androidx.compose.runtime.saveable.rememberSaveable(surahNumber) { mutableStateOf(1) }
    // 1, 2, 3, 5 show a window beginning at the selected ayah; 0 shows the full surah.
    var displayAyahCount by androidx.compose.runtime.saveable.rememberSaveable(surahNumber) { mutableStateOf(1) }
    LaunchedEffect(surahNumber, userPreferences.preferredTafsir) { tafsirViewModel.load(surahNumber, forceRefresh = true) }
    LaunchedEffect(playbackState.currentSurahNumber, playbackState.currentVerseNumber) {
        if (playbackState.currentSurahNumber == surahNumber &&
            playbackState.currentVerseNumber in 1..286
        ) selectedVerseNumber = playbackState.currentVerseNumber
    }


    var ayahs by remember(surahNumber) { mutableStateOf<List<CloudAyah>>(emptyList()) }
    var loadingAyahs by remember(surahNumber) { mutableStateOf(true) }
    var ayahError by remember(surahNumber) { mutableStateOf<String?>(null) }
    var audioTracks by remember(surahNumber, reciterId, riwayaId) {
        mutableStateOf(emptyList<com.quran.app.domain.model.VerifiedAudioTrack>())
    }
    var loadingAudio by remember(surahNumber, reciterId, riwayaId) { mutableStateOf(false) }
    var audioError by remember(surahNumber, reciterId, riwayaId) { mutableStateOf<String?>(null) }
    val audioReady = audioTracks.isNotEmpty() && ayahs.isNotEmpty() &&
        audioTracks.map { it.verseNumber }.distinct().sorted() == (1..ayahs.size).toList()

    // Playback-driven local saving: persist the current ayah and the next two
    // only while audio is actively playing. Pausing releases this automatic work.
    val autoSaveStore = remember(context) {
        PlaybackAutoSaveStore(context.applicationContext)
    }
    LaunchedEffect(
        playbackState.isPlaying,
        playbackState.currentSurahNumber,
        playbackState.currentVerseNumber,
        surahNumber,
        riwayaId,
        ayahs,
        tafsirState.verses
    ) {
        if (
            playbackState.isPlaying &&
            playbackState.currentSurahNumber == surahNumber &&
            playbackState.currentVerseNumber in 1..ayahs.size
        ) {
            autoSaveStore.savePlaybackWindow(
                surahNumber = surahNumber,
                riwayaId = riwayaId,
                currentVerseNumber = playbackState.currentVerseNumber,
                verses = ayahs,
                tafsirByVerse = tafsirState.verses
            )
        }
    }

    LaunchedEffect(surahNumber, reciterId, riwayaId) {
        loadingAyahs = true
        loadingAudio = false
        ayahError = null
        audioError = null
        audioTracks = emptyList()
        quranFontFamily = FontFamily.Default
        try {
            val loadedAyahs = if (riwayaId == "hafs") {
                repository.getSurahText(surahNumber)
            } else {
                val riwayaText = riwayaTextRepository.getSurahText(surahNumber, riwayaId)
                quranFontFamily = riwayaTextRepository.loadFontFamily(riwayaText.fontUrl, context.cacheDir)
                riwayaText.ayahs
            }
            ayahs = loadedAyahs
            loadingAyahs = false

            loadingAudio = true
            val verified = app.container.reciterCatalogueRepository.getVerifiedSurahTracks(
                riwayaId = riwayaId,
                selectedEditionId = reciterId,
                surahNumber = surahNumber,
                expectedAyahs = loadedAyahs.map {
                    ExpectedAyah(it.numberInSurah, it.globalNumber, it.mushafId)
                }
            )
            require(verified.size == loadedAyahs.size) {
                "لم يكتمل ربط جميع آيات السورة بالتسجيل"
            }
            audioTracks = verified
            activeReciterName = verified.firstOrNull()?.reciterName ?: reciterName
        } catch (error: Exception) {
            if (ayahs.isEmpty()) {
                ayahError = error.message ?: "تعذر تحميل نص السورة"
            } else {
                audioError = error.message ?: "تعذر التحقق من تسجيل السورة"
            }
        } finally {
            loadingAyahs = false
            loadingAudio = false
        }
    }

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
            Text(riwaya, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text(modeTitle, style = MaterialTheme.typography.labelLarge)
                Text("عدد الآيات المعروضة", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically) {
                listOf(1, 2, 3, 5, 0).forEach { count ->
                    val label = if (count == 0) "الكل" else count.toString()
                    val selected = displayAyahCount == count
                    TextButton(
                        onClick = { displayAyahCount = count },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Card(Modifier.weight(if (showTafsir) 0.58f else 1f).fillMaxWidth(), colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )) {
                when {
                    loadingAyahs -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator()
                            Text(if (riwayaId == "hafs") "جارٍ تحميل نص حفص من AlQuran Cloud" else "جارٍ تحميل نص الرواية من Quranpedia")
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
                    else -> {
                        val visibleAyahs = if (displayAyahCount == 0) ayahs else
                            ayahs.filter { it.numberInSurah in selectedVerseNumber until (selectedVerseNumber + displayAyahCount) }
                        val readingModifier = if (displayAyahCount == 1) {
                            Modifier.fillMaxSize()
                                .pointerInput(surahNumber, selectedVerseNumber, ayahs.size) {
                                    var dragDistance = 0f
                                    detectVerticalDragGestures(
                                        onVerticalDrag = { change, amount ->
                                            change.consume()
                                            dragDistance += amount
                                        },
                                        onDragEnd = {
                                            val threshold = 48.dp.toPx()
                                            when {
                                                dragDistance <= -threshold ->
                                                    selectedVerseNumber = (selectedVerseNumber + 1).coerceAtMost(ayahs.size)
                                                dragDistance >= threshold ->
                                                    selectedVerseNumber = (selectedVerseNumber - 1).coerceAtLeast(1)
                                            }
                                            dragDistance = 0f
                                        },
                                        onDragCancel = { dragDistance = 0f }
                                    )
                                }
                                .semantics {
                                    customActions = listOf(
                                        CustomAccessibilityAction("الآية التالية") {
                                            if (selectedVerseNumber < ayahs.size) {
                                                selectedVerseNumber += 1
                                                true
                                            } else false
                                        },
                                        CustomAccessibilityAction("الآية السابقة") {
                                            if (selectedVerseNumber > 1) {
                                                selectedVerseNumber -= 1
                                                true
                                            } else false
                                        }
                                    )
                                }
                                .padding(14.dp)
                        } else {
                            Modifier.fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .semantics {
                                    customActions = listOf(
                                        CustomAccessibilityAction("الآية التالية") {
                                            if (selectedVerseNumber < ayahs.size) {
                                                selectedVerseNumber += 1
                                                true
                                            } else false
                                        },
                                        CustomAccessibilityAction("الآية السابقة") {
                                            if (selectedVerseNumber > 1) {
                                                selectedVerseNumber -= 1
                                                true
                                            } else false
                                        }
                                    )
                                }
                                .padding(14.dp)
                        }
                        Column(
                            readingModifier,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (displayAyahCount == 1) {
                                Text(
                                    "اسحب للأعلى للآية التالية، وللأسفل للسابقة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            visibleAyahs.forEach { ayah ->
                                val isCurrentPlaybackAyah =
                                    playbackState.currentSurahNumber == surahNumber &&
                                        playbackState.currentVerseNumber == ayah.numberInSurah
                                val isSelectedAyah = selectedVerseNumber == ayah.numberInSurah
                                Surface(
                                    modifier = Modifier.fillMaxWidth()
                                        .sizeIn(minHeight = 48.dp)
                                        .clickable { selectedVerseNumber = ayah.numberInSurah },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isCurrentPlaybackAyah || isSelectedAyah)
                                        MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "${ayah.text} ۞ ${ayah.numberInSurah}",
                                        modifier = Modifier.fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 16.dp),
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = quranFontFamily,
                                            fontWeight = FontWeight.Normal
                                        ),
                                        textAlign = TextAlign.Center,
                                        color = if (isCurrentPlaybackAyah || isSelectedAyah)
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            if (displayAyahCount == 1) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TextButton(
                                        onClick = { selectedVerseNumber = (selectedVerseNumber - 1).coerceAtLeast(1) },
                                        enabled = selectedVerseNumber > 1,
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("الآية السابقة") }
                                    TextButton(
                                        onClick = { selectedVerseNumber = (selectedVerseNumber + 1).coerceAtMost(ayahs.size) },
                                        enabled = selectedVerseNumber < ayahs.size,
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                    ) { Text("الآية التالية") }
                                }
                            }
                            Text(
                                if (riwayaId == "hafs") "المصدر: AlQuran Cloud · الإصدار: quran-uthmani" else "المصدر: Quranpedia · مصحف الرواية المختارة",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            if (showTafsir) {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )) {
                    Column(Modifier.fillMaxWidth().padding(12.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val selectedAyah = ayahs.firstOrNull { it.numberInSurah == selectedVerseNumber }
                        val tafsirVerseNumber = selectedAyah?.hafsVerseNumber ?: selectedVerseNumber
                        Text("${userPreferences.preferredTafsirName} · الآية $selectedVerseNumber", fontWeight = FontWeight.Bold)
                        when {
                            tafsirState.isLoading -> Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("جارٍ تحميل التفسير من AlQuran Cloud")
                            }
                            tafsirState.verses[tafsirVerseNumber] != null -> {
                                Text(tafsirState.verses.getValue(tafsirVerseNumber).text,
                                    style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    if (tafsirState.fromCache) "مصدر محفوظ على الجهاز · AlQuran Cloud"
                                    else "المصدر: AlQuran Cloud · ar.muyassar · مجمع الملك فهد",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            tafsirState.error != null -> {
                                Text(tafsirState.error.orEmpty(), color = MaterialTheme.colorScheme.error)
                                OutlinedButton(onClick = { tafsirViewModel.load(surahNumber, forceRefresh = true) }) {
                                    Text("إعادة المحاولة")
                                }
                            }
                            else -> Text("لا يتوفر تفسير موثوق لهذه الآية في الاستجابة الحالية.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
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
            Row(
                Modifier.fillMaxWidth().padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        if (playbackState.currentSurahNumber == surahNumber && playbackState.hasMediaItem) {
                            playbackController.togglePlayPause()
                        } else {
                            playbackController.playVerifiedSurah(
                                tracks = audioTracks,
                                surahName = surah,
                                riwayaName = riwaya
                            )
                        }
                    },
                    enabled = !loadingAudio && audioReady
                ) {
                    Icon(Icons.Rounded.PlayArrow, null)
                    Text(if (playbackState.currentSurahNumber == surahNumber && playbackState.isPlaying)
                        "إيقاف مؤقت" else "تشغيل التلاوة")
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        when {
                            loadingAudio -> "جارٍ التحقق من تسجيلات $activeReciterName…"
                            playbackState.errorMessage.isNotBlank() -> playbackState.errorMessage
                            audioReady ->
                                "$activeReciterName · $riwaya · تسجيل متصل مع توقيت الآيات"
                            audioError != null -> audioError.orEmpty()
                            else -> "لا يتوفر تسجيل مكتمل ومتحقق لهذه السورة."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (audioError != null || playbackState.errorMessage.isNotBlank())
                            MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
