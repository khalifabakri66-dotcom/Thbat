package com.quran.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quran.app.ui.downloads.DownloadsScreen
import com.quran.app.ui.online.OnlineFlowScreen
import com.quran.app.ui.settings.QuranChoicesSettingsScreen
import com.quran.app.ui.theme.QuranTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                QuranTheme { QuranApp() }
            }
        }
    }
}

private enum class Destination {
    HOME, ONLINE, ONLINE_FLOW, PHONE, SETTINGS, CHOICES, APPEARANCE, SOURCES, ABOUT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuranApp() {
    var destination by remember { mutableStateOf(Destination.HOME) }
    var selectedOnlineMode by remember { mutableStateOf("قراءة فقط") }

    val title = when (destination) {
        Destination.HOME -> "القرآن الكريم"
        Destination.ONLINE, Destination.ONLINE_FLOW -> "من الإنترنت"
        Destination.PHONE -> "من الهاتف"
        Destination.SETTINGS -> "الإعدادات"
        Destination.CHOICES -> "القارئ والرواية المفضلان"
        Destination.APPEARANCE -> "المظهر واللغة"
        Destination.SOURCES -> "مصادر المحتوى"
        Destination.ABOUT -> "حول التطبيق"
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (destination != Destination.HOME) {
                TopAppBar(
                    title = { Text(title, fontWeight = FontWeight.SemiBold) },
                    navigationIcon = {
                        Text(
                            "رجوع",
                            modifier = Modifier.clickable {
                                destination = when (destination) {
                                    Destination.ONLINE_FLOW -> Destination.ONLINE
                                    Destination.ONLINE, Destination.PHONE, Destination.SETTINGS -> Destination.HOME
                                    Destination.CHOICES, Destination.APPEARANCE, Destination.SOURCES, Destination.ABOUT -> Destination.SETTINGS
                                    Destination.HOME -> Destination.HOME
                                }
                            }.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                )
            }
        }
    ) { padding ->
        when (destination) {
            Destination.HOME -> HomeScreen(
                Modifier.padding(padding),
                onOnline = { destination = Destination.ONLINE },
                onPhone = { destination = Destination.PHONE },
                onSettings = { destination = Destination.SETTINGS }
            )
            Destination.ONLINE -> SectionMenu(
                Modifier.padding(padding),
                listOf(
                    "قراءة فقط" to Icons.Rounded.Book,
                    "قراءة واستماع" to Icons.Rounded.Book,
                    "استماع فقط" to Icons.Rounded.Headphones
                )
            ) { index ->
                selectedOnlineMode = listOf("قراءة فقط", "قراءة واستماع", "استماع فقط")[index]
                destination = Destination.ONLINE_FLOW
            }
            Destination.ONLINE_FLOW -> OnlineFlowScreen(
                modifier = Modifier.padding(padding),
                modeTitle = selectedOnlineMode,
                onBack = { destination = Destination.ONLINE }
            )
            Destination.PHONE -> DownloadsScreen(Modifier.padding(padding))
            Destination.SETTINGS -> SectionMenu(
                Modifier.padding(padding),
                listOf(
                    "القارئ والرواية المفضلان" to Icons.Rounded.Headphones,
                    "المظهر واللغة" to Icons.Rounded.Palette,
                    "مصادر المحتوى" to Icons.Rounded.Cloud,
                    "حول التطبيق" to Icons.Rounded.Info
                )
            ) { index ->
                destination = listOf(
                    Destination.CHOICES, Destination.APPEARANCE, Destination.SOURCES, Destination.ABOUT
                )[index]
            }
            Destination.CHOICES -> QuranChoicesSettingsScreen(Modifier.padding(padding))
            Destination.APPEARANCE -> PlaceholderScreen(
                Modifier.padding(padding), "المظهر واللغة",
                "ستتاح هنا خيارات المظهر الفاتح والداكن ولغة واجهة التطبيق، مع حفظ التفضيلات."
            )
            Destination.SOURCES -> PlaceholderScreen(
                Modifier.padding(padding), "مصادر المحتوى",
                "تعرض هذه الصفحة مصادر النص القرآني والتفسير والتلاوات ومعلومات التوثيق والترخيص."
            )
            Destination.ABOUT -> PlaceholderScreen(
                Modifier.padding(padding), "حول التطبيق",
                "القرآن الكريم · الإصدار 0.1.0\nتطبيق مستقل داخل مستودع ثبات، بحزمة Android ومعمارية وموارد منفصلة."
            )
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
        modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(28.dp))
        Text("القرآن الكريم", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text("اقرأ واستمع وتدبّر", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
        Spacer(Modifier.height(44.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            HomeTile("من الإنترنت", Icons.Rounded.Cloud, Modifier.weight(1f), onOnline)
            HomeTile("من الهاتف", Icons.Rounded.Download, Modifier.weight(1f), onPhone)
        }
        Spacer(Modifier.height(14.dp))
        HomeTile("الإعدادات", Icons.Rounded.Settings, Modifier.fillMaxWidth(), onSettings, horizontal = true)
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
    Card(
        modifier = modifier.height(if (horizontal) 88.dp else 150.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        if (horizontal) {
            Row(
                Modifier.fillMaxSize().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(12.dp))
                Text(label, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
                Spacer(Modifier.height(12.dp))
                Text(label, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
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
    Column(modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        items.forEachIndexed { index, item ->
            Card(
                Modifier.fillMaxWidth().height(76.dp).clickable { onSelect(index) },
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(item.second, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(16.dp))
                    Text(item.first, fontWeight = FontWeight.SemiBold)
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
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
