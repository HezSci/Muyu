package studio.muyu.sub

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import top.yukonga.miuix.kmp.basic.Text
import java.util.Locale
private fun bytes(n:Long)=when{n<1024->"$n B";n<1024*1024->"${(n+1023)/1024} KiB";else->String.format(Locale.ROOT,"%.1f MiB",n/1048576.0)}
@Composable internal fun CachePanel(vm:Desk){
    var show by remember{mutableStateOf(false)};var confirm by remember{mutableStateOf(emptyList<ResumeEntry>())}
    Panel{Cap("04   /   本地续译记录");Hint("保留未导出的进度。已导出满 30 天，或记录超过 32 MiB 时，优先清理非当前文件中最早导出的记录。")
        Action("管理本地记录",!vm.busy){show=true;vm.refreshRecords()}}
    if(show && confirm.isEmpty())Dialog(onDismissRequest={show=false}){Panel{Cap("本地记录   /   ${vm.records.size} 份 · 约 ${bytes(vm.records.sumOf{it.bytes})}");Hint("包含译文进度和本集术语候选。不含作品词表、API Key 或已另存的字幕。旧版记录未确认导出，不会自动删除。")
        if(vm.cacheNote.isNotEmpty())Hint(vm.cacheNote);LazyColumn(Modifier.fillMaxWidth().heightIn(max=260.dp)){items(vm.records,key={it.id}){r->Row(Modifier.fillMaxWidth()){Column(Modifier.weight(1f)){Text(r.title);Hint("${bytes(r.bytes)} · "+if(r.exported>0)"已导出" else "未确认导出")};Action("清理",!vm.busy){confirm=listOf(r)}}}}
        Action("清理全部记录",!vm.busy&&vm.records.isNotEmpty()){confirm=vm.records};Action("关闭"){show=false}
    }}
    if(show&&confirm.isNotEmpty())Dialog(onDismissRequest={confirm=emptyList()}){Panel{Cap("确认清理本地记录");Text(if(confirm.size==1)confirm[0].title else "共 ${confirm.size} 份记录");Hint("将删除所选译文进度和术语候选，包括未导出部分。若包含当前字幕，预览也会重置。以后重译可能重新计费。原文件、已另存字幕、作品词表和设置不受影响。");Action("返回，不清理"){confirm=emptyList()};Action("确认清理",!vm.busy,true){vm.clearRecords(confirm.map{it.id});confirm=emptyList()}}}
}