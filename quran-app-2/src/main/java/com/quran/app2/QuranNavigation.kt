package com.quran.app2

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

private object QuranRoutes {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val ONLINE = "online"
}

/** Central navigation graph; NavHost manages the back stack and predictive back. */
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
                onOpenSettings = {
                    navController.navigate(QuranRoutes.SETTINGS) { launchSingleTop = true }
                },
                onOpenOnline = {
                    navController.navigate(QuranRoutes.ONLINE) { launchSingleTop = true }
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
        composable(QuranRoutes.ONLINE) {
            OnlineQuranScreen()
        }
    }
}

@Composable
private fun AppHomeScreen(
    onOpenSettings: () -> Unit,
    onOpenOnline: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                verticalAlignment = Alignment.Top
            ) {
                HomeTile(
                    title = "من الإنترنت",
                    onClick = onOpenOnline,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    icon = { Icon(Icons.Filled.Cloud, contentDescription = null, modifier = Modifier.size(34.dp)) }
                )
                HomeTile(
                    title = "الإعدادات",
                    onClick = onOpenSettings,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    icon = { Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(34.dp)) }
                )
            }
        }
    }
}

@Composable
private fun HomeTile(
    title: String,
    onClick: () -> Unit,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    icon: @Composable () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.size(width = 156.dp, height = 132.dp),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides contentColor
            ) {
                icon()
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = contentColor
            )
        }
    }
}

@Composable
private fun OnlineQuranScreen() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.Start
        ) {
            Text("من الإنترنت", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "اختيار السورة وعرض القرآن من الإنترنت",
                modifier = Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
