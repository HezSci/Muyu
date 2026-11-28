package studio.muyu.sub

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.DocumentsContract
import android.util.AtomicFile
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.*
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.security.MessageDigest

class Desk(private val app:Application):AndroidViewModel(app) {
    private val pref=app.getSharedPreferences("options",0)
    private fun get(k:String,d:String)=pref.getString(k,d)?:d
    private val defaults=Options()
    var options by mutableStateOf(defaults.copy(base=get("base",defaults.base),model=get("model",defaults.model),language=get("lang",defaults.language),note=get("note",""),prompt=get("prompt",defaults.prompt),effort=get("effort","default"),batch=get("batch","20"),budget=get("historyTokens","2048"),encoding=get("encoding","auto"),collect=pref.getBoolean("collect",true))); private set
    private val vault=KeyVault(app)
    var keyReady by mutableStateOf(false); private set
    var keyWarning by mutableStateOf(""); private set
    init {viewModelScope.launch {try{val value=withContext(Dispatchers.IO){vault.read()};options=options.copy(key=value)}catch(e:Exception){keyWarning="本机密钥无法读取，请重新填写后保存。"}finally{keyReady=true}}}
    suspend fun save(o:Options) {
        check(keyReady){"正在读取本机设置"};check(!busy){"请先暂停翻译或等待当前任务完成"};o.validate()
        val changed=o.language!=options.language
        busy=true
        try {
            if(o.key!=options.key || keyWarning.isNotEmpty()){withContext(Dispatchers.IO){vault.write(o.key)};keyWarning=""};options=o;pref.edit().putString("base",o.base).putString("model",o.model).putString("lang",o.language).putString("prompt",o.prompt).putString("note",o.note).putString("batch",o.batch).putString("historyTokens",o.budget).putString("encoding",o.encoding).putBoolean("collect",o.collect).putString("effort",o.effort).apply()
        } finally { busy=false }
        if(changed){val src=input;doc=null;result.clear();if(src!=null)open(src)}
    }
    var doc by mutableStateOf<Subtitles?>(null); private set
    var name by mutableStateOf(""); private set
    var result=mutableStateMapOf<Int,String>(); private set
    var status by mutableStateOf("支持 SRT、WebVTT、ASS 和 SSA"); private set
    var busy by mutableStateOf(false); private set
    var translating by mutableStateOf(false); private set
    private var input:Uri?=null
    val book=Book(app.getSharedPreferences("works",0))
    var candidates by mutableStateOf<Map<String,String>>(emptyMap()); private set
    var metrics by mutableStateOf(""); private set
    private var encoder:Tokens?=null
    var extracting by mutableStateOf(false); private set
    var scanned by mutableStateOf(false); private set
    private fun scanKey(id:String,lang:String)="names-v1-"+digest((id+"/"+lang).toByteArray())
    private val resumes=ResumeStore(app)
    internal var records by mutableStateOf(emptyList<ResumeEntry>());private set
    var cacheNote by mutableStateOf("");private set
    private fun recordId(h:String,lang:String)=scanKey(h,lang).removePrefix("names-v1-")
    private fun currentRecord()=if(doc==null) "" else recordId(hash,options.language)
    fun refreshRecords(){if(busy)return;busy=true;cacheNote="正在读取…";val active=currentRecord();viewModelScope.launch{try{records=withContext(Dispatchers.IO){resumes.trim(active)};cacheNote=if(records.isEmpty())"没有本地记录" else ""}catch(e:Exception){cacheNote="读取失败：${e.localizedMessage}"}finally{busy=false}}}
    fun clearRecords(ids:List<String>){if(busy || ids.isEmpty())return;busy=true;val active=currentRecord();viewModelScope.launch{try{records=withContext(Dispatchers.IO){resumes.remove(ids);resumes.list()};if(active in ids){result.clear();candidates=emptyMap();scanned=false;metrics="";status="本集续译记录已清理"};cacheNote="已清理 ${ids.size} 份记录"}catch(e:Exception){cacheNote="清理未完成：${e.localizedMessage}"}finally{busy=false}}}
    private var hash=""
    private var job:Job?=null
    private val resolver get()=app.contentResolver
    private fun checkpoint(id:String,lang:String):AtomicFile {
        val fileKey=digest((id+"/"+lang).toByteArray());return AtomicFile(File(app.noBackupFilesDir,"translation-$fileKey.json"))
    }
    private fun digest(b:ByteArray)=MessageDigest.getInstance("SHA-256").digest(b).joinToString(""){"%02x".format(it)}
    private fun read(uri:Uri):ByteArray {
        val stream=resolver.openInputStream(uri) ?: error("文件打不开")
        return stream.use { i->val o=ByteArrayOutputStream();val b=ByteArray(8192);while(true){val n=i.read(b);if(n<0)break;require(o.size()+n<=8*1024*1024){"本版单文件上限为 8 MiB"};o.write(b,0,n)};o.toByteArray() }
    }
    private fun decode(b:ByteArray):String {
        if(b.size>=2 && ((b[0]==(-1).toByte()&&b[1]==(-2).toByte())||(b[1]==(-1).toByte()&&b[0]==(-2).toByte())))return String(b,Charsets.UTF_16)
        return runCatching { Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(b)).toString() }.getOrElse { Charset.forName("GB18030").newDecoder().decode(ByteBuffer.wrap(b)).toString() }
    }
    fun open(uri:Uri){
        if(busy)return;busy=true;status="正在识别字幕…"
        viewModelScope.launch {try {
            val (d,n,h)=withContext(Dispatchers.IO){val b=read(uri);val n=resolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use { if(it.moveToFirst())it.getString(0) else null }?:"字幕";Triple(Subtitles.parse(decode(b)),n,digest(b))}
            val cached=withContext(Dispatchers.IO){val id=recordId(h,options.language);resumes.trim(id);val f=checkpoint(h,options.language);if(!f.baseFile.exists() && !File(f.baseFile.path+".bak").exists())emptyMap() else {val j=JSONObject(String(f.readFully(),Charsets.UTF_8));d.cues.mapNotNull { c->j.optString(c.id.toString()).takeIf { it.isNotBlank() }?.let { c.id to it } }.toMap()}}
            val saved=pref.getString(scanKey(h,options.language),null)?.let{runCatching{val j=JSONObject(it);j.keys().asSequence().associateWith(j::getString)}.getOrNull()};if(cached.isNotEmpty() || saved!=null)resumes.label(recordId(h,options.language),"$n · ${options.language}");scanned=saved!=null;candidates=saved.orEmpty();metrics="";input=uri;doc=d;name=n;hash=h;result.clear();result.putAll(cached);status=if(cached.isEmpty())"已识别 ${d.cues.size} 条对白" else "已恢复 ${cached.size} 条译文"
        }catch(e:Exception){status="导入失败：${e.localizedMessage}"}finally{busy=false} }
    }
    fun correct(document:Subtitles,id:Int,expected:String,text:String,finished:(String?)->Unit){
        if(busy || doc!==document){finished("字幕已切换或任务进行中，请稍后再试");return}
        val snapshot=result.toMap();val next=try{Proofing.replace(snapshot,id,expected,text)}catch(e:IllegalArgumentException){finished(e.message);return};val revised=next.getValue(id)
        if(revised==expected){finished(null);return}
        val language=options.language;val file=checkpoint(hash,language);val rid=recordId(hash,language);busy=true
        viewModelScope.launch {try{
            withContext(Dispatchers.IO){
                // Protect this revision before writing it, even if the process dies during save.
                resumes.beforeCorrection(rid);val json=JSONObject();next.forEach{(n,t)->json.put(n.toString(),t)}
                val out=file.startWrite();try{out.write(json.toString().toByteArray(Charsets.UTF_8));file.finishWrite(out)}catch(e:Exception){file.failWrite(out);throw e}
            };result[id]=revised;status="已保存第 $id 条校对；需要文件时请重新另存。";finished(null)
        }catch(e:Exception){finished("校对未保存：${e.localizedMessage}")}finally{busy=false}}
    }

    fun pause(){job?.cancel()}
    fun start(){
        val d=doc?:return;if(busy)return;val o=options
        try{o.validate()}catch(e:Exception){status=e.message.orEmpty();return}
        busy=true;translating=true
        val fixedTerms=book.stablePrompt();job=viewModelScope.launch {var range="";try{
            val id=recordId(hash,o.language);val allowed=withContext(Dispatchers.IO){ResumePolicy.allowStart(resumes.trim(id),id)};if(!allowed){status="本地续译记录已达 32 MiB，请先到设置清理，或导出已有译文。";return@launch}
            for(group in d.cues.filter { it.id !in result }.chunked(o.batch.toInt())){
                val from=group.first().id-1;range="#${from+1}–${group.last().id}";status="正在翻译 $range"
                val snap=result.toMap();val enc=Tokens.resolve(o.model,o.encoding)
                val history=withContext(Dispatchers.Default){if(from==0 || snap.isEmpty() || o.budget=="0") History() else {val tk=encoder?.takeIf{it.encoding==enc}?:Tokens(enc,app.assets.open("$enc.bpepack")).also{encoder=it};historyWindow((from-1 downTo 0).asSequence().mapNotNull{i->val c=d.cues[i];snap[c.id]?.let{Batch.oneLine(c.text)+" → "+it+"\n"}},o.budget.toInt(),tk::count)}}
                val (got,cached)=Translator.translate(o,group,history,fixedTerms);
                metrics="历史 ${history.tokens} / ${o.budget} token（$enc）　·　缓存命中："+(cached?.let{"$it token"}?:"服务未报告")
                // Do not publish a partial batch. Finish a started atomic save even if paused.
                withContext(NonCancellable){withContext(Dispatchers.IO){val f=checkpoint(hash,o.language);val j=JSONObject();(snap+got).forEach{(id,t)->j.put(id.toString(),t)};val s=f.startWrite();try{s.write(j.toString().toByteArray());f.finishWrite(s)}catch(e:Exception){f.failWrite(s);throw e}};if(snap.isEmpty())resumes.label(id,"$name · ${o.language}");result.putAll(got)}
                ensureActive()
            };status="翻译完成，可以导出。作品词表已沿用，无需再次识别。"
        }catch(e:CancellationException){status=if(extracting)"已停止识别，译文仍可导出" else "已暂停，完成的批次已保留"}catch(e:Exception){status=if(extracting)"译文已完成；术语识别失败：${e.localizedMessage}" else "$range 未完成：${e.localizedMessage}。可调整设置后继续。"}finally{busy=false;translating=false;extracting=false}}
    }
    private suspend fun extract(d:Subtitles,o:Options){
        extracting=true;val out=linkedMapOf<String,String>();val chunks=d.cues.chunked(o.batch.toInt().coerceAtMost(60));for((i,cues) in chunks.withIndex()){status="识别本集术语 ${i+1}/${chunks.size}";Translator.names(o,cues.map{it.text to result[it.id].orEmpty()}).forEach{(s,t)->out.putIfAbsent(s,t)}}
        pref.edit().putString(scanKey(hash,o.language),JSONObject(out).toString()).apply();scanned=true;candidates=out;status=if(out.isEmpty())"本集未发现有依据的术语" else "发现 ${out.size} 个候选，请核对后保存"
    }
    fun scan(){val d=doc?:return;if(busy||result.size!=d.cues.size)return;busy=true;job=viewModelScope.launch{try{extract(d,options)}catch(e:CancellationException){status="已停止识别"}catch(e:Exception){status="识别失败：${e.localizedMessage}，译文仍保留"}finally{extracting=false;busy=false}}}
    fun export(uri:Uri,bilingual:Boolean){
        val d=doc?:return;if(busy)return;val src=input?:return
        val same=uri==src || (src.authority==uri.authority && runCatching { DocumentsContract.getDocumentId(uri)==DocumentsContract.getDocumentId(src) }.getOrDefault(false))
        if(same){status="不能写入原文件，请另选新文件";return};busy=true;val done=result.toMap()
        viewModelScope.launch{try{withContext(Dispatchers.IO){val bytes=d.render(done,bilingual).toByteArray();(resolver.openOutputStream(uri,"wt")?:error("无法创建文件")).use { it.write(bytes) }};resumes.exported(currentRecord());status="已另存${if(bilingual)"双语" else "译文"}字幕，原文件未改动"}catch(e:Exception){status="导出失败：${e.localizedMessage}"}finally{busy=false}}
    }
}