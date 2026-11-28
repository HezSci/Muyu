package studio.muyu.sub
import org.junit.Test
import org.junit.Assert.*
class ReleaseFeedTest{
 private fun data(tag:String)="""{"draft":false,"prerelease":false,"tag_name":"$tag","body":"更新说明","assets":[{"state":"uploaded","name":"Muyu-${tag.removePrefix("v")}-release.apk","size":12345,"browser_download_url":"https://github.com/HezSci/Muyu/releases/download/$tag/Muyu-${tag.removePrefix("v")}-release.apk"}]}"""
 @Test fun newer(){val r=ReleaseFeed.parse(data("v0.10.0"),"0.7.1")!!;assertEquals(12345L,r.bytes);assertEquals("更新说明",r.notes)}
 @Test fun equalOrOlder(){for(v in listOf("v0.7.1","v0.6.9"))assertNull(ReleaseFeed.parse(data(v),"0.7.1"))}
 @Test fun ignorePreOrDraft(){for(k in listOf("draft","prerelease"))assertNull(ReleaseFeed.parse(data("v2.0.0").replace("\"$k\":false","\"$k\":true"),"0.7.1"))}
 @Test fun wrongOrigin(){assertThrows(IllegalStateException::class.java){ReleaseFeed.parse(data("v1.2.3").replace("github.com/HezSci","elsewhere.example/HezSci"),"0.7.1")}}
 @Test fun muteBoundary(){assertTrue(ReleaseFeed.muted(100+ReleaseFeed.week,100,false));assertFalse(ReleaseFeed.muted(100+ReleaseFeed.week,100,true));assertFalse(ReleaseFeed.muted(300,300,false))}
 @Test fun picksMatchingReleaseEvenWhenOtherApksComeFirst(){
  val raw=org.json.JSONObject(data("v1.2.3"));val assets=raw.getJSONArray("assets");val official=assets.getJSONObject(0).toString();for(name in listOf("Muyu-1.2.3-debug.apk","Muyu-1.2.2-release.apk")){
   val other=org.json.JSONObject(official.replace("Muyu-1.2.3-release.apk",name));raw.put("assets",org.json.JSONArray().put(other).put(org.json.JSONObject(official)));assertTrue(ReleaseFeed.parse(raw.toString(),"0.7.3")!!.url.endsWith("/Muyu-1.2.3-release.apk"))
  }
 }
 @Test fun refusesUnsignedOrDebugOnly(){for(kind in listOf("unsigned","debug"))assertThrows(IllegalStateException::class.java){ReleaseFeed.parse(data("v1.2.3").replace("-release.apk","-$kind.apk"),"0.7.3")}}
}
