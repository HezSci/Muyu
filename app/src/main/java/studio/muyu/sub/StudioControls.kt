package studio.muyu.sub
import androidx.compose.runtime.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.*
import androidx.compose.foundation.selection.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.unit.*
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable internal fun DeskTabs(page:Int,enabled:Boolean,position:()->Float,select:(Int)->Unit){
 val c=MiuixTheme.colorScheme
 BoxWithConstraints(Modifier.fillMaxWidth().selectableGroup()){
    val width=maxWidth/3
    Row(Modifier.fillMaxWidth()){listOf("翻译台","作品手帐","设置").forEachIndexed{i,label->
        val src=remember{MutableInteractionSource()};val pressed by src.collectIsPressedAsState();val focused by src.collectIsFocusedAsState()
        Box(Modifier.weight(1f).heightIn(min=48.dp).selectable(selected=page==i,enabled=enabled,role=Role.Tab,interactionSource=src,indication=null){select(i)},contentAlignment=Alignment.Center){Text(label,color=if(pressed||focused||page==i)c.primary else c.onSurfaceVariantSummary,fontSize=15.sp,fontWeight=if(page==i)FontWeight.Bold else FontWeight.Medium)}
    }}
    Box(Modifier.align(Alignment.BottomStart).offset { IntOffset((width*position()).roundToPx(),0) }.width(width),contentAlignment=Alignment.Center){Spacer(Modifier.size(25.dp,3.dp).background(c.primary,RoundedCornerShape(2.dp)))}
 }
}
@Composable internal fun Action(t:String,enabled:Boolean=true,primary:Boolean=false,onClick:()->Unit){
 val src=remember{MutableInteractionSource()};val pressed by src.collectIsPressedAsState();val focused by src.collectIsFocusedAsState();val c=MiuixTheme.colorScheme
 val shape=RoundedCornerShape(13.dp);val bg=if(primary)c.primary else c.secondaryContainer;val ink=if(primary)c.onPrimary else c.onBackground
 Box(Modifier.heightIn(min=48.dp).clickable(enabled=enabled,role=Role.Button,interactionSource=src,indication=null,onClick=onClick),contentAlignment=Alignment.Center){Box(Modifier.background(if(enabled)androidx.compose.ui.graphics.lerp(bg,ink,if(pressed).09f else 0f) else c.secondaryContainer,shape).then(if(focused)Modifier.border(1.dp,ink,shape) else Modifier).padding(horizontal=13.dp,vertical=6.dp)){Text(t,fontSize=14.sp,fontWeight=FontWeight.Medium,color=if(enabled)ink else c.onSurfaceVariantSummary)}}
}

@Composable internal fun Cap(t:String){Text(t,color=MiuixTheme.colorScheme.primary,fontSize=12.sp,fontWeight=FontWeight.Bold,letterSpacing=1.sp)}
@Composable internal fun Hint(t:String){Text(t,fontSize=13.sp,color=MiuixTheme.colorScheme.onSurfaceVariantSummary)}
@Composable internal fun Panel(body:@Composable ColumnScope.()->Unit){Card(modifier=Modifier.fillMaxWidth(),insideMargin=PaddingValues(16.dp)){Column(verticalArrangement=Arrangement.spacedBy(8.dp),content=body)}}
@Composable internal fun Field(title:String,value:String,secret:Boolean=false,multi:Boolean=false,number:Boolean=false,set:(String)->Unit){TextField(value=value,onValueChange=set,label=title,modifier=Modifier.fillMaxWidth(),singleLine=!multi,maxLines=if(multi)6 else 1,visualTransformation=if(secret)PasswordVisualTransformation() else VisualTransformation.None,keyboardOptions=KeyboardOptions(keyboardType=when{secret->KeyboardType.Password;number->KeyboardType.Number;else->KeyboardType.Text}))}
