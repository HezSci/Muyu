package studio.muyu.sub

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable internal fun Groups(book:Book,selected:String,onSelect:(String)->Unit,empty:String){
    val all=remember(book.groups){book.groups.keys.sorted()};val quick=remember(all,selected){GroupPicker.quick(all,selected)}
    var more by rememberSaveable{mutableStateOf(false)}
    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
            Action(empty,primary=selected.isEmpty()){onSelect("")};quick.forEach{name->Action(name,primary=selected==name){onSelect(name)}}
        };if(all.size>5)Action("更多"){more=true}
    }
    if(more)Dialog(onDismissRequest={more=false}){Panel{
        var query by rememberSaveable{mutableStateOf("")};Cap("选择作品分组");Field("搜索分组名",query){query=it}
        val filtered=remember(all,query){all.filter{GroupPicker.matches(it,query)}};if(filtered.isEmpty())Hint("没有匹配的分组")
        val colors=MiuixTheme.colorScheme;val scroll=key(query){rememberLazyListState()}
        LazyColumn(Modifier.fillMaxWidth().weight(1f,fill=false).heightIn(max=360.dp),state=scroll,verticalArrangement=Arrangement.spacedBy(4.dp)){items(filtered,key={it}){name->val active=selected==name
            Text(name,Modifier.fillMaxWidth().background(if(active)colors.primary else colors.secondaryContainer,RoundedCornerShape(12.dp)).selectable(selected=active,role=Role.RadioButton){onSelect(name);more=false}.padding(14.dp),color=if(active)colors.onPrimary else colors.onBackground)
        }};Action("关闭"){more=false}
    }}
}