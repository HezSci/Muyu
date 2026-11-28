package studio.muyu.sub
import org.junit.Assert.*
import org.junit.Test

class ProofingTest {
    @Test fun quickRetainsSelectionAndNeverExceedsFive(){val groups=listOf("a","b","c","d","e","f");assertEquals(groups.take(5),GroupPicker.quick(groups,""));assertEquals(listOf("a","b","c","d","f"),GroupPicker.quick(groups,"f"));assertEquals(listOf("a"),GroupPicker.quick(listOf("a"),"a"))}
    @Test fun fuzzyChineseAndFullWidthLatin(){assertTrue(GroupPicker.matches("星见坂字幕部","星 坂 部"));assertTrue(GroupPicker.matches("Ａｎｉｍｅ 部","aMe"));assertFalse(GroupPicker.matches("星见坂","坂星"));assertTrue(GroupPicker.matches("星",""))}
    @Test fun rejectUnknownStaleOrBlank(){val r=mapOf(1 to "原译");for((id,old,value) in listOf(Triple(2,"","新"),Triple(1,"旧","新"),Triple(1,"原译"," "),Triple(1,"原译","一\n \n二")))assertThrows(IllegalArgumentException::class.java){Proofing.replace(r,id,old,value)}}
    @Test fun revisionForBothExports(){val d=Subtitles.parse("1\r\n00:00:01,000 --> 00:00:02,500\r\nありがとう。\r\n\r\n2\r\n00:00:03,000 --> 00:00:04,000\r\nまたね。\r\n");val old=mapOf(1 to "感谢",2 to "回见");val r=Proofing.replace(old,1,"感谢"," 谢谢，\r\n学姐。 ");assertEquals("感谢",old[1]);assertEquals("回见",r[2]);for(bi in listOf(true,false)){val text=d.render(r,bi);assertTrue(text.contains("谢谢，\r\n学姐。"));val out=Subtitles.parse(text);assertEquals(d.cues[0].start,out.cues[0].start);assertEquals((if(bi)"ありがとう。\n" else "")+"谢谢，\n学姐。",out.cues[0].text)}}
    @Test fun assProofLineBreakIsNotEscapedAsLiteral(){val d=Subtitles.parse("[Events]\nFormat: Start, End, Text\nDialogue: 0:00:01.00,0:00:02.00,星だ\n");val out=d.render(mapOf(1 to "看，\n是星星。"),true);assertTrue(out.contains("星だ\\N看，\\N是星星。"))}
}