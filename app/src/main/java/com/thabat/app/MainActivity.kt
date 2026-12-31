package com.thabat.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider

private val Emerald = Color(0xFF123F32)
private val DeepEmerald = Color(0xFF0B2C24)
private val Gold = Color(0xFFD8B86A)
private val Cream = Color(0xFFF7F3E8)
private val Muted = Color(0xFF64756D)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ThabatApp() }
    }
}

@Composable
private fun ThabatApp() {
    var showSettings by remember { mutableStateOf(false) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme {
            Surface(modifier = Modifier.fillMaxSize(), color = Cream) {
                if (showSettings) {
                    SettingsScreen(onBack = { showSettings = false })
                } else {
                    HomeScreen(onOpenSettings = { showSettings = true })
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(onOpenSettings: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("ثبات", color = Emerald, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        Text(
            "على طاعة الله .. دوماً",
            color = Muted,
            fontSize = 14.sp,
            modifier = Modifier.padding(top = 4.dp)
        )
        Spacer(Modifier.height(18.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Emerald)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("مرحباً بك", color = Gold, fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Text("يومك عامر بذكر الله", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(16.dp))
                Text("التاريخ الهجري", color = Gold, fontSize = 13.sp)
                Text("سيظهر بعد إعداد مصدر التقويم", color = Color.White, fontSize = 14.sp, textAlign = TextAlign.Center)
            }
        }

        Spacer(Modifier.height(14.dp))
        SectionCard(title = "الصلاة القادمة", value = "الحصاحيصا، ولاية الجزيرة", detail = "الحساب المعتمد: رابطة العالم الإسلامي")
        Spacer(Modifier.height(12.dp))
        SectionCard(title = "المناسبة الإسلامية القادمة", value = "سيظهر موعد المناسبة بعد إعداد التقويم", detail = "تُراعى إمكانية اختلاف رؤية الهلال")
        Spacer(Modifier.height(12.dp))
        SectionCard(title = "عيد الميلاد", value = "اختياري — لم يُضف تاريخ بعد", detail = "يمكن إدخاله من الإعدادات")
        Spacer(Modifier.height(18.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onOpenSettings,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = Emerald),
                shape = RoundedCornerShape(14.dp)
            ) { Text("الإعدادات", color = Color.White) }
            OutlinedButton(
                onClick = { },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Emerald)
            ) { Text("الرئيسية") }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "الموقع الافتراضي: الحصاحيصا، ولاية الجزيرة.",
            color = Muted,
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SectionCard(title: String, value: String, detail: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Text(title, color = Emerald, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(7.dp))
            Text(value, color = DeepEmerald, fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))
            Text(detail, color = Muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun SettingsScreen(onBack: () -> Unit) {
    val sections = listOf(
        "الموقع ومواقيت الصلاة" to "الموقع الافتراضي: الحصاحيصا، ولاية الجزيرة. الحساب: رابطة العالم الإسلامي، مع اختيار المدينة.",
        "إعدادات الأذان" to "الصوت الافتراضي المحدد: أذان المسجد الحرام، مع إعدادات التفعيل والمعاينة والتنبيه.",
        "الإشعارات" to "الإشعار الدائم، تنبيهات الصلاة، شاشة القفل والصلاحيات.",
        "التاريخ والمناسبات" to "التقويم الهجري، تصحيح اليوم وإظهار المناسبات الإسلامية.",
        "عيد الميلاد" to "إضافة اليوم والشهر والتحكم في العداد والتذكير.",
        "المظهر والخطوط" to "المظهر التلقائي وتوزيع الحجازي والكوفي والنسخ حسب الوظيفة.",
        "إعدادات الجهاز" to "حالة صلاحيات الموقع والإشعارات والتنبيهات الدقيقة.",
        "حول التطبيق" to "معلومات ثبات والإصدار ومصادر البيانات."
    )

    Column(
        modifier = Modifier.fillMaxSize().background(Cream).verticalScroll(rememberScrollState()).padding(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("الإعدادات", color = Emerald, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onBack, shape = RoundedCornerShape(12.dp)) { Text("رجوع") }
        }
        Text("إعدادات التطبيق وخدماته", color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp, bottom = 16.dp))
        sections.forEach { (title, description) ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(15.dp)) {
                    Text(title, color = Emerald, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text(description, color = Muted, fontSize = 12.sp)
                }
            }
        }
    }
}
