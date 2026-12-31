package com.thabat.app.quran
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
data class QuranSurah(val number:Int,val name:String,val englishName:String,val englishNameTranslation:String,val numberOfAyahs:Int)
data class QuranAyah(val number:Int,val numberInSurah:Int,val text:String)
data class QuranAudioEdition(val identifier:String,val englishName:String,val name:String,val language:String = "")
object QuranRepository {
 private const val BASE="https://api.alquran.cloud/v1"
 private suspend fun getJson(path:String):JSONObject=withContext(Dispatchers.IO) {
  val c=URL("$BASE$path").openConnection() as HttpURLConnection
  c.requestMethod="GET"; c.connectTimeout=15000; c.readTimeout=20000
  c.setRequestProperty("Accept","application/json")
  try {
   val code=c.responseCode
   val stream=if(code in 200..299)c.inputStream else c.errorStream
   val body=stream.bufferedReader(Charsets.UTF_8).use{it.readText()}
   if(code !in 200..299) error("تعذر الاتصال بمصدر القرآن ($code)")
   JSONObject(body)
  } finally { c.disconnect() }
 }
 suspend fun getSurahs():List<QuranSurah> {
  val a=getJson("/surah").getJSONArray("data")
  return (0 until a.length()).map { i -> a.getJSONObject(i).let {
   QuranSurah(it.getInt("number"),it.getString("name"),it.getString("englishName"),it.optString("englishNameTranslation"),it.getInt("numberOfAyahs"))
  } }
 }
 suspend fun getSurah(number:Int):List<QuranAyah> {
  val a=getJson("/surah/$number/quran-uthmani").getJSONObject("data").getJSONArray("ayahs")
  return (0 until a.length()).map { i -> a.getJSONObject(i).let { QuranAyah(it.getInt("number"),it.getInt("numberInSurah"),it.getString("text")) } }
 }
 suspend fun getAudioEditions():List<QuranAudioEdition> {
  val response = runCatching { getJson("/edition?format=audio&language=ar") }
   .getOrElse { getJson("/edition/format/audio") }
  val a=response.getJSONArray("data")
  val all=(0 until a.length()).map { i -> a.getJSONObject(i).let {
   QuranAudioEdition(
    it.getString("identifier"),
    it.optString("englishName",it.getString("identifier")),
    it.optString("name",it.getString("identifier")),
    it.optString("language")
   )
  } }
  val arabic=all.filter { it.language.equals("ar", ignoreCase=true) }
  return (if (arabic.isNotEmpty()) arabic else all).sortedBy { it.name.lowercase() }
 }
 fun ayahAudioUrl(edition:String,number:Int)="https://cdn.islamic.network/quran/audio/128/$edition/$number.mp3"
}
