package studio.muyu.sub
import org.junit.Test
import org.junit.Assert.*
class ReleaseFeedTest{
 private fun data(tag:String)="""{"draft":false,"prerelease":false,"tag_name":"$tag","body":"更新说明","assets":[{"state":"uploaded","name":"Muyu-test.apk","size":12345,"browser_download_url":"https://github.com/HezSci/Muyu/releases/download/$tag/Muyu-test.apk"}]}"""
 @Test fun newer(){val r=ReleaseFeed.parse(data("v0.10.0"),"0.7.1")!!;assertEquals(12345L,r.bytes);assertEquals("更新说明",r.notes)}
 @Test fun equalOrOlder(){for(v in listOf("v0.7.1","v0.6.9"))assertNull(ReleaseFeed.parse(data(v),"0.7.1"))}
 @Test fun ignorePreOrDraft(){for(k in listOf("draft","prerelease"))assertNull(ReleaseFeed.parse(data("v2.0.0").replace("\"$k\":false","\"$k\":true"),"0.7.1"))}
 @Test fun wrongOrigin(){assertThrows(IllegalStateException::class.java){ReleaseFeed.parse(data("v1.2.3").replace("github.com/HezSci","elsewhere.example/HezSci"),"0.7.1")}}
 @Test fun muteBoundary(){assertTrue(ReleaseFeed.muted(100+ReleaseFeed.week,100,false));assertFalse(ReleaseFeed.muted(100+ReleaseFeed.week,100,true));assertFalse(ReleaseFeed.muted(300,300,false))}
}