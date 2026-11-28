package studio.muyu.sub

import android.content.Context
import android.util.AtomicFile
import java.io.File

internal class ResumeStore(app:Context){
    private val dir=app.noBackupFilesDir
    private val options=app.getSharedPreferences("options",0)
    private val meta=app.getSharedPreferences("resume-index-v1",0)
    private val filename=Regex("translation-([0-9a-f]{64})\\.json(?:\\.(?:bak|new))?")
    private val valid=Regex("[0-9a-f]{64}")
    @Synchronized fun list():List<ResumeEntry>{
        val sizes=mutableMapOf<String,Long>()
        for(f in dir.listFiles().orEmpty()){val id=filename.matchEntire(f.name)?.groupValues?.get(1)?:continue;sizes[id]=(sizes[id]?:0)+f.length()}
        for((k,v) in options.all){if(!k.startsWith("names-v1-") || v !is String)continue;val id=k.removePrefix("names-v1-");if(valid.matches(id))sizes[id]=(sizes[id]?:0)+v.toByteArray().size}
        return sizes.map{(id,n)->ResumeEntry(id,meta.getString("label-$id",null)?:"旧版记录 · ${id.take(8)}",n,meta.getLong("export-$id",0))}.sortedBy{it.title}
    }
    @Synchronized fun label(id:String,name:String){meta.edit().putString("label-$id",name).apply()}
    @Synchronized fun beforeCorrection(id:String){check(meta.edit().remove("export-$id").commit()){"无法更新校对保护状态"}}
    @Synchronized fun exported(id:String){meta.edit().putLong("export-$id",System.currentTimeMillis()).apply()}
    @Synchronized fun remove(ids:List<String>){if(ids.isEmpty())return;val a=options.edit();val b=meta.edit();for(id in ids){require(valid.matches(id));val base=File(dir,"translation-$id.json");AtomicFile(base).delete();for(f in listOf(base,File(base.path+".bak"),File(base.path+".new")))check(!f.exists() || f.delete()){"缓存删除失败，请重试"};a.remove("names-v1-$id");b.remove("label-$id").remove("export-$id")};check(a.commit() && b.commit()){"缓存索引保存失败，请重试"}}
    @Synchronized fun trim(active:String):List<ResumeEntry>{val all=list();val drop=ResumePolicy.evict(all,active,System.currentTimeMillis());remove(drop);return if(drop.isEmpty())all else all.filterNot{it.id in drop}}
}