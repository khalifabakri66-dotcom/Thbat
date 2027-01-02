package com.quran.app2

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

private object QuranRoutes {
    const val HOME = "home"
    const val SETTINGS = "settings"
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
            AppHomeScreen(onOpenSettings = {
                navController.navigate(QuranRoutes.SETTINGS) {
                    launchSingleTop = true
                }
            })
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
    }
}

@Composable
private fun AppHomeScreen(onOpenSettings: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .align(AbsoluteAlignment.TopRight)
                    .size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "الإعدادات",
                    modifier = Modifier.size(27.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
