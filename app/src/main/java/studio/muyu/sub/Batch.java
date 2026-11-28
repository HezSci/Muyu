package studio.muyu.sub;
import java.util.*;
import java.util.regex.*;

public final class Batch {
    public static String lines(List<Subtitles.Cue> cues){
        StringJoiner s=new StringJoiner("\n");for(Subtitles.Cue c:cues)s.add(c.id+". "+oneLine(c.text));return s.toString();
    }
    public static String oneLine(String s){return s.replaceAll("[\\s\\p{Z}]+"," ").trim();}
    private static final Pattern ROW=Pattern.compile("^([1-9][0-9]*)[.．、:：)]\\s*(.+)$");
    public static Map<Integer,String> match(String reply,List<Subtitles.Cue> cues){
        Set<Integer> expected=new HashSet<>(); for(Subtitles.Cue c:cues)expected.add(c.id);
        Map<Integer,String> result=new LinkedHashMap<>();
        for(String line:reply.trim().split("\\r?\\n")){
            if(line.trim().isEmpty())continue;
            Matcher m=ROW.matcher(line.trim()); if(!m.matches())throw new IllegalArgumentException("模型未按每行「编号. 译文」返回");
            int id=Integer.parseInt(m.group(1));String t=m.group(2).trim();
            if(!expected.contains(id)||t.isEmpty()||result.put(id,t)!=null)throw new IllegalArgumentException("译文编号重复、越界或为空："+id);
        }
        expected.removeAll(result.keySet());if(!expected.isEmpty())throw new IllegalArgumentException("模型漏译编号 "+expected);
        return result;
    }
}