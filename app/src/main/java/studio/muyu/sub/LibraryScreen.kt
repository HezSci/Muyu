package studio.muyu.sub

import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.Dialog
import top.yukonga.miuix.kmp.basic.*

@Composable internal fun LibraryScreen(book:Book,active:Boolean=true){
    var tab by rememberSaveable{mutableIntStateOf(if(book.active.isEmpty())1 else 0)}
    val group=book.active;val terms=book.groups[group].orEmpty();val isGroup=tab==1
    val all=if(isGroup)book.groups.keys else terms.keys
    var search by remember(group,tab){mutableStateOf("")};val rows=remember(book.groups,group,tab,search){all.filter{it.contains(search,true)||(!isGroup&&terms[it].orEmpty().contains(search,true))}.sorted()}
    var multi by remember(group,tab){mutableStateOf(false)};var selected by remember(group,tab){mutableStateOf(setOf<String>())};var confirm by remember{mutableStateOf(false)}
    var dialog by remember{mutableStateOf("")};var original by remember{mutableStateOf<String?>(null)};var src by remember{mutableStateOf("")};var dst by remember{mutableStateOf("")};var err by remember{mutableStateOf("")}
    fun edit(key:String?){original=key;src=key.orEmpty();dst=terms[key].orEmpty();err="";dialog=if(isGroup)"分组" else "词条"}
    fun toggle(key:String){selected=if(key in selected) selected-key else selected+key}
    BackHandler(active&&multi&&!confirm&&dialog.isEmpty()){multi=false;selected=emptySet()}
    LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(8.dp),contentPadding=PaddingValues(bottom=16.dp)){
        item{Panel{Cap("ARCHIVE    /    作品手帐");Text(group.ifEmpty{"未启用作品"},fontSize=22.sp,fontWeight=FontWeight.SemiBold);Hint("${book.groups.size} 个分组   ·   当前作品 ${terms.size} 条术语");TabRow(listOf("词条","作品分组"),tab,Modifier.fillMaxWidth(),maxWidth=160.dp,colors=TabRowDefaults.tabRowColors(selectedBackgroundColor=MiuixTheme.colorScheme.primary,selectedContentColor=MiuixTheme.colorScheme.onPrimary,backgroundColor=MiuixTheme.colorScheme.secondaryContainer),onTabSelected={tab=it});if(!isGroup)Groups(book,group,book::select,"不使用")}}
        item{Panel{Field(if(isGroup)"搜索分组" else "搜索原词或译名",search){search=it};Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            if(!multi){Action(if(isGroup)"新建分组" else "新增词条",isGroup||group.isNotEmpty(),true){edit(null)};Action("选择",rows.isNotEmpty()){multi=true}}
            else{Action("取消"){multi=false;selected=emptySet()};Action("全选结果"){selected=selected+rows};Action("删除 (${selected.size})",selected.isNotEmpty()){confirm=true}}
        };if(multi)Hint("已选 ${selected.size} 项；更换搜索条件不清空选择。")}}
        if(rows.isEmpty())item{Hint(if(!isGroup&&group.isEmpty())"先到「作品分组」新建或启用一个作品。" else if(search.isNotEmpty())"没有匹配结果" else "这里还没有记录。")}
        items(rows,key={it}){k->Panel{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f).clickable{if(multi)toggle(k) else if(isGroup){book.select(k);tab=0}else edit(k)}){Text(k,fontWeight=FontWeight.SemiBold);Hint(if(isGroup)"${book.groups[k].orEmpty().size} 条词条"+if(k==group)" · 已启用" else "" else terms[k].orEmpty())};if(multi)Action(if(k in selected)"已选" else "选择",primary=k in selected){toggle(k)} else Action(if(isGroup)"改名" else "编辑"){edit(k)}}}}
    }
    if(dialog.isNotEmpty())Dialog(onDismissRequest={dialog=""}){Panel{Cap(if(original==null)"新增$dialog" else "编辑$dialog");Field(if(isGroup)"作品名" else "原词",src){src=it};if(!isGroup)Field("统一译名",dst){dst=it};if(err.isNotEmpty())Hint(err);Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){Action("取消"){dialog=""};Action("保存",primary=true){runCatching{if(isGroup){val old=original;if(old==null){require(src.trim() !in book.groups){"已存在同名分组"};book.store(src,emptyMap());book.select(src.trim())}else book.rename(old,src)}else book.editTerm(group,original,src,dst);dialog=""}.onFailure{err=it.message.orEmpty()}}}}}
    if(confirm)Dialog(onDismissRequest={confirm=false}){Panel{Cap("确认删除");Text(if(isGroup)"删除 ${selected.size} 个分组及其中 ${selected.sumOf{book.groups[it].orEmpty().size}} 条术语？" else "从「$group」删除 ${selected.size} 条术语？",fontWeight=FontWeight.Bold);Hint(selected.sorted().take(4).joinToString("、")+if(selected.size>4)" 等" else "");Hint("不改动原字幕或已生成的译文。删除后不可恢复。");Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Action("取消"){confirm=false};Action("确认删除"){if(isGroup)book.dropGroups(selected)else book.dropTerms(group,selected);selected=emptySet();multi=false;confirm=false}}}}
}