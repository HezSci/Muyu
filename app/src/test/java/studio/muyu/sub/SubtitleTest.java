package studio.muyu.sub;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;

public class SubtitleTest {
    final String srt="\uFEFF9\r\n00:00:01,000 --> 00:00:02,500\r\n<i>Hello</i>\r\nthere.\r\n\r\n13\r\n00:00:03,000 --> 00:00:04,000\r\nGoodbye.\r\n";
    @Test public void packetsContainOnlyPlainNumberedText(){Subtitles d=Subtitles.parse(srt);assertEquals("srt",d.format);assertEquals("1. Hello there.\n2. Goodbye.",Batch.lines(d.cues));}
    @Test public void replyOrderDoesNotMatter(){Subtitles d=Subtitles.parse(srt);Map<Integer,String> t=Batch.match("2. 再见。\n1. 你好。",d.cues);assertEquals("9\r\n00:00:01,000 --> 00:00:02,500\r\n你好。\r\n\r\n13\r\n00:00:03,000 --> 00:00:04,000\r\n再见。\r\n",d.render(t,false));assertTrue(d.render(t,true).contains("<i>Hello</i>\r\nthere.\r\n你好。"));}
    @Test public void rejectBadBatch(){Subtitles d=Subtitles.parse(srt);for(String reply:Arrays.asList("1. a","1. a\n1. b","1. a\n3. b","1. \n2. b","1. a\n2. b\nexplanation"))assertThrows(IllegalArgumentException.class,()->Batch.match(reply,d.cues));}
    @Test public void vttMetadataIsLocal(){String v="WEBVTT\n\nSTYLE\n::cue { color: white }\n\nNOTE ignore me\nnot dialogue\n\ncue-id\n00:01.000 --> 00:02.500 align:start\n<v Alice><c.yellow>One &amp; two</c></v>\n";Subtitles d=Subtitles.parse(v);assertEquals("vtt",d.format);assertEquals("1. One & two",Batch.lines(d.cues));assertTrue(d.render(Collections.singletonMap(1,"甲乙"),false).contains("cue-id\n00:01.000 --> 00:02.500 align:start\n甲乙"));}
    @Test public void assHonorsFormatAndPreservesDrawing(){String a="[Script Info]\nScriptType: v4.00+\n[Events]\nFormat: Start, End, Name, Text\nComment: skip\nDialogue: 0:00:01.00,0:00:02.00,Bob,{\\i1}Hi, Bob\\NWelcome\nDialogue: 0:00:03.00,0:00:04.00,,{\\p1}m 0 0 l 5 5\n";Subtitles d=Subtitles.parse(a);assertEquals("1. Hi, Bob Welcome",Batch.lines(d.cues));assertEquals("ass",d.format);String out=d.render(Collections.singletonMap(1,"你好"),false);assertTrue(out.contains(",Bob,你好\n"));assertTrue(out.contains("{\\p1}m 0 0"));assertTrue(out.contains("Comment: skip"));assertEquals("0:00:02.00",d.cues.get(0).end);assertEquals("ssa",Subtitles.parse(a.replace("v4.00+","v4.00")).format);}
    @Test public void malformedAndPartialAreNotExported(){assertThrows(IllegalArgumentException.class,()->Subtitles.parse("garbage"));assertThrows(IllegalArgumentException.class,()->Subtitles.parse(srt.replace("\r\n\r\n","\r\n")));assertThrows(IllegalArgumentException.class,()->Subtitles.parse(srt).render(Collections.emptyMap(),true));}
}