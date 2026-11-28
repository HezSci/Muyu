package studio.muyu.sub;

import java.util.*;
import java.util.regex.*;

/** The immutable source is a template. Cues contain only editable payload spans. */
public final class Subtitles {
    public static final class Cue {
        public final int id, first, last;
        public final String start, end, text, prefix;
        Cue(int id, int first, int last, String start, String end, String text, String prefix) {
            this.id=id; this.first=first; this.last=last; this.start=start; this.end=end; this.text=text; this.prefix=prefix;
        }
    }
    public final String format;
    public final List<Cue> cues;
    private final String[] lines;
    private final String newline;
    private Subtitles(String fmt,List<Cue> cues,String[] lines,String newline) {
        if(cues.isEmpty()) throw new IllegalArgumentException("没有找到可翻译的对白");
        this.format=fmt; this.cues=Collections.unmodifiableList(cues); this.lines=lines; this.newline=newline;
    }
    private static final String CLOCK="((?:\\d{1,}:)?\\d{2}:\\d{2}[.,]\\d{1,3})";
    private static final Pattern TIME=Pattern.compile("^\\s*"+CLOCK+"\\s*-->\\s*"+CLOCK+"(?:\\s+.*)?\\s*$");
    private static final Pattern TAG=Pattern.compile("(?i)</?(?:i|b|u|s|font|ruby|rt|c|v|lang|span)(?:[.\\s][^<>]*)?\\s*>|<(?:\\d+:)?\\d{2}:\\d{2}\\.\\d{3}>");
    private static final Pattern ASS_CMD=Pattern.compile("\\{[^{}]*\\}");
    private static final Pattern DRAW=Pattern.compile("\\\\p(\\d+)(?![a-z])",Pattern.CASE_INSENSITIVE);
    private static final Pattern OVERRIDE=Pattern.compile("\\{\\\\[^{}]*\\}"), BREAK=Pattern.compile("(?i)<br\\s*/?>"), EOL=Pattern.compile("[\\r\\n]+");
    private static String plain(String s, boolean ass) {
        if(ass) {
            Matcher m=ASS_CMD.matcher(s); int pos=0; boolean draw=false; StringBuilder b=new StringBuilder();
            while(m.find()) { if(!draw)b.append(s,pos,m.start()); Matcher d=DRAW.matcher(m.group()); while(d.find())draw=!d.group(1).matches("0+"); pos=m.end(); }
            if(!draw)b.append(s.substring(pos)); s=b.toString();
        } else s=OVERRIDE.matcher(s).replaceAll("");
        s=BREAK.matcher(s).replaceAll("\n");
        s=TAG.matcher(s).replaceAll("").replace("\\N","\n").replace("\\n","\n").replace("\\h"," ");
        return s.replace("&nbsp;"," ").replace("&lt;","<").replace("&gt;",">").replace("&"+"quot;","\"").replace("&amp;","&").trim();
    }
    private static void check(boolean ok,int line){if(!ok)throw new IllegalArgumentException("第 "+(line+1)+" 行的字幕结构不受支持，请检查源文件");}
    public static Subtitles parse(String raw) {
        String newline=raw.contains("\r\n")?"\r\n":raw.contains("\r")?"\r":"\n";
        String[] l=raw.replaceFirst("^\uFEFF","").split("\\r\\n|\\r|\\n",-1); List<Cue> a=new ArrayList<>();
        int begin=0; while(begin<l.length && l[begin].trim().isEmpty())begin++;
        boolean vtt=begin<l.length && l[begin].trim().matches("WEBVTT(?:[ \\t].*)?");
        boolean ass=!vtt && Arrays.stream(l).anyMatch(x->x.trim().equalsIgnoreCase("[Events]"));
        String fmt=vtt?"vtt":ass?"ass":"srt";
        if(ass) {
            boolean events=false; List<String> cols=null;
            for(int i=0;i<l.length;i++) {
                String s=l[i].trim(), lo=s.toLowerCase(Locale.ROOT);
                if(lo.equals("[v4 styles]")||lo.matches("scripttype\\s*:\\s*v4\\.00"))fmt="ssa";
                if(s.startsWith("[")) {events=lo.equals("[events]");cols=null;continue;}
                if(!events)continue;
                if(lo.startsWith("format:")) {cols=new ArrayList<>();for(String f:lo.substring(7).split(","))cols.add(f.trim());continue;}
                if(!lo.startsWith("dialogue:"))continue;
                check(cols!=null && cols.contains("start") && cols.contains("end") && cols.indexOf("text")==cols.size()-1,i);
                String after=l[i].substring(l[i].indexOf(':')+1);String[] f=after.split(",",cols.size());check(f.length==cols.size(),i);
                String payload=f[f.length-1],text=plain(payload,true);if(text.isEmpty())continue;
                a.add(new Cue(a.size()+1,i,i,f[cols.indexOf("start")].trim(),f[cols.indexOf("end")].trim(),text,l[i].substring(0,l[i].length()-payload.length())));
            }
        } else {
            for(int i=begin;i<l.length;) {
                if(l[i].trim().isEmpty()){i++;continue;} int b=i;while(i<l.length&&!l[i].trim().isEmpty())i++;
                String h=l[b].trim(); if(vtt && (b==begin || h.matches("NOTE(?:[ \\t].*)?|STYLE|REGION")))continue;
                int t=b;Matcher m=TIME.matcher(l[t]);if(!m.matches() && t+1<i)m=TIME.matcher(l[++t]);check(m.matches(),b);
                if(t+1==i)continue;for(int j=t+1;j<i;j++)check(!TIME.matcher(l[j]).matches(),j);String text=plain(String.join("\n",Arrays.copyOfRange(l,t+1,i)),false);
                if(!text.isEmpty())a.add(new Cue(a.size()+1,t+1,i-1,m.group(1),m.group(2),text,""));
            }
        }
        return new Subtitles(fmt,a,l,newline);
    }
    public String render(Map<Integer,String> translated,boolean bilingual) {
        List<String> out=new ArrayList<>();int pos=0;
        for(Cue c:cues){
            String t=translated.get(c.id);if(t==null||t.trim().isEmpty())throw new IllegalArgumentException("字幕 #"+c.id+" 尚未翻译");
            while(pos<c.first)out.add(lines[pos++]);
            boolean script=format.equals("ass")||format.equals("ssa");
            // Translations are plain dialogue, never reinsert model-provided markup as commands.
            t=t.replace("\r\n","\n").replace('\r','\n');
            if(script)t=t.replace('{','｛').replace('}','｝').replace('\\','＼');
            else t=t.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;");
            t=t.replace("\n",script?"\\N":newline);
            if(bilingual && script)out.add(lines[c.first]+"\\N"+t);
            else {if(bilingual)for(int j=c.first;j<=c.last;j++)out.add(lines[j]);out.add(c.prefix+t);}
            pos=c.last+1;
        }
        while(pos<lines.length)out.add(lines[pos++]);return String.join(newline,out);
    }
}
