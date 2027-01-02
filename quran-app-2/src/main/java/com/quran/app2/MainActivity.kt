package com.quran.app2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class Riwayah(val id: String, val name: String, val reader: String)

private val riwayat = listOf(
    Riwayah("hafs", "حفص عن عاصم", "رواية حفص"),
    Riwayah("shubah", "شعبة عن عاصم", "رواية شعبة"),
    Riwayah("warsh", "ورش عن نافع", "رواية ورش"),
    Riwayah("qalun", "قالون عن نافع", "رواية قالون"),
    Riwayah("duri", "الدوري عن أبي عمرو", "رواية الدوري"),
    Riwayah("susi", "السوسي عن أبي عمرو", "رواية السوسي")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { QuranApp2Theme { RiwayahStartScreen() } }
    }
}

@Composable
private fun QuranApp2Theme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF80652B),
            secondary = Color(0xFFB79A54),
            background = Color(0xFFF8F5EC),
            surface = Color(0xFFFFFEFA)
        ),
        content = content
    )
}

@Composable
private fun RiwayahStartScreen() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "القرآن الكريم",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "اختر الرواية للمتابعة",
                modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
                fontSize = 17.sp,
                color = Color(0xFF625B4C)
            )
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(riwayat, key = { it.id }) { riwayah ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = riwayah.name,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF29271F)
                            )
                            Text(
                                text = "سيتم إعداد شاشة الرواية والقراء المتوافقين معها",
                                modifier = Modifier.padding(top = 6.dp),
                                fontSize = 13.sp,
                                color = Color(0xFF777064)
                            )
                        }
                    }
                }
            }
        }
    }
}
