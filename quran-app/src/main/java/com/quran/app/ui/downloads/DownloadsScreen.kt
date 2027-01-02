package com.quran.app.ui.downloads

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.quran.app.domain.model.AppDownload
import com.quran.app.domain.model.DownloadStatus
import com.quran.app.QuranApplication
import androidx.compose.ui.platform.LocalContext

private enum class PhoneLibraryTab(val label: String) {
    AVAILABLE("المكتمل"),
    DOWNLOADING("قيد التنزيل"),
    NOT_DOWNLOADED("غير المنزّل")
}

@Composable
fun DownloadsScreen(modifier: Modifier = Modifier, viewModel: DownloadsViewModel = viewModel()) {
    val context = LocalContext.current
    val app = remember(context) { context.applicationContext as QuranApplication }
    val factory = remember(app) {
        viewModelFactory {
            initializer { DownloadsViewModel(app.container.appDownloadManager) }
        }
    }
    val downloadsViewModel: DownloadsViewModel = viewModel(factory = factory)
    val downloads by downloadsViewModel.downloads.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var managerOpen by remember { mutableStateOf(false) }
    BackHandler(enabled = managerOpen) { managerOpen = false }
    val completed = downloads.filter { it.status == DownloadStatus.COMPLETED }
    val active = downloads.filter {
        it.status in setOf(DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING,
            DownloadStatus.PAUSED, DownloadStatus.VERIFYING)
    }
    val notReady = downloads.filter {
        it.status in setOf(DownloadStatus.FAILED, DownloadStatus.CANCELLED)
    }
    val tab = PhoneLibraryTab.entries[selectedTab]
    val visible = when (tab) {
        PhoneLibraryTab.AVAILABLE -> completed
        PhoneLibraryTab.DOWNLOADING -> active
        PhoneLibraryTab.NOT_DOWNLOADED -> notReady
    }

    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (managerOpen) {
                IconButton(onClick = { managerOpen = false }) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "العودة إلى السور المنزّلة")
                }
            }
            Column(Modifier.weight(1f)) {
                Text(if (managerOpen) "مدير التنزيلات" else "من الهاتف",
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(if (managerOpen) "حالات التنزيل وإدارتها" else "السور المكتملة والمتاحة دون إنترنت",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (!managerOpen) {
                IconButton(onClick = { managerOpen = true }) {
                    Icon(Icons.Rounded.Download, contentDescription = "مدير التنزيلات")
                }
            }
        }

        if (!managerOpen) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("يمكنك مراجعة التنزيلات وحالاتها بالضغط على أيقونة مدير التنزيلات أعلى الصفحة.",
                        modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
            if (completed.isEmpty()) {
                Spacer(Modifier.weight(1f))
                Text("لا توجد سور مكتملة التنزيل على الهاتف حتى الآن.",
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("السور التي يكتمل تنزيلها ستظهر هنا لتكون متاحة دون إنترنت.",
                    modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(completed, key = { it.id }) { item ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold)
                                Text("متاحة دون إنترنت", color = MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        } else {
            Text("${completed.size} مكتمل · ${active.size} قيد التنزيل · ${notReady.size} لم يكتمل",
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            TabRow(selectedTabIndex = selectedTab) {
                PhoneLibraryTab.entries.forEachIndexed { index, item ->
                    Tab(selected = selectedTab == index, onClick = { selectedTab = index },
                        text = { Text(item.label) })
                }
            }
            if (visible.isEmpty()) {
                Spacer(Modifier.weight(1f))
                val message = when (tab) {
                    PhoneLibraryTab.AVAILABLE -> "لا توجد تنزيلات مكتملة."
                    PhoneLibraryTab.DOWNLOADING -> "لا توجد تنزيلات جارية حالياً."
                    PhoneLibraryTab.NOT_DOWNLOADED ->
                        "لا توجد عناصر فاشلة أو ملغاة في سجل التنزيلات. ستُعرض السور غير المنزّلة بعد ربط كتالوج موثوق."
                }
                Text(message, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(visible, key = { it.id }) { item ->
                        DownloadRow(item,
                            onPause = { downloadsViewModel.pause(item.id) },
                            onResume = { downloadsViewModel.resume(item.id) },
                            onRetry = { downloadsViewModel.retry(item.id) },
                            onCancel = { downloadsViewModel.cancel(item.id) },
                            onRemove = { downloadsViewModel.remove(item.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadRow(
    item: AppDownload,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onRemove: () -> Unit
) {
    Card {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(statusLabel(item.status), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.weight(1f))
                Text(if (item.expectedBytes > 0) "${formatBytes(item.downloadedBytes)} / ${formatBytes(item.expectedBytes)}"
                    else formatBytes(item.downloadedBytes), style = MaterialTheme.typography.labelSmall)
            }
            if (item.status in setOf(DownloadStatus.DOWNLOADING, DownloadStatus.VERIFYING,
                    DownloadStatus.QUEUED, DownloadStatus.PAUSED, DownloadStatus.FAILED)) {
                LinearProgressIndicator(progress = { item.progress }, modifier = Modifier.fillMaxWidth())
            }
            item.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (item.status) {
                    DownloadStatus.DOWNLOADING -> OutlinedButton(onClick = onPause) { Text("إيقاف مؤقت") }
                    DownloadStatus.PAUSED -> Button(onClick = onResume) { Text("استئناف") }
                    DownloadStatus.FAILED, DownloadStatus.CANCELLED -> Button(onClick = onRetry) { Text("إعادة المحاولة") }
                    DownloadStatus.COMPLETED -> OutlinedButton(onClick = onRemove) { Text("حذف من الهاتف") }
                    DownloadStatus.QUEUED, DownloadStatus.VERIFYING -> OutlinedButton(onClick = onCancel) { Text("إلغاء") }
                }
                if (item.status != DownloadStatus.COMPLETED && item.status != DownloadStatus.CANCELLED) {
                    OutlinedButton(onClick = onCancel) { Text("إلغاء") }
                }
            }
        }
    }
}

private fun statusLabel(status: DownloadStatus): String = when (status) {
    DownloadStatus.QUEUED -> "في قائمة الانتظار"
    DownloadStatus.DOWNLOADING -> "جارٍ التنزيل"
    DownloadStatus.PAUSED -> "متوقف مؤقتاً"
    DownloadStatus.VERIFYING -> "جارٍ التحقق من الملف"
    DownloadStatus.COMPLETED -> "متاح دون إنترنت"
    DownloadStatus.FAILED -> "فشل التنزيل"
    DownloadStatus.CANCELLED -> "أُلغي"
}

private fun formatBytes(value: Long): String = when {
    value < 1024 -> "$value B"
    value < 1024 * 1024 -> "${value / 1024} KB"
    else -> String.format("%.1f MB", value / (1024f * 1024f))
}
