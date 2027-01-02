package com.quran.app.download

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.work.WorkInfo

@Composable
fun DownloadManagerScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = androidx.compose.runtime.remember(context) { QuranDownloadRepository(context) }
    val downloads by repository.downloads.collectAsState(initial = emptyList())
    val ordered = downloads.sortedByDescending { it.state == WorkInfo.State.RUNNING || it.state == WorkInfo.State.ENQUEUED }

    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("مدير التنزيلات", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "تُحفظ الملفات داخل مساحة التطبيق الخاصة، وتبقى متاحة من الهاتف بعد اكتمال تنزيلها.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (ordered.isEmpty()) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.DownloadDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("لا توجد تنزيلات حالياً", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
                    Text(
                        "ستظهر هنا ملفات المصحف والتفسير والتلاوات عند طلب تنزيلها من مصادر التطبيق المعتمدة.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(ordered, key = { it.id.toString() }) { info ->
                    DownloadRow(info, onCancel = { repository.cancel(info.id) },
                        onRetry = { repository.retry(info) }, onDelete = { repository.delete(info) })
                }
            }
        }
    }
}

@Composable
private fun DownloadRow(
    info: WorkInfo,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit
) {
    val title = info.inputData.getString(QuranDownloadWorker.KEY_TITLE) ?: "ملف قرآن"
    val progress = info.progress.getInt(QuranDownloadWorker.KEY_PROGRESS, 0)
    val status = when (info.state) {
        WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> "في قائمة الانتظار"
        WorkInfo.State.RUNNING -> "جارٍ التنزيل · $progress%"
        WorkInfo.State.SUCCEEDED -> "اكتمل التنزيل"
        WorkInfo.State.FAILED -> "تعذّر التنزيل"
        WorkInfo.State.CANCELLED -> "أُلغي التنزيل"
    }
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.SemiBold)
                    Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                when (info.state) {
                    WorkInfo.State.RUNNING, WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED ->
                        IconButton(onClick = onCancel) { Icon(Icons.Rounded.Stop, contentDescription = "إلغاء") }
                    WorkInfo.State.FAILED -> IconButton(onClick = onRetry) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "إعادة المحاولة")
                    }
                    else -> Unit
                }
                IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, contentDescription = "حذف") }
            }
            if (info.state == WorkInfo.State.RUNNING || info.state == WorkInfo.State.ENQUEUED) {
                LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
