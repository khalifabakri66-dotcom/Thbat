package com.quran.app2

import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.quran.app2.ui.theme.QuranAppTheme
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val notificationPreferences = getSharedPreferences(NOTIFICATION_PREFERENCES, MODE_PRIVATE)
        setContent {
            var darkThemeEnabled by remember {
                mutableStateOf(notificationPreferences.getBoolean(DARK_THEME_ENABLED, false))
            }
            var notificationsEnabled by remember {
                mutableStateOf(notificationPreferences.getBoolean(NOTIFICATIONS_ENABLED, true))
            }
            var notificationPermissionGranted by remember { mutableStateOf(hasNotificationPermission()) }
            var showIntro by remember { mutableStateOf(true) }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                notificationPermissionGranted = granted
                notificationsEnabled = granted
                notificationPreferences.edit()
                    .putBoolean(NOTIFICATIONS_ENABLED, granted)
                    .apply()
            }

            DisposableEffect(Unit) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        notificationPermissionGranted = hasNotificationPermission()
                        notificationsEnabled = notificationPreferences.getBoolean(NOTIFICATIONS_ENABLED, true)
                    }
                }
                lifecycle.addObserver(observer)
                onDispose { lifecycle.removeObserver(observer) }
            }

            QuranAppTheme(darkTheme = darkThemeEnabled) {
                SideEffect {
                    val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                    insetsController.isAppearanceLightStatusBars = !darkThemeEnabled
                    insetsController.isAppearanceLightNavigationBars = !darkThemeEnabled
                }

                LaunchedEffect(Unit) {
                    delay(INTRO_DURATION_MS)
                    showIntro = false
                }

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !notificationPreferences.getBoolean(NOTIFICATION_PROMPT_ATTEMPTED, false)
                    ) {
                        delay(NOTIFICATION_PROMPT_DELAY_MS)
                        notificationPreferences.edit()
                            .putBoolean(NOTIFICATION_PROMPT_ATTEMPTED, true)
                            .apply()
                        if (!hasNotificationPermission()) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }

                if (showIntro) {
                    AnimatedIntroScreen(darkThemeEnabled)
                } else {
                    QuranNavigation(
                        darkThemeEnabled = darkThemeEnabled,
                        onDarkThemeChanged = { enabled ->
                            darkThemeEnabled = enabled
                            notificationPreferences.edit().putBoolean(DARK_THEME_ENABLED, enabled).apply()
                        },
                        notificationsEnabled = notificationsEnabled,
                        notificationPermissionGranted = notificationPermissionGranted,
                        onNotificationsChanged = { enabled ->
                            notificationsEnabled = enabled
                            notificationPreferences.edit().putBoolean(NOTIFICATIONS_ENABLED, enabled).apply()
                            if (!enabled) {
                                NotificationManagerCompat.from(this@MainActivity).cancelAll()
                            } else if (!hasNotificationPermission()) {
                                val alreadyAsked = notificationPreferences.getBoolean(NOTIFICATION_PROMPT_ATTEMPTED, false)
                                if (!alreadyAsked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPreferences.edit().putBoolean(NOTIFICATION_PROMPT_ATTEMPTED, true).apply()
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    openAppNotificationSettings()
                                }
                            }
                        }
                    )
                }
            }
        }
    }

    private fun hasNotificationPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(this).areNotificationsEnabled()
        }

    private fun openAppNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:$packageName")
                }
            )
        }
    }

    private companion object {
        const val INTRO_DURATION_MS = 3_000L
        const val NOTIFICATION_PROMPT_DELAY_MS = 2_000L
        const val NOTIFICATION_PREFERENCES = "notification_permission_preferences"
        const val NOTIFICATION_PROMPT_ATTEMPTED = "notification_prompt_attempted"
        const val DARK_THEME_ENABLED = "dark_theme_enabled"
        const val NOTIFICATIONS_ENABLED = "notifications_enabled"
    }
}

@Composable
private fun AnimatedIntroScreen(darkIntro: Boolean) {
    val introBackground = if (darkIntro) listOf(Color(0xFF032F29), Color(0xFF075B45), Color(0xFF0B7655), Color(0xFF063D35), Color(0xFF032F29)) else listOf(Color(0xFFE8F3EA), Color(0xFFD2E8D8), Color(0xFFB8D9C5), Color(0xFFDCEDE0), Color(0xFFE8F3EA))
    val introText = if (darkIntro) Color(0xFFFFF4D2) else Color(0xFF174B36)
    val transition = rememberInfiniteTransition(label = "intro-motion")
    val backgroundMotion by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "background-gradient"
    )
    val shineMotion by transition.animateFloat(
        initialValue = -1.2f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "icon-shine"
    )
    val iconScale by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "icon-scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val x = size.width * backgroundMotion
                drawRect(
                    brush = Brush.linearGradient(
                        colors = introBackground,
                        start = androidx.compose.ui.geometry.Offset(x - size.width, 0f),
                        end = androidx.compose.ui.geometry.Offset(x + size.width, size.height)
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(if (darkIntro) Color(0x337FE6B5) else Color(0x5576A989), Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.43f),
                        radius = size.minDimension * 0.58f
                    ),
                    radius = size.minDimension * 0.58f,
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.43f)
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(208.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0x335FE2A5), Color(0x1400A879), Color.Transparent)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = "مصحف مفتوح",
                    modifier = Modifier
                        .size(176.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { translationX = shineMotion * 210.dp.toPx() }
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color(0x12FFFFFF),
                                    Color(0x66FFF4C6),
                                    Color(0x12FFFFFF),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = "القرآن الكريم",
                fontSize = 29.sp,
                fontWeight = FontWeight.Bold,
                color = introText
            )
        }
    }
}
