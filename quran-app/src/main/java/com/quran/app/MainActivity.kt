package com.quran.app

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.LocalIndication
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import com.quran.app.data.preferences.QuranUserPreferences
import com.quran.app.data.preferences.ThemeMode
import com.quran.app.playback.QuranMiniPlayer
import com.quran.app.playback.QuranPlaybackController
import com.quran.app.ui.downloads.DownloadsScreen
import com.quran.app.ui.online.OnlineFlowScreen
import com.quran.app.ui.settings.AppearanceSettingsScreen
import com.quran.app.ui.settings.HafsReciterPreferenceScreen
import com.quran.app.ui.settings.ShubahReciterPreferenceScreen
import com.quran.app.ui.settings.WarshReciterPreferenceScreen
import com.quran.app.ui.settings.QalunReciterPreferenceScreen
import com.quran.app.ui.settings.DuriReciterPreferenceScreen
import com.quran.app.ui.settings.SusiReciterPreferenceScreen
import com.quran.app.ui.settings.SelectedRiwayaReciterPreferenceScreen
import com.quran.app.ui.settings.RiwayaPreferenceScreen
import com.quran.app.ui.settings.TafsirPreferenceScreen
import com.quran.app.ui.theme.QuranTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val preferencesRepository = remember { (application as QuranApplication).container.userPreferencesRepository }
            val preferences by preferencesRepository.preferences.collectAsStateWithLifecycle(
                initialValue = QuranUserPreferences()
            )
            val darkTheme = when (preferences.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                QuranTheme(darkTheme = darkTheme) {
                    var showStartupSplash by rememberSaveable { mutableStateOf(true) }
                    LaunchedEffect(Unit) {
                        delay(STARTUP_SPLASH_DURATION_MS)
                        showStartupSplash = false
                    }
                    if (showStartupSplash) QuranStartupSplash() else StartupGate()
                }
            }
        }
    }
}


@Composable
private fun QuranStartupSplash() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF173D31),
                        Color(0xFF0B2A21),
                        Color(0xFF071F19)
                    )
                )
            )
            .padding(22.dp)
            .border(1.dp, Color(0xFFB9954E), RoundedCornerShape(30.dp))
            .padding(horizontal = 24.dp, vertical = 38.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Text(
                text = "۞",
                color = Color(0xFFE4C47A),
                style = MaterialTheme.typography.displaySmall
            )
            Text(
                text = "القرآن الكريم",
                color = Color(0xFFE4C47A),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Box(
                Modifier.fillMaxWidth(0.72f).height(1.dp)
                    .background(Color(0xFFB9954E))
            )
            Text(
                text = "﴿وَمَا فَرَّطْنَا فِي الْكِتَابِ مِن شَيْءٍ﴾",
                color = Color(0xFFFFF2D2),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
            Text(
                text = "سورة الأنعام  •  الآية 38",
                color = Color(0xFFE4C47A),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "۞",
                color = Color(0xFFE4C47A),
                style = MaterialTheme.typography.displaySmall
            )
        }
    }
}

@Composable
private fun StartupGate() {
    val context = LocalContext.current
    val startupPreferences = remember(context) {
        context.getSharedPreferences("startup_permissions", android.content.Context.MODE_PRIVATE)
    }
    var permissionFlowFinished by rememberSaveable {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                startupPreferences.getBoolean("notification_prompt_completed", false) ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        startupPreferences.edit()
            .putBoolean("notification_prompt_completed", true)
            .apply()
        permissionFlowFinished = true
    }

    val userPreferencesRepository = remember(context) {
        (context.applicationContext as QuranApplication).container.userPreferencesRepository
    }
    val userPreferences by userPreferencesRepository.preferences.collectAsStateWithLifecycle(
        initialValue = QuranUserPreferences()
    )
    val startupScreen = when {
        !permissionFlowFinished -> StartupScreen.PERMISSION
        !userPreferences.hasCompletedRiwayaSelection -> StartupScreen.RIWAYA
        !userPreferences.hasCompletedReciterSelection -> StartupScreen.RECITER
        !userPreferences.hasCompletedTafsirSelection -> StartupScreen.TAFSIR
        else -> StartupScreen.APP
    }

    AnimatedContent(
        targetState = startupScreen,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            (
                fadeIn(animationSpec = tween(durationMillis = 560, delayMillis = 50)) +
                    scaleIn(
                        initialScale = 0.965f,
                        animationSpec = tween(durationMillis = 560, delayMillis = 50)
                    ) +
                    slideInVertically(
                        animationSpec = tween(durationMillis = 560, delayMillis = 50)
                    ) { fullHeight -> fullHeight / 36 }
                ) togetherWith (
                fadeOut(animationSpec = tween(durationMillis = 460)) +
                    scaleOut(
                        targetScale = 1.025f,
                        animationSpec = tween(durationMillis = 460)
                    ) +
                    slideOutVertically(
                        animationSpec = tween(durationMillis = 460)
                    ) { fullHeight -> -fullHeight / 48 }
                )
        },
        label = "startup_screen_transition"
    ) { targetScreen ->
        when (targetScreen) {
            StartupScreen.PERMISSION -> NotificationPermissionIntro(
                onRequestPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        startupPreferences.edit()
                            .putBoolean("notification_prompt_completed", true)
                            .apply()
                        permissionFlowFinished = true
                    }
                },
                onContinueWithout = {
                    startupPreferences.edit()
                        .putBoolean("notification_prompt_completed", true)
                        .apply()
                    permissionFlowFinished = true
                }
            )
            StartupScreen.RIWAYA -> RiwayaPreferenceScreen(initialSetup = true)
            StartupScreen.RECITER -> SelectedRiwayaReciterPreferenceScreen(initialSetup = true)
            StartupScreen.TAFSIR -> TafsirPreferenceScreen(initialSetup = true)
            StartupScreen.APP -> QuranApp()
        }
    }
}

private enum class StartupScreen { PERMISSION, RIWAYA, RECITER, TAFSIR, APP }

private const val STARTUP_SPLASH_DURATION_MS = 3_000L

@Composable
private fun NotificationPermissionIntro(
    onRequestPermission: () -> Unit,
    onContinueWithout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(R.drawable.quran_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.size(76.dp)
        )
        Spacer(Modifier.height(22.dp))
        Text(
            text = "إذن الإشعارات",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "نحتاج هذا الإذن لعرض تقدم تنزيل السور والتنبيه بحالة التلاوة عند تشغيلها خارج التطبيق. يمكنك المتابعة دون الإذن، مع عدم ظهور هذه الإشعارات.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))
        androidx.compose.material3.Button(
            onClick = onRequestPermission,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("السماح بالإشعارات")
        }
        androidx.compose.material3.TextButton(
            onClick = onContinueWithout,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("المتابعة دون تفعيلها")
        }
    }
}

private enum class Destination {
    HOME, ONLINE_FLOW, PHONE, SETTINGS, RIWAYA_CHOICES,
    RECITER_HAFS, RECITER_SHUBAH, RECITER_WARSH, RECITER_QALUN, RECITER_DURI, RECITER_SUSI,
    TAFSIR_CHOICES, APPEARANCE, SOURCES, ABOUT
}

private fun parentOf(destination: Destination): Destination = when (destination) {
    Destination.HOME -> Destination.HOME
    Destination.ONLINE_FLOW, Destination.PHONE, Destination.SETTINGS -> Destination.HOME
    Destination.RIWAYA_CHOICES, Destination.RECITER_HAFS, Destination.RECITER_SHUBAH,
    Destination.RECITER_WARSH, Destination.RECITER_QALUN, Destination.RECITER_DURI,
    Destination.RECITER_SUSI, Destination.TAFSIR_CHOICES, Destination.APPEARANCE,
    Destination.SOURCES, Destination.ABOUT -> Destination.SETTINGS
}

@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuranApp() {
    val context = LocalContext.current
    val playbackController = remember(context) { QuranPlaybackController(context) }
    val playbackState by playbackController.state.collectAsStateWithLifecycle()
    val userPreferences by (context.applicationContext as QuranApplication)
        .container.userPreferencesRepository.preferences.collectAsStateWithLifecycle(initialValue = QuranUserPreferences())
    val saveableStateHolder = rememberSaveableStateHolder()
    DisposableEffect(playbackController) {
        onDispose { playbackController.close() }
    }

    var destination by rememberSaveable { mutableStateOf(Destination.HOME) }
    BackHandler(enabled = destination != Destination.HOME) {
        destination = parentOf(destination)
    }

    val title = when (destination) {
        Destination.HOME -> "القرآن الكريم"
        Destination.ONLINE_FLOW -> "من الإنترنت"
        Destination.PHONE -> "من الهاتف"
        Destination.SETTINGS -> "الإعدادات"
        Destination.RIWAYA_CHOICES -> "الرواية المفضلة"
        Destination.RECITER_HAFS -> "قراء حفص عن عاصم"
        Destination.RECITER_SHUBAH -> "قراء شعبة عن عاصم"
        Destination.RECITER_WARSH -> "قراء ورش عن نافع"
        Destination.RECITER_QALUN -> "قراء قالون عن نافع"
        Destination.RECITER_DURI -> "قراء الدوري عن أبي عمرو"
        Destination.RECITER_SUSI -> "قراء السوسي عن أبي عمرو"
        Destination.TAFSIR_CHOICES -> "اختيار المفسّر"
        Destination.APPEARANCE -> "المظهر واللغة"
        Destination.SOURCES -> "مصادر المحتوى"
        Destination.ABOUT -> "حول التطبيق"
    }

    Scaffold(
        bottomBar = {
            if (playbackState.hasMediaItem) {
                QuranMiniPlayer(
                    state = playbackState,
                    onOpen = { destination = Destination.ONLINE_FLOW },
                    onToggle = { playbackController.togglePlayPause() },
                    onClose = { playbackController.closePlayback() }
                )
            }
        },
        topBar = {
            if (destination != Destination.HOME && destination != Destination.ONLINE_FLOW) {
                TopAppBar(title = { Text(title, fontWeight = FontWeight.SemiBold) })
            }
        }
    ) { padding ->
        AnimatedContent(
            targetState = destination,
            transitionSpec = {
                (fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 14 }) togetherWith
                    (fadeOut(tween(160)) + slideOutHorizontally(tween(220)) { -it / 18 })
            },
            label = "app-destination-transition"
        ) { target ->
            val destinationStateKey = if (target == Destination.ONLINE_FLOW) {
                "${target.name}-${userPreferences.preferredRiwaya}"
            } else {
                target.name
            }
            saveableStateHolder.SaveableStateProvider(destinationStateKey) {
                when (target) {
                    Destination.HOME -> HomeScreen(
                        Modifier.padding(padding),
                        onOnline = { destination = Destination.ONLINE_FLOW },
                        onPhone = { destination = Destination.PHONE },
                        onSettings = { destination = Destination.SETTINGS }
                    )
                    Destination.ONLINE_FLOW -> OnlineFlowScreen(
                        modifier = Modifier.padding(padding),
                        onBack = { destination = Destination.HOME },
                        playbackController = playbackController
                    )
                    Destination.PHONE -> DownloadsScreen(Modifier.padding(padding))
                    Destination.SETTINGS -> SectionMenu(
                        Modifier.padding(padding),
                        listOf(
                            "الرواية المفضلة" to Icons.Rounded.Headphones,
                            "القارئ المفضل" to Icons.Rounded.Headphones,
                            "اختيار المفسّر" to Icons.Rounded.Cloud,
                            "المظهر واللغة" to Icons.Rounded.Palette,
                            "مصادر المحتوى" to Icons.Rounded.Cloud,
                            "حول التطبيق" to Icons.Rounded.Info
                        )
                    ) { index ->
                        destination = when (index) {
                            0 -> Destination.RIWAYA_CHOICES
                            1 -> when (userPreferences.preferredRiwaya) {
                                "shuba" -> Destination.RECITER_SHUBAH
                                "warsh" -> Destination.RECITER_WARSH
                                "qaloon" -> Destination.RECITER_QALUN
                                "duri_abu_amr" -> Destination.RECITER_DURI
                                "susi" -> Destination.RECITER_SUSI
                                else -> Destination.RECITER_HAFS
                            }
                            2 -> Destination.TAFSIR_CHOICES
                            3 -> Destination.APPEARANCE
                            4 -> Destination.SOURCES
                            else -> Destination.ABOUT
                        }
                    }
                    Destination.RIWAYA_CHOICES -> RiwayaPreferenceScreen(Modifier.padding(padding))
                    Destination.RECITER_HAFS -> HafsReciterPreferenceScreen(Modifier.padding(padding))
                    Destination.RECITER_SHUBAH -> ShubahReciterPreferenceScreen(Modifier.padding(padding))
                    Destination.RECITER_WARSH -> WarshReciterPreferenceScreen(Modifier.padding(padding))
                    Destination.RECITER_QALUN -> QalunReciterPreferenceScreen(Modifier.padding(padding))
                    Destination.RECITER_DURI -> DuriReciterPreferenceScreen(Modifier.padding(padding))
                    Destination.RECITER_SUSI -> SusiReciterPreferenceScreen(Modifier.padding(padding))
                    Destination.TAFSIR_CHOICES -> TafsirPreferenceScreen()
                    Destination.APPEARANCE -> AppearanceSettingsScreen(Modifier.padding(padding))
                    Destination.SOURCES -> PlaceholderScreen(
                        Modifier.padding(padding), "مصادر المحتوى",
                        "مصدر النص: AlQuran Cloud (quran-uthmani). مصدر التلاوة: فهرس الإصدارات الصوتية العربية من AlQuran Cloud، مع عرض الإصدارات آية بآية بالترتيب الأصلي للمصدر. لا يعني ظهور إصدار في القائمة اعتماد روايته أو ترخيصه للتشغيل أو التنزيل. يُعرض المصدر واسم القارئ، ويُستخدم البث عبر الإنترنت فقط. شروط المصدر تسمح بالبث للاستخدام الشخصي والتعليمي وتُبقي حقوق التسجيل للقارئ؛ يلزم فحص حقوق إضافي قبل أي توزيع تجاري أو ربحي. التفسير الميسّر: AlQuran Cloud (ar.muyassar)، من مجمع الملك فهد لطباعة المصحف الشريف. يجلب التطبيق تفسير السورة كاملاً، ويتحقق من عدد الآيات وترقيمها، ثم يحفظ نسخة محلية آمنة للعمل دون اتصال. هذا التخزين لا يعني اكتمال تنزيل بقية مكونات السورة."
                    )
                    Destination.ABOUT -> PlaceholderScreen(
                        Modifier.padding(padding), "حول التطبيق",
                        "القرآن الكريم · الإصدار 0.1.0\nتطبيق مستقل داخل مستودع ثبات، بحزمة Android ومعمارية وموارد منفصلة."
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    modifier: Modifier = Modifier,
    onOnline: () -> Unit,
    onPhone: () -> Unit,
    onSettings: () -> Unit
) {
    Column(
        modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .padding(bottom = 10.dp)
                    .size(82.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.quran_launcher_foreground),
                    contentDescription = null,
                    modifier = Modifier.size(76.dp)
                )
            }
            Text(
                "القرآن الكريم",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "اقرأ واستمع وتدبّر",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            HomeTile(
                "من الإنترنت", Icons.Rounded.Cloud,
                Modifier.weight(1f).fillMaxSize(), onOnline
            )
            HomeTile(
                "من الهاتف", Icons.Rounded.Download,
                Modifier.weight(1f).fillMaxSize(), onPhone
            )
        }
        HomeTile(
            "الإعدادات", Icons.Rounded.Settings,
            Modifier.fillMaxWidth().weight(0.58f), onSettings, horizontal = true
        )
    }
}

@Composable
private fun HomeTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    horizontal: Boolean = false
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "home-tile-press"
    )
    Card(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                onClick = onClick
            ),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp, pressedElevation = 8.dp)
    ) {
        if (horizontal) {
            Row(
                Modifier.fillMaxSize().padding(horizontal = 26.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                Spacer(Modifier.width(16.dp))
                Text(label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(18.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SectionMenu(
    modifier: Modifier = Modifier,
    items: List<Pair<String, ImageVector>>,
    onSelect: (Int) -> Unit
) {
    Column(
        modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items.forEachIndexed { index, item ->
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val scale by animateFloatAsState(
                if (pressed) 0.985f else 1f,
                animationSpec = tween(120),
                label = "section-card-press"
            )
            Card(
                Modifier.fillMaxWidth().height(72.dp)
                    .graphicsLayer { scaleX = scale; scaleY = scale }
                    .clickable(
                        interactionSource = interaction,
                        indication = LocalIndication.current
                    ) { onSelect(index) },
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 6.dp)
            ) {
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(item.second, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                    Spacer(Modifier.width(18.dp))
                    Text(item.first, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun PlaceholderScreen(modifier: Modifier = Modifier, heading: String, message: String) {
    androidx.compose.foundation.layout.Box(
        modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(heading, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
