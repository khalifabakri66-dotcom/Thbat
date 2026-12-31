package com.thabat.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.graphics.Brush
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
    val green = Color(0xFF062D25)
    val gold = Color(0xFFD8B86A)
    val atmosphere = rememberInfiniteTransition(label = "adhan-atmosphere")
    val glow by atmosphere.animateFloat(0.25f, 0.75f, infiniteRepeatable(tween(2800), RepeatMode.Reverse), label = "glow")
    val pulse by atmosphere.animateFloat(0.97f, 1.035f, infiniteRepeatable(tween(4200), RepeatMode.Reverse), label = "pulse")
    val drift by atmosphere.animateFloat(-9f, 9f, infiniteRepeatable(tween(9000), RepeatMode.Reverse), label = "cloud-drift")
    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF031D19), Color(0xFF07513F), Color(0xFF031F1A)))
        )
    ) {
        Text("✦       ·          ✧          ·       ✦", color = gold, fontSize = 22.sp,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 24.dp).graphicsLayer(alpha = glow))
        Text("☾", color = gold, fontSize = 76.sp,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 52.dp, end = 42.dp).graphicsLayer(rotationZ = -4f * pulse, alpha = glow + 0.2f))
        Box(
            modifier = Modifier.fillMaxWidth(0.88f).fillMaxSize(0.78f)
                .align(Alignment.Center)
                .border(2.dp, Brush.verticalGradient(listOf(gold, Color(0xFF6F5426), gold)), RoundedCornerShape(topStart = 180.dp, topEnd = 180.dp, bottomStart = 28.dp, bottomEnd = 28.dp))
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("ثبات", color = gold, fontSize = 39.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.graphicsLayer(scaleX = pulse, scaleY = pulse))
                Spacer(Modifier.height(10.dp))
                Text("✧", color = gold, fontSize = 24.sp, modifier = Modifier.graphicsLayer(alpha = glow))
                Box(
                    modifier = Modifier.fillMaxWidth().height(220.dp).padding(horizontal = 8.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        repeat(2) {
                            Box(modifier = Modifier.padding(horizontal = 8.dp).height(112.dp).fillMaxWidth(0.055f)
                                .background(Brush.verticalGradient(listOf(Color(0xFFB9944B), Color(0xFF142C25))), RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)))
                        }
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth(0.56f).height(126.dp)
                            .background(Color(0xFF080D0C), RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .border(1.dp, gold, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().height(13.dp).align(Alignment.TopCenter).background(
                            Brush.horizontalGradient(listOf(Color(0xFF8A642B), Color(0xFFFFE39A), Color(0xFF8A642B)))))
                        Text("۞", color = gold, fontSize = 30.sp, modifier = Modifier.align(Alignment.Center))
                    }
                    Text("✦       ✧       ✦", color = gold, fontSize = 18.sp,
                        modifier = Modifier.align(Alignment.TopCenter).graphicsLayer(translationX = drift, alpha = glow))
                }
                Spacer(Modifier.height(4.dp))
                Text("حان الآن وقت صلاة", color = Color(0xFFFFF9E9), fontSize = 18.sp)
                Text(prayer, color = gold, fontSize = 37.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(22.dp))
                Text("إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَوْقُوتًا",
                    color = Color.White, fontSize = 17.sp, textAlign = TextAlign.Center)
                Text("سورة النساء • الآية 103", color = gold, fontSize = 12.sp)
            }
        }
        Button(
            onClick = onStop,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 30.dp, vertical = 28.dp),
            shape = RoundedCornerShape(30.dp),
            colors = ButtonDefaults.buttonColors(containerColor = gold)
        ) {
            Text("إيقاف الأذان وإغلاق الشاشة", color = green, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
    }
}
