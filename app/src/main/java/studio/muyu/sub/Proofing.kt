package studio.muyu.sub

import java.text.Normalizer
import java.util.Locale
internal object GroupPicker {
    fun quick(sorted:List<String>,selected:String):List<String>{val five=sorted.take(5);return if(selected in sorted && selected !in five)five.take(4)+selected else five}
    private fun fold(s:String)=Normalizer.normalize(s,Normalizer.Form.NFKC).lowercase(Locale.ROOT).filterNot(Char::isWhitespace)
    fun matches(name:String,query:String):Boolean{val needle=fold(query);if(needle.isEmpty())return true;var i=0;for(ch in fold(name)){if(ch==needle[i] && ++i==needle.length)return true};return false}
}
internal object Proofing {
    fun replace(current:Map<Int,String>,id:Int,expected:String,input:String):Map<Int,String>{
        require(current[id]==expected){"译文已变化，请重新打开校对"};val text=input.trim().replace("\r\n","\n").replace('\r','\n');require(text.isNotBlank()){"译文不能为空"};require(text.lines().none{it.isBlank()}){"字幕不能含空白段落，请删去空行"};return current+(id to text)
    }
}