package com.quran.app.ui.downloads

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.quran.app.domain.model.AppDownload
import com.quran.app.domain.model.DownloadStatus

@Composable
fun DownloadsScreen(modifier: Modifier = Modifier, viewModel: DownloadsViewModel = viewModel()) {
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("مدير التنزيلات", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("تنزيلات التطبيق محفوظة في مساحة خاصة، ويمكن متابعة حالتها وإدارتها من هنا.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${downloads.count { it.status == DownloadStatus.COMPLETED }} ملف مكتمل · ${downloads.count { it.status == DownloadStatus.DOWNLOADING }} قيد التنزيل",
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
        if (downloads.isEmpty()) {
            Spacer(Modifier.weight(1f))
            Text("لا توجد تنزيلات حتى الآن", modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text("ستظهر هنا حزم المصحف والتفسير والتلاوات بعد اختيار محتوى موثّق من صفحة «من الإنترنت».",
                modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(downloads, key = { it.id }) { item ->
                    DownloadRow(item,
                        onPause = { viewModel.pause(item.id) },
                        onResume = { viewModel.resume(item.id) },
                        onRetry = { viewModel.retry(item.id) },
                        onCancel = { viewModel.cancel(item.id) },
                        onRemove = { viewModel.remove(item.id) })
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
            if (item.status == DownloadStatus.DOWNLOADING || item.status == DownloadStatus.VERIFYING) {
                LinearProgressIndicator(progress = { item.progress }, modifier = Modifier.fillMaxWidth())
            } else if (item.status == DownloadStatus.QUEUED || item.status == DownloadStatus.PAUSED || item.status == DownloadStatus.FAILED) {
                LinearProgressIndicator(progress = { item.progress }, modifier = Modifier.fillMaxWidth())
            }
            item.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when (item.status) {
                    DownloadStatus.DOWNLOADING -> OutlinedButton(onClick = onPause) { Text("إيقاف مؤقت") }
                    DownloadStatus.PAUSED -> Button(onClick = onResume) { Text("استئناف") }
                    DownloadStatus.FAILED, DownloadStatus.CANCELLED -> Button(onClick = onRetry) { Text("إعادة المحاولة") }
                    DownloadStatus.COMPLETED -> OutlinedButton(onClick = onRemove) { Text("حذف الملف") }
                    else -> OutlinedButton(onClick = onCancel) { Text("إلغاء") }
                }
                if (item.status != DownloadStatus.COMPLETED && item.status != DownloadStatus.CANCELLED) {
                    OutlinedButton(onClick = onCancel) { Text("إلغاء") }
                }
                if (item.status == DownloadStatus.CANCELLED) {
                    OutlinedButton(onClick = onRemove) { Text("إزالة") }
                }
            }
        }
    }
}

private fun statusLabel(status: DownloadStatus) = when (status) {
    DownloadStatus.QUEUED -> "في قائمة الانتظار"
    DownloadStatus.DOWNLOADING -> "جارٍ التنزيل"
    DownloadStatus.PAUSED -> "متوقف مؤقتاً"
    DownloadStatus.VERIFYING -> "جارٍ التحقق من سلامة الملف"
    DownloadStatus.COMPLETED -> "مكتمل وتم التحقق"
    DownloadStatus.FAILED -> "فشل التنزيل"
    DownloadStatus.CANCELLED -> "أُلغي"
}

private fun formatBytes(value: Long): String = when {
    value < 1024 -> "$value B"
    value < 1024 * 1024 -> "${value / 1024} KB"
    else -> String.format("%.1f MB", value / (1024f * 1024f))
}
