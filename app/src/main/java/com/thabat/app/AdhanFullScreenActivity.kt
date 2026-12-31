package com.thabat.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thabat.app.audio.AdhanAudioPlayer
import com.thabat.app.notifications.PrayerAlarmScheduler

class AdhanFullScreenActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prayer = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME) ?: "الصلاة"
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent { AdhanScreen(prayer, onStop = { AdhanAudioPlayer.stop(); finish() }) }
    }

    override fun onDestroy() {
        AdhanAudioPlayer.stop()
        super.onDestroy()
    }
}

@Composable
private fun AdhanScreen(prayer: String, onStop: () -> Unit) {
    val green = Color(0xFF0B2C24)
    val gold = Color(0xFFD8B86A)
    val atmosphere = rememberInfiniteTransition(label = "adhan-atmosphere")
    val glow by atmosphere.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.62f,
        animationSpec = infiniteRepeatable(tween(2600), RepeatMode.Reverse),
        label = "lantern-glow"
    )
    val pulse by atmosphere.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(3200), RepeatMode.Reverse),
        label = "title-pulse"
    )
    Box(modifier = Modifier.fillMaxSize().background(green)) {
        Text("۞", color = gold, fontSize = 190.sp, modifier = Modifier.align(Alignment.TopCenter).graphicsLayer(alpha = glow, scaleX = pulse, scaleY = pulse).padding(top = 26.dp))
        Text("✦", color = gold, fontSize = 30.sp, modifier = Modifier.align(Alignment.CenterStart).graphicsLayer(alpha = glow))
        Text("✦", color = gold, fontSize = 24.sp, modifier = Modifier.align(Alignment.CenterEnd).graphicsLayer(alpha = 1f - glow / 2f))
        Column(
            modifier = Modifier.fillMaxSize().padding(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("ثبات", color = gold, fontSize = 40.sp, fontWeight = FontWeight.Bold, modifier = Modifier.graphicsLayer(scaleX = pulse, scaleY = pulse))
            Spacer(Modifier.height(30.dp))
            Text("حان الآن وقت صلاة", color = Color.White, fontSize = 19.sp)
            Text(prayer, color = gold, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(32.dp))
            Text("إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَوْقُوتًا", color = Color.White, fontSize = 20.sp, textAlign = TextAlign.Center)
            Text("سورة النساء • الآية 103", color = gold, fontSize = 13.sp)
            Spacer(Modifier.height(38.dp))
            Button(onClick = onStop, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = gold)) {
                Text("إيقاف الأذان وإغلاق الشاشة", color = green, fontWeight = FontWeight.Bold)
            }
        }
    }
}
