package studio.muyu.sub

import java.io.InputStream
import java.util.Base64
import java.util.PriorityQueue
import java.util.zip.GZIPInputStream
import java.util.regex.Pattern

/** Ordinary text BPE. Binary keys use ISO-8859-1 (one char per byte). */
class Tokens(val encoding:String, stream:InputStream) {
    private val ranks=HashMap<String,Int>(if(encoding=="cl100k_base")150000 else 280000)
    private val pattern=Pattern.compile(if(encoding=="cl100k_base") """'(?i:[sdmt]|ll|ve|re)|[^\r\n\p{L}\p{N}]?+\p{L}++|\p{N}{1,3}+| ?[^\s\p{L}\p{N}]++[\r\n]*+|\s++$|\s*[\r\n]|\s+(?!\S)|\s""" else """[^\r\n\p{L}\p{N}]?[\p{Lu}\p{Lt}\p{Lm}\p{Lo}\p{M}]*[\p{Ll}\p{Lm}\p{Lo}\p{M}]+(?i:'s|'t|'re|'ve|'m|'ll|'d)?|[^\r\n\p{L}\p{N}]?[\p{Lu}\p{Lt}\p{Lm}\p{Lo}\p{M}]+[\p{Ll}\p{Lm}\p{Lo}\p{M}]*(?i:'s|'t|'re|'ve|'m|'ll|'d)?|\p{N}{1,3}| ?[^\s\p{L}\p{N}]+[\r\n/]*|\s*[\r\n]+|\s+(?!\S)|\s+""")
    init { GZIPInputStream(stream).bufferedReader().useLines { rows->rows.forEach { val i=it.indexOf(' ');ranks[String(Base64.getDecoder().decode(it.substring(0,i)),Charsets.ISO_8859_1)]=it.substring(i+1).toInt() } } }
    private data class Merge(val rank:Int,val left:Int,val mid:Int,val end:Int)
    private fun piece(s:String):Int {
        if(s in ranks)return 1
        val n=s.length;val next=IntArray(n+1){it+1};val prev=IntArray(n+1){it-1};val q=PriorityQueue(compareBy<Merge>{it.rank}.thenBy{it.left});var size=n
        fun offer(i:Int){if(i<0||i>=n)return;val m=next[i];if(m>=n)return;val e=next[m];if(e-i>128)return;ranks[s.substring(i,e)]?.let { q.add(Merge(it,i,m,e)) }}
        for(i in 0 until n-1)offer(i)
        while(q.isNotEmpty()){val (r,i,m,e)=q.remove();if(next[i]!=m||next[m]!=e)continue;next[i]=e;prev[e]=i;next[m]=-1;size--;offer(prev[i]);offer(i)};return size
    }
    fun count(text:String):Int {val m=pattern.matcher(text);var n=0;while(m.find()){n+=piece(String(m.group().toByteArray(),Charsets.ISO_8859_1))};return n}
    companion object {fun resolve(model:String,setting:String)=when {setting!="auto"->setting;model.startsWith("gpt-3.5")||model.startsWith("gpt-4-")||model=="gpt-4"->"cl100k_base";else->"o200k_base"}}
}
data class History(val text:String="",val tokens:Int=0)
fun historyWindow(linesNewestFirst:Sequence<String>,budget:Int,count:(String)->Int):History {
    if(budget<=0)return History();val head="【参考区，不要输出】\n";val taken=ArrayDeque<String>();var n=count(head)
    for(line in linesNewestFirst){if(line.toByteArray().size.toLong()>128L*budget)break;val cost=count(line);if(n+cost>budget+8)break;taken.addFirst(line);n+=cost}
    while(taken.isNotEmpty()){val text=head+taken.joinToString("");val actual=count(text);if(actual<=budget)return History(text,actual);taken.removeFirst()};return History()
}