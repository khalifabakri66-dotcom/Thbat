package com.quran.app2

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object QuranRoutes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val ONLINE_CHECK = "online_check"
    const val RIWAYAT = "riwayat"
}

private val quranRiwayat = listOf(
    "حفص عن عاصم", "شعبة عن عاصم", "ورش عن نافع",
    "قالون عن نافع", "الدوري عن أبي عمرو", "السوسي عن أبي عمرو"
)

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
                onOpenOnline = { navController.navigate(QuranRoutes.ONLINE_CHECK) { launchSingleTop = true } }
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
        composable(QuranRoutes.ONLINE_CHECK) {
            OnlineConnectionScreen {
                navController.navigate(QuranRoutes.RIWAYAT) {
                    popUpTo(QuranRoutes.ONLINE_CHECK) { inclusive = true }
                    launchSingleTop = true
                }
            }
        }
        composable(QuranRoutes.RIWAYAT) { RiwayatSelectionScreen() }
    }
}

@Composable
private fun AppHomeScreen(onOpenSettings: () -> Unit, onOpenOnline: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Row(
                Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                verticalAlignment = Alignment.Top
            ) {
                HomeTile("من الإنترنت", onOpenOnline, MaterialTheme.colorScheme.primaryContainer,
                    MaterialTheme.colorScheme.onPrimaryContainer) {
                    Icon(Icons.Filled.Cloud, null, Modifier.size(34.dp))
                }
                HomeTile("الإعدادات", onOpenSettings, MaterialTheme.colorScheme.secondaryContainer,
                    MaterialTheme.colorScheme.onSecondaryContainer) {
                    Icon(Icons.Filled.Settings, null, Modifier.size(34.dp))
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
private fun OnlineConnectionScreen(onConnected: () -> Unit) {
    val context = LocalContext.current
    var retryKey by remember { mutableIntStateOf(0) }
    var isChecking by remember { mutableStateOf(true) }
    var isConnected by remember { mutableStateOf(false) }

    LaunchedEffect(retryKey) {
        isChecking = true
        isConnected = false
        val connected = withContext(Dispatchers.IO) { hasValidatedInternet(context) }
        isConnected = connected
        isChecking = false
        if (connected) onConnected()
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (isChecking) {
                CircularProgressIndicator(Modifier.size(66.dp), strokeWidth = 5.dp)
                Icon(Icons.Filled.Wifi, "جارٍ فحص الاتصال", Modifier.padding(top = 18.dp).size(30.dp))
                Text("جارٍ التحقق من الاتصال بالإنترنت",
                    Modifier.padding(top = 14.dp), style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center)
            } else if (!isConnected) {
                Icon(Icons.Filled.WifiOff, "لا يوجد اتصال بالإنترنت",
                    Modifier.size(76.dp), tint = MaterialTheme.colorScheme.error)
                Text("تعذّر الاتصال بالإنترنت", Modifier.padding(top = 18.dp),
                    style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.error)
                Text("تحقق من اتصالك ثم أعد المحاولة.",
                    Modifier.padding(top = 8.dp, bottom = 20.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                Button(onClick = { retryKey++ }) { Text("إعادة المحاولة") }
            }
            Text("وَاصْبِرْ وَمَا صَبْرُكَ إِلَّا بِاللَّهِ",
                Modifier.padding(top = 38.dp), style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
            Text("سورة النحل · الآية ١٢٧", Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

@Composable
private fun RiwayatSelectionScreen() {
    var selectedRiwaya by remember { mutableStateOf<String?>(null) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 18.dp, vertical = 24.dp)) {
            Text("اختر الرواية", Modifier.fillMaxWidth().padding(bottom = 20.dp),
                style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            LazyVerticalGrid(
                columns = GridCells.Fixed(2), modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(quranRiwayat) { riwaya ->
                    val selected = selectedRiwaya == riwaya
                    Card(
                        onClick = { selectedRiwaya = riwaya },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor =
                            if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant),
                        elevation = CardDefaults.cardElevation(if (selected) 3.dp else 1.dp)
                    ) {
                        Box(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 24.dp),
                            contentAlignment = Alignment.Center) {
                            Text(riwaya, style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
