package com.quran.app2

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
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
import com.quran.app2.ui.theme.QuranTypography
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                typography = QuranTypography,
                colorScheme = lightColorScheme(
                    primary = Color(0xFF80652B),
                    background = Color(0xFFF8F5EC),
                    surface = Color(0xFFFFFEFA)
                )
            ) {
                var showIntro by remember { mutableStateOf(true) }
                var minimumIntroElapsed by remember { mutableStateOf(false) }
                var notificationPermissionFinished by remember { mutableStateOf(false) }
                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) {
                    notificationPermissionFinished = true
                }

                LaunchedEffect(Unit) {
                    delay(NOTIFICATION_PERMISSION_REQUEST_AT_MS)
                    if (
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        notificationPermissionFinished = true
                    }

                    delay(INTRO_DURATION_MS - NOTIFICATION_PERMISSION_REQUEST_AT_MS)
                    minimumIntroElapsed = true
                }

                LaunchedEffect(minimumIntroElapsed, notificationPermissionFinished) {
                    if (minimumIntroElapsed && notificationPermissionFinished) {
                        showIntro = false
                    }
                }
                if (showIntro) {
                    AnimatedIntroScreen()
                } else {
                    AppNameOnlyScreen()
                }
            }
        }
    }

    private companion object {
        const val INTRO_DURATION_MS = 3_000L
        const val NOTIFICATION_PERMISSION_REQUEST_AT_MS = 2_000L
    }
}

@Composable
private fun AnimatedIntroScreen() {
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
                        colors = listOf(
                            Color(0xFF032F29),
                            Color(0xFF075B45),
                            Color(0xFF0B7655),
                            Color(0xFF063D35),
                            Color(0xFF032F29)
                        ),
                        start = androidx.compose.ui.geometry.Offset(x - size.width, 0f),
                        end = androidx.compose.ui.geometry.Offset(x + size.width, size.height)
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x337FE6B5), Color.Transparent),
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
                color = Color(0xFFFFF4D2)
            )
        }
    }
}

@Composable
private fun AppNameOnlyScreen() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "القرآن الكريم",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
