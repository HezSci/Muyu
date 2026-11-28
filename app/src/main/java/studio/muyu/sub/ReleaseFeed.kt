package studio.muyu.sub

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

internal data class AppRelease(val tag:String,val bytes:Long,val notes:String,val url:String)
internal object ReleaseFeed {
    const val week=7L*24*3600*1000
    fun muted(until:Long,now:Long,manual:Boolean)=!manual && until>now
    private fun parts(s:String):List<Int>? {val m=Regex("v?([0-9]{1,8})\\.([0-9]{1,8})\\.([0-9]{1,8})").matchEntire(s)?:return null;return m.groupValues.drop(1).map{it.toInt()}}
    fun parse(raw:String,installed:String):AppRelease? {val j=JSONObject(raw);if(j.getBoolean("draft")||j.getBoolean("prerelease"))return null;val tag=j.getString("tag_name");val a=parts(tag)?:error("不支持的版本标签");val b=parts(installed)?:error("无法识别本机版本");if((a.indices.firstOrNull{a[it]!=b[it]}?.let{a[it]>b[it]})!=true)return null
        val expected="Muyu-${tag.removePrefix("v")}-release.apk"
        val files=j.getJSONArray("assets");val prefix="https://github.com/HezSci/Muyu/releases/download/$tag/";for(i in 0 until files.length()){val f=files.getJSONObject(i);val name=f.optString("name");if(name!=expected || f.optString("state")!="uploaded" || f.optString("browser_download_url")!=prefix+name || f.optLong("size")<=0)continue;return AppRelease(tag,f.getLong("size"),j.optString("body").trim().ifEmpty{"本次发布未提供更新说明。"},prefix+name)};error("新版尚未提供匹配版本的正式 APK")}
    fun load(installed:String):AppRelease? {val conn=URL("https://api.github.com/repos/HezSci/Muyu/releases/latest").openConnection() as HttpURLConnection;try{conn.connectTimeout=10000;conn.readTimeout=15000;conn.instanceFollowRedirects=false;conn.setRequestProperty("Accept","application/vnd.github+json");conn.setRequestProperty("User-Agent","Muyu-Android/$installed");val code=conn.responseCode;check(code==200){if(code==403||code==429)"GitHub 暂时限制请求，请稍后重试" else "GitHub 返回 HTTP $code"};return parse(conn.inputStream.bufferedReader().use{it.readText()},installed)}finally{conn.disconnect()}}
    fun size(n:Long)=String.format(Locale.ROOT,"%.2f MiB",n/1048576.0)
}