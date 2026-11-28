package studio.muyu.sub;
import org.junit.Test;
import static org.junit.Assert.*;
import java.util.*;

public class BilingualTest {
    private void roundTrip(String source,String expected,String join){
        Subtitles before=Subtitles.parse(source); Map<Integer,String> zh=Collections.singletonMap(1,"谢谢你，莲。");
        String out=before.render(zh,true);assertTrue(out,out.contains(expected+join+"谢谢你，莲。"));
        Subtitles after=Subtitles.parse(out);assertEquals(before.format,after.format);assertEquals(1,after.cues.size());
        Subtitles.Cue a=before.cues.get(0),b=after.cues.get(0);assertEquals(a.start,b.start);assertEquals(a.end,b.end);assertEquals(a.text+"\n谢谢你，莲。",b.text);
    }
    @Test public void srtKeepsSourceLinesAndCRLF(){roundTrip("1\r\n00:00:01,000 --> 00:00:02,500\r\nありがとう、\r\n蓮。\r\n","ありがとう、\r\n蓮。","\r\n");}
    @Test public void vttKeepsCueIdSettingsAndLineBreak(){roundTrip("WEBVTT\n\nscene-1\n00:01.000 --> 00:02.500 align:start\nありがとう、蓮。\n","scene-1\n00:01.000 --> 00:02.500 align:start\nありがとう、蓮。","\n");}
    private void script(String version){String event="Dialogue: 0:00:01.00,0:00:02.50,{\\i1}ありがとう、蓮。{\\i0}";roundTrip("[Script Info]\nScriptType: "+version+"\n[Events]\nFormat: Start, End, Text\n"+event+"\n",event,"\\N");}
    @Test public void assHasOneEventAndAHardBreak(){script("v4.00+");}
    @Test public void ssaHasOneEventAndAHardBreak(){script("v4.00");}
}