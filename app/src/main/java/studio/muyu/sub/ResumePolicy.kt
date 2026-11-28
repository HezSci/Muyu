package studio.muyu.sub

/** No deletion is eligible without evidence of a successful export by this version. */
internal data class ResumeEntry(val id:String,val title:String,val bytes:Long,val exported:Long)
internal object ResumePolicy {
    const val limit=32L*1024*1024
    const val age=30L*24*60*60*1000
    fun evict(items:List<ResumeEntry>,active:String,now:Long):List<String>{
        var bytes=items.sumOf{it.bytes};val drop=mutableListOf<String>()
        for(i in items.filter{it.id!=active && it.exported>0}.sortedBy{it.exported}){
            if(bytes>limit || now-i.exported>=age){drop+=i.id;bytes-=i.bytes}
        };return drop
    }
    fun allowStart(items:List<ResumeEntry>,id:String)=items.any{it.id==id} || items.sumOf{it.bytes}<limit
}