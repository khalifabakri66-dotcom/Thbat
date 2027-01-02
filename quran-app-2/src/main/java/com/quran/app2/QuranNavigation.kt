package com.quran.app2

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavType
import androidx.navigation.navArgument
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object QuranRoutes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val AUDIO_SOURCE_SELECTION = "audio_source_selection"
    const val ONLINE_CHECK = "online_check"
    const val AUDIO_SURAH_SELECTION = "audio_surah_selection"
    const val AUDIO_RECITER_SELECTION = "audio_reciter_selection/{surahNumber}"
    const val AUDIO_SURAH_CHANGE = "audio_surah_change/{surahNumber}/{reciterId}"
    const val AUDIO_PLAYER = "audio_player/{surahNumber}/{reciterId}"
    const val LOCAL_AUDIO = "local_audio"
    const val SURAH_SELECTION = "surah_selection"
    const val QURAN_READING = "quran_reading/{surahNumber}"
}

@Composable
fun QuranNavigation(
    darkThemeEnabled: Boolean,
    onDarkThemeChanged: (Boolean) -> Unit,
    notificationsEnabled: Boolean,
    notificationPermissionGranted: Boolean,
    onNotificationsChanged: (Boolean) -> Unit
) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = QuranRoutes.HOME,
        modifier = Modifier.fillMaxSize(),
        enterTransition = {
            fadeIn(tween(220)) + slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(280)
            )
        },
        exitTransition = {
            fadeOut(tween(180)) + slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(240)
            )
        },
        popEnterTransition = {
            fadeIn(tween(220)) + slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(280)
            )
        },
        popExitTransition = {
            fadeOut(tween(180)) + slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(240)
            )
        }
    ) {
        composable(QuranRoutes.HOME) {
            AppHomeScreen(
                onOpenSettings = { navController.navigate(QuranRoutes.SETTINGS) { launchSingleTop = true } },
                onOpenListening = { navController.navigate(QuranRoutes.AUDIO_SOURCE_SELECTION) { launchSingleTop = true } },
                onOpenReading = { navController.navigate(QuranRoutes.SURAH_SELECTION) { launchSingleTop = true } },
                onOpenReadingAndListening = {
                    navController.navigate(QuranRoutes.SURAH_SELECTION) { launchSingleTop = true }
                }
            )
        }
        composable(QuranRoutes.SETTINGS) {
            SettingsScreen(
                darkThemeEnabled = darkThemeEnabled,
                onDarkThemeChanged = onDarkThemeChanged,
                notificationsEnabled = notificationsEnabled,
                notificationPermissionGranted = notificationPermissionGranted,
                onNotificationsChanged = onNotificationsChanged
            )
        }
        composable(QuranRoutes.AUDIO_SOURCE_SELECTION) {
            AudioSourceSelectionScreen(
                onOpenInternet = { navController.navigate(QuranRoutes.ONLINE_CHECK) { launchSingleTop = true } },
                onOpenPhone = { navController.navigate(QuranRoutes.LOCAL_AUDIO) { launchSingleTop = true } }
            )
        }
        composable(QuranRoutes.ONLINE_CHECK) {
            OnlineConnectionScreen(
                onConnectionAvailable = {
                    navController.navigate(QuranRoutes.AUDIO_SURAH_SELECTION) {
                        popUpTo(QuranRoutes.ONLINE_CHECK) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(QuranRoutes.AUDIO_SURAH_SELECTION) {
            SurahSelectionScreen(onSurahSelected = { number ->
                navController.navigate("audio_reciter_selection/$number") { launchSingleTop = true }
            })
        }
        composable(
            route = QuranRoutes.AUDIO_RECITER_SELECTION,
            arguments = listOf(navArgument("surahNumber") { type = NavType.IntType })
        ) { entry ->
            val number = entry.arguments?.getInt("surahNumber") ?: 1
            ReciterSelectionScreen(onReciterSelected = { reciter ->
                navController.navigate("audio_player/$number/${Uri.encode(reciter.id)}") {
                    popUpTo(QuranRoutes.AUDIO_RECITER_SELECTION) { inclusive = true }
                    launchSingleTop = true
                }
            })
        }
        composable(
            route = QuranRoutes.AUDIO_SURAH_CHANGE,
            arguments = listOf(
                navArgument("surahNumber") { type = NavType.IntType },
                navArgument("reciterId") { type = NavType.StringType }
            )
        ) { entry ->
            val reciterId = entry.arguments?.getString("reciterId").orEmpty()
            SurahSelectionScreen(onSurahSelected = { number ->
                navController.navigate("audio_player/$number/${Uri.encode(reciterId)}") {
                    popUpTo(QuranRoutes.AUDIO_PLAYER) { inclusive = true }
                    launchSingleTop = true
                }
            })
        }
        composable(
            route = QuranRoutes.AUDIO_PLAYER,
            arguments = listOf(
                navArgument("surahNumber") { type = NavType.IntType },
                navArgument("reciterId") { type = NavType.StringType }
            )
        ) { entry ->
            val number = entry.arguments?.getInt("surahNumber") ?: 1
            val reciterId = entry.arguments?.getString("reciterId").orEmpty()
            AudioPlayerScreen(
                surahNumber = number,
                reciterId = reciterId,
                onChooseSurah = {
                    navController.navigate("audio_surah_change/$number/${Uri.encode(reciterId)}")
                },
                onChooseReciter = {
                    navController.navigate("audio_reciter_selection/$number")
                },
                onMoveSurah = { nextNumber ->
                    navController.navigate("audio_player/$nextNumber/${Uri.encode(reciterId)}") {
                        popUpTo(QuranRoutes.AUDIO_PLAYER) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(QuranRoutes.LOCAL_AUDIO) {
            LocalAudioScreen()
        }
        composable(QuranRoutes.SURAH_SELECTION) {
            SurahSelectionScreen(onSurahSelected = { number ->
                navController.navigate("quran_reading/$number")
            })
        }
        composable(
            route = QuranRoutes.QURAN_READING,
            arguments = listOf(navArgument("surahNumber") { type = NavType.IntType })
        ) { entry ->
            QuranReadingScreen(surahNumber = entry.arguments?.getInt("surahNumber") ?: 1)
        }
    }
}

@Composable
private fun AppHomeScreen(
    onOpenSettings: () -> Unit,
    onOpenListening: () -> Unit,
    onOpenReading: () -> Unit,
    onOpenReadingAndListening: () -> Unit
) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                    verticalAlignment = Alignment.Top
                ) {
                    HomeTile("قراءة", onOpenReading, MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.onPrimaryContainer) {
                        Icon(Icons.Filled.MenuBook, null, Modifier.size(34.dp))
                    }
                    HomeTile("استماع", onOpenListening, MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.onPrimaryContainer) {
                        Icon(Icons.Filled.Cloud, null, Modifier.size(34.dp))
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                    verticalAlignment = Alignment.Top
                ) {
                    HomeTile("قراءة واستماع", onOpenReadingAndListening,
                        MaterialTheme.colorScheme.secondaryContainer,
                        MaterialTheme.colorScheme.onSecondaryContainer) {
                        Icon(Icons.Filled.MenuBook, null, Modifier.size(34.dp))
                    }
                    HomeTile("الإعدادات", onOpenSettings, MaterialTheme.colorScheme.secondaryContainer,
                        MaterialTheme.colorScheme.onSecondaryContainer) {
                        Icon(Icons.Filled.Settings, null, Modifier.size(34.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTile(
    title: String, onClick: () -> Unit,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    icon: @Composable () -> Unit
) {
    Card(
        onClick = onClick, modifier = Modifier.size(156.dp, 132.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(Modifier.fillMaxSize().padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween, horizontalAlignment = Alignment.Start) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides contentColor
            ) { icon() }
            Text(title, style = MaterialTheme.typography.titleMedium, color = contentColor)
        }
    }
}

@Composable
private fun AudioSourceSelectionScreen(
    onOpenInternet: () -> Unit,
    onOpenPhone: () -> Unit
) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("اختر مصدر الاستماع", style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 28.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AudioSourceTile(
                    title = "من الإنترنت",
                    description = "استمع إلى التلاوات عبر الإنترنت",
                    icon = { Icon(Icons.Filled.Cloud, null, Modifier.size(38.dp)) },
                    modifier = Modifier.weight(1f),
                    onClick = onOpenInternet
                )
                AudioSourceTile(
                    title = "من الهاتف",
                    description = "استمع إلى التسجيلات المحفوظة على هاتفك",
                    icon = { Icon(Icons.Filled.MenuBook, null, Modifier.size(38.dp)) },
                    modifier = Modifier.weight(1f),
                    onClick = onOpenPhone
                )
            }
        }
    }
}

@Composable
private fun AudioSourceTile(
    title: String,
    description: String,
    icon: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier.height(176.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.Start
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides MaterialTheme.colorScheme.onPrimaryContainer
            ) { icon() }
            Text(title, style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(description, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
private fun LocalAudioScreen() {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Filled.MenuBook, null, Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary)
            Text("من الهاتف", Modifier.padding(top = 18.dp),
                style = MaterialTheme.typography.headlineSmall)
            Text(
                "ستظهر هنا التسجيلات الصوتية التي تم تنزيلها وحفظها على الهاتف.",
                Modifier.padding(top = 10.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun OnlineConnectionScreen(onConnectionAvailable: () -> Unit) {
    val context = LocalContext.current
    var retryKey by remember { mutableIntStateOf(0) }
    var isChecking by remember { mutableStateOf(true) }
    var isConnected by remember { mutableStateOf(false) }

    LaunchedEffect(retryKey) {
        isChecking = true
        isConnected = false
        isConnected = withContext(Dispatchers.IO) { hasValidatedInternet(context) }
        isChecking = false
    }

    LaunchedEffect(isConnected) {
        if (isConnected) onConnectionAvailable()
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when {
                isChecking -> {
                    CircularProgressIndicator(Modifier.size(66.dp), strokeWidth = 5.dp)
                    Icon(Icons.Filled.Wifi, "جارٍ فحص الاتصال", Modifier.padding(top = 18.dp).size(30.dp))
                    Text("جارٍ التحقق من الاتصال بالإنترنت",
                        Modifier.padding(top = 14.dp), style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center)
                }
                isConnected -> {
                    Icon(Icons.Filled.Wifi, "متصل بالإنترنت",
                        Modifier.size(76.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("الاتصال بالإنترنت متاح",
                        Modifier.padding(top = 18.dp), style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary)
                }
                else -> {
                    Icon(Icons.Filled.WifiOff, "لا يوجد اتصال بالإنترنت",
                        Modifier.size(76.dp), tint = MaterialTheme.colorScheme.error)
                    Text("تعذّر الاتصال بالإنترنت", Modifier.padding(top = 18.dp),
                        style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.error)
                    Text("تحقق من اتصالك ثم أعد المحاولة.",
                        Modifier.padding(top = 8.dp, bottom = 20.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    Button(onClick = { retryKey++ }) { Text("إعادة المحاولة") }
                }
            }
            Text("وَاصْبِرْ وَمَا صَبْرُكَ إِلَّا بِاللَّهِ",
                Modifier.padding(top = 38.dp), style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
            Text("سورة النحل · الآية ١٢٧", Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AudioPlayerScreen(surahNumber: Int) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Filled.Cloud, null, Modifier.size(68.dp),
                tint = MaterialTheme.colorScheme.primary)
            Text(
                "مشغل التلاوة",
                Modifier.padding(top = 18.dp),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                "السورة المختارة: ${quranSurahNames.getOrNull(surahNumber - 1) ?: "الفاتحة"}. صفحة المشغل جاهزة لعرض التلاوة.",
                Modifier.padding(top = 10.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/** NET_CAPABILITY_VALIDATED is Android's system signal that internet access was verified. */
private fun hasValidatedInternet(context: Context): Boolean {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = manager.activeNetwork ?: return false
    val capabilities = manager.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}
