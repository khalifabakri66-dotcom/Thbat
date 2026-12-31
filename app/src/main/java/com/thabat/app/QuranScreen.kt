package com.thabat.app
import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thabat.app.quran.*
@Composable
fun QuranScreen() {
 val context=androidx.compose.ui.platform.LocalContext.current
 val dark=MaterialTheme.colorScheme.background.luminance()<0.5f
 val gold=MaterialTheme.colorScheme.secondary
 val ivory=if(dark)Color(0xFFFFF9E9) else Color(0xFF173D31)
 val card=if(dark)Color(0xFF173B30) else Color(0xFFFFFCF5)
 val player=remember{MediaPlayer()}
 var surahs by remember{mutableStateOf<List<QuranSurah>>(emptyList())}
 var ayahs by remember{mutableStateOf<List<QuranAyah>>(emptyList())}
 var editions by remember{mutableStateOf<List<QuranAudioEdition>>(emptyList())}
 var surah by remember{mutableStateOf<QuranSurah?>(null)}
 var edition by remember{mutableStateOf<QuranAudioEdition?>(null)}
 var current by remember{mutableIntStateOf(-1)}
 var playing by remember{mutableStateOf(false)}
 var loading by remember{mutableStateOf(true)}
 var error by remember{mutableStateOf<String?>(null)}
 var menu by remember{mutableStateOf(false)}
 LaunchedEffect(Unit) {
  loading=true
  runCatching {
   surahs=QuranRepository.getSurahs()
   editions=QuranRepository.getAudioEditions()
   val p=context.getSharedPreferences("thabat_quran",0)
   val saved=p.getString("audio_edition","ar.alafasy")
   edition=editions.firstOrNull{it.identifier==saved}?:editions.firstOrNull{it.identifier=="ar.alafasy"}?:editions.firstOrNull()
   val n=p.getInt("last_surah",1)
   surah=surahs.firstOrNull{it.number==n}?:surahs.firstOrNull()
  }.onFailure{error=it.message?:"تعذر تحميل بيانات القرآن"}
  loading=false
 }
 LaunchedEffect(surah?.number) {
  val n=surah?.number?:return@LaunchedEffect
  current=-1
  runCatching{QuranRepository.getSurah(n)}.onSuccess{ayahs=it}.onFailure{error=it.message?:"تعذر تحميل السورة"}
  context.getSharedPreferences("thabat_quran",0).edit().putInt("last_surah",n).apply()
 }
 DisposableEffect(player){onDispose{runCatching{player.stop()};player.release()}}
 fun playAyah(index:Int) {
  val e=edition?:return
  if(index !in ayahs.indices){playing=false;current=-1;return}
  current=index
  runCatching {
   player.reset()
   player.setDataSource(QuranRepository.ayahAudioUrl(e.identifier,ayahs[index].number))
   player.setOnPreparedListener{it.start();playing=true}
   player.setOnCompletionListener{if(index+1<ayahs.size)playAyah(index+1) else {playing=false;current=-1}}
   player.setOnErrorListener{_,_,_->playing=false;error="تعذر تشغيل التلاوة. تحقق من اتصال الإنترنت.";true}
   player.prepareAsync()
  }.onFailure{playing=false;error=it.message?:"تعذر تشغيل التلاوة"}
 }
 Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal=16.dp,vertical=10.dp),horizontalAlignment=Alignment.CenterHorizontally) {
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
   Column(horizontalAlignment=Alignment.End) {
    Text("القرآن الكريم",color=MaterialTheme.colorScheme.primary,fontSize=23.sp,fontWeight=FontWeight.Bold)
    Text("تلاوة وتدبّر",color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=11.sp)
   }
   Text("۞",color=gold,fontSize=30.sp)
  }
  Spacer(Modifier.height(9.dp))
  Card(Modifier.fillMaxWidth().height(164.dp),shape=RoundedCornerShape(22.dp),colors=CardDefaults.cardColors(containerColor=card),
   border=androidx.compose.foundation.BorderStroke(1.dp,gold.copy(alpha=.75f))) {
   Box(modifier=Modifier.fillMaxSize().background(Brush.linearGradient(if(dark) listOf(Color(0xFF075B49),Color(0xFF02382F)) else listOf(Color(0xFFFFFDF7),Color(0xFFEDE4D1)))).padding(13.dp),contentAlignment=Alignment.Center) {
    Column(horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(7.dp)) {
     Text(if(current in ayahs.indices)"الآية الجاري تشغيلها" else "موضع التلاوة",color=gold,fontSize=12.sp,fontWeight=FontWeight.Bold)
     Text(ayahs.getOrNull(current)?.text?:"اختر سورة ثم اضغط على آية لبدء التلاوة",color=ivory,fontSize=19.sp,lineHeight=30.sp,textAlign=TextAlign.Center,maxLines=3)
     if(current in ayahs.indices) Text((surah?.name?:"")+" • الآية "+ayahs[current].numberInSurah,color=gold,fontSize=11.sp)
    }
   }
  }
  Spacer(Modifier.height(9.dp))
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(7.dp),verticalAlignment=Alignment.CenterVertically) {
   Box {
    OutlinedButton(onClick={menu=true},modifier=Modifier.height(44.dp)){Text(edition?.englishName?:"القارئ",maxLines=1,fontSize=10.sp)}
    DropdownMenu(expanded=menu,onDismissRequest={menu=false}){editions.forEach{e->DropdownMenuItem(text={Text(e.englishName,fontSize=13.sp)},onClick={
     edition=e;context.getSharedPreferences("thabat_quran",0).edit().putString("audio_edition",e.identifier).apply();menu=false
    })}}
   }
   Button(onClick={if(ayahs.isNotEmpty())playAyah(0)},enabled=ayahs.isNotEmpty()&&edition!=null,modifier=Modifier.weight(1f).height(44.dp),
    colors=ButtonDefaults.buttonColors(containerColor=gold,contentColor=Color(0xFF123F32))){Text("تشغيل السورة",fontWeight=FontWeight.Bold)}
   OutlinedButton(onClick={if(playing){runCatching{player.pause()};playing=false}else if(current>=0){runCatching{player.start()};playing=true}},enabled=current>=0,modifier=Modifier.height(44.dp)){
    Text(if(playing)"إيقاف" else "استئناف",fontSize=10.sp)
   }
  }
  Spacer(Modifier.height(7.dp))
  if(loading)CircularProgressIndicator(color=gold)
  else if(surahs.isNotEmpty()) {
   LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(6.dp)) {
    item{Text("السور",color=MaterialTheme.colorScheme.primary,fontSize=17.sp,fontWeight=FontWeight.Bold,modifier=Modifier.fillMaxWidth().padding(vertical=5.dp),textAlign=TextAlign.End)}
    items(surahs,key={it.number}){s->
     Card(Modifier.fillMaxWidth().clickable{if(surah?.number!=s.number){runCatching{player.stop()};playing=false;surah=s}},
      shape=RoundedCornerShape(13.dp),colors=CardDefaults.cardColors(containerColor=if(surah?.number==s.number)MaterialTheme.colorScheme.primaryContainer else card),
      border=androidx.compose.foundation.BorderStroke(1.dp,if(surah?.number==s.number)gold else gold.copy(alpha=.18f))) {
      Row(Modifier.fillMaxWidth().padding(horizontal=12.dp,vertical=9.dp),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
       Text(s.number.toString(),color=gold,fontSize=13.sp,fontWeight=FontWeight.Bold)
       Column(horizontalAlignment=Alignment.End) {
        Text(s.name,color=MaterialTheme.colorScheme.onSurface,fontSize=18.sp,fontWeight=FontWeight.Bold)
        Text(s.englishName+" • "+s.numberOfAyahs+" آية",color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=10.sp)
       }
      }
     }
    }
    if(ayahs.isNotEmpty()) {
     item{Text("آيات "+(surah?.name?:""),color=MaterialTheme.colorScheme.primary,fontSize=17.sp,fontWeight=FontWeight.Bold,modifier=Modifier.fillMaxWidth().padding(top=10.dp,bottom=4.dp),textAlign=TextAlign.End)}
     items(ayahs,key={it.number}){a->
      val index=ayahs.indexOf(a)
      Card(Modifier.fillMaxWidth().clickable{playAyah(index)},colors=CardDefaults.cardColors(containerColor=if(index==current)MaterialTheme.colorScheme.primaryContainer else card),
       shape=RoundedCornerShape(14.dp),border=androidx.compose.foundation.BorderStroke(1.dp,if(index==current)gold else gold.copy(alpha=.16f))) {
       Row(Modifier.fillMaxWidth().padding(12.dp),horizontalArrangement=Arrangement.spacedBy(10.dp),verticalAlignment=Alignment.CenterVertically) {
        Text("▶",color=gold,fontSize=13.sp)
        Text(a.text,color=MaterialTheme.colorScheme.onSurface,fontSize=18.sp,lineHeight=32.sp,modifier=Modifier.weight(1f),textAlign=TextAlign.End)
        Text(a.numberInSurah.toString(),color=gold,fontSize=12.sp)
       }
      }
     }
    }
   }
  } else Text(error?:"تعذر تحميل القرآن حالياً",color=MaterialTheme.colorScheme.error)
  if(error!=null&&!loading)Text(error!!,color=MaterialTheme.colorScheme.error,fontSize=11.sp,modifier=Modifier.fillMaxWidth().padding(top=3.dp),textAlign=TextAlign.Center)
 }
}
