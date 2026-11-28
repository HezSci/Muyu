package studio.muyu.sub

import kotlinx.coroutines.*
import androidx.compose.ui.window.Dialog
import androidx.compose.animation.core.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.pager.*
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.ViewModelProvider
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.*
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.theme.*

class MainActivity:ComponentActivity(){
    private val updates by lazy { ViewModelProvider(this)[UpdateModel::class.java] }
    override fun onResume(){super.onResume();val tapped=intent.action==UpdateJobs.action;if(tapped)intent.action=null;updates.check(tapped)}
    override fun onNewIntent(value:android.content.Intent){super.onNewIntent(value);setIntent(value);if(value.action==UpdateJobs.action){value.action=null;updates.check(true)}}
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);enableEdgeToEdge();val vm=ViewModelProvider(this)[Desk::class.java];setContent {
        MiuixTheme(colors=if(isSystemInDarkTheme()) darkColorScheme(primary=Color(0xFFC7A8FA)) else lightColorScheme(primary=Color(0xFF7853A4),background=Color(0xFFF6F2FA))) { CompositionLocalProvider(LocalUpdates provides updates){Workspace(vm);UpdatePrompt(updates)} }
    }}
}
// Shared Miuix controls live in StudioControls.kt.
@Composable private fun Workspace(vm:Desk){
    val pager=rememberPagerState{3};val page=pager.currentPage;val scope=rememberCoroutineScope()
    fun go(i:Int){if(pager.settledPage!=i || pager.isScrollInProgress)scope.launch{pager.animateScrollToPage(i,animationSpec=tween(if(kotlin.math.abs(i-page)>1)330 else 245,easing=FastOutSlowInEasing))}}
    var saving by remember{mutableStateOf(false)};var draft by remember(vm.options){mutableStateOf(vm.options)}
    var focus by rememberSaveable { mutableStateOf(false) }
    var tools by rememberSaveable { mutableStateOf(false) };var review by rememberSaveable { mutableStateOf(false) }
    var bilingual by rememberSaveable { mutableStateOf(false) }
    val open=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){it?.let(vm::open)}
    val create=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")){it?.let{uri->vm.export(uri,bilingual)}}
    val d=vm.doc; val immersive=focus && d!=null && page==0;val c=MiuixTheme.colorScheme
    val reader=key(d){rememberLazyListState()}
    BackHandler(page!=0 || immersive){if(immersive)focus=false else if(!saving)go(0)}
    Column(Modifier.fillMaxSize().background(c.background).safeDrawingPadding().imePadding().padding(horizontal=12.dp)){
        if(!immersive) DeskTabs(page,!vm.busy&&!saving,{pager.currentPage+pager.currentPageOffsetFraction}){go(it)}
        HorizontalPager(pager,modifier=Modifier.fillMaxSize(),beyondViewportPageCount=1,userScrollEnabled=!immersive&&!vm.busy&&!saving,verticalAlignment=Alignment.Top){index->Column(Modifier.fillMaxSize()){when(index){
            1->LibraryScreen(vm.book,page==1)
            2->if(vm.keyReady)Preferences(vm,page==2,draft,{draft=it},saving,{saving=it},scope){go(0)} else Hint("正在读取本机设置…")
            else->if(d==null){Column(Modifier.verticalScroll(rememberScrollState()).padding(top=12.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                Sky();Panel{Cap("幕语   /   星见坂字幕部");Text("打开这一集的台本",fontSize=24.sp,fontWeight=FontWeight.Bold);Hint(vm.status);Action("选择字幕文件",!vm.busy,true){open.launch(arrayOf("*/*"))}};Hint("导入只在本机解析。点击开始翻译才会发送对白；译文另存，不覆盖原文件。")
            }}else{
                var editId by remember(d){mutableIntStateOf(0)}
                val done=vm.result.size;val total=d.cues.size;val complete=done==total
                Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f).padding(top=4.dp,bottom=4.dp,end=6.dp)){
                    Text(vm.name,maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis,fontSize=16.sp,fontWeight=FontWeight.Bold)
                    if(immersive)ReaderPosition(reader,total) else Text( "$done/$total 已译  ·  ${vm.status}",maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis,color=c.onSurfaceVariantSummary,fontSize=12.sp)
                };Action(if(immersive)"退出专注" else "专注"){focus=!immersive}}
                if(!immersive){Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    if(!complete)Action(if(vm.translating)"暂停" else if(done==0)"开始翻译" else "继续翻译",vm.translating||!vm.busy,true){if(vm.translating)vm.pause() else vm.start()}
                    else Action("另存字幕",!vm.busy,true){tools=true}
                    Action("文件与工具"){tools=true}
                }}
                val fraction by animateFloatAsState(done.toFloat()/total.coerceAtLeast(1),tween(220),label="progress")
                Box(Modifier.fillMaxWidth().padding(vertical=4.dp).height(2.dp).background(c.secondaryContainer)){if(fraction>0)Spacer(Modifier.fillMaxWidth(fraction.coerceIn(0f,1f)).fillMaxHeight().background(c.primary))}
                LazyColumn(Modifier.fillMaxWidth().weight(1f).readingRail(reader,c.primary),state=reader){items(d.cues,key={it.id}){cue->CueRow(cue.id,cue.start,cue.end,cue.text,vm.result[cue.id],!vm.busy){editId=cue.id}}}
                if(tools)Dialog(onDismissRequest={tools=false}){Column(Modifier.verticalScroll(rememberScrollState())){Panel{
                    Cap("时间轴   /   文件与工具");Text(vm.name,fontSize=18.sp,fontWeight=FontWeight.Bold);Hint("${d.format.uppercase()} · $done / $total 已译 · ${vm.options.language}");Hint(vm.status);Hint("作品：${vm.book.active.ifEmpty{"未选分组"}}　·　每批 ${vm.options.batch} 条　·　历史预算 ${vm.options.budget} token");if(vm.metrics.isNotEmpty())Hint(vm.metrics)
                    if(complete){Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(6.dp)){listOf(false,true).forEach{dual->Action(if(dual)"另存双语" else "另存译文",!vm.busy,!dual){bilingual=dual;tools=false;create.launch(vm.name.substringBeforeLast('.',vm.name)+(if(dual)".bilingual." else ".translated.")+d.format)}}};Hint("选中的作品词表会沿用。手动识别会另发本集原译文，可能计费。");Action(if(vm.extracting)"停止识别" else if(vm.scanned)"重新识别术语对照" else "识别术语对照",!vm.busy||vm.extracting){if(vm.extracting)vm.pause() else vm.scan()};if(vm.candidates.isNotEmpty())Action("核对并保存 (${vm.candidates.size})",!vm.busy){tools=false;review=true}}
                    Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){Action("换文件",!vm.busy){tools=false;open.launch(arrayOf("*/*"))};Action("返回台本"){tools=false}}
                }}}
                if(editId!=0)d.cues.getOrNull(editId-1)?.let{cue->vm.result[cue.id]?.let{old->key(d,cue.id){ProofDialog(cue,old,vm.busy,{editId=0}){value,doneEdit->vm.correct(d,cue.id,old,value,doneEdit)}}}}
                if(review)Review(vm){review=false}
            }
        }}}
    }
}
@Composable private fun ReaderPosition(reader:LazyListState,total:Int){Text("校阅   /   ${reader.firstVisibleItemIndex+1} · $total",fontSize=12.sp,color=MiuixTheme.colorScheme.onSurfaceVariantSummary)}
@Composable private fun CueRow(id:Int,start:String,end:String,source:String,target:String?,enabled:Boolean,onEdit:()->Unit){
    val c=MiuixTheme.colorScheme
    Column(Modifier.fillMaxWidth().background(c.surface).padding(horizontal=12.dp,vertical=7.dp)){
        Row(verticalAlignment=Alignment.CenterVertically){Text(id.toString().padStart(2,'0'),color=c.primary,fontWeight=FontWeight.Bold,fontSize=12.sp);Spacer(Modifier.width(10.dp));Text("$start  –  $end",color=c.onSurfaceVariantSummary,fontSize=12.sp);if(target!=null){Spacer(Modifier.weight(1f));Text("校对",color=c.primary,fontSize=12.sp,modifier=Modifier.clickable(enabled=enabled,onClick=onEdit).padding(horizontal=6.dp))}}
        SelectionContainer{Text(source,color=if(target==null)c.onBackground else c.onSurfaceVariantSummary,fontSize=16.sp,lineHeight=22.sp)}
        if(target!=null)Text(target,Modifier.fillMaxWidth().clickable(enabled=enabled,onClickLabel="校对译文",onClick=onEdit),color=c.onBackground,fontWeight=FontWeight.Medium,fontSize=17.sp,lineHeight=23.sp)
    };Spacer(Modifier.fillMaxWidth().height(1.dp).background(c.secondaryContainer))
}

@Composable private fun ProofDialog(cue:Subtitles.Cue,old:String,busy:Boolean,close:()->Unit,save:(String,(String?)->Unit)->Unit){
    var draft by rememberSaveable{mutableStateOf(old)};var msg by remember{mutableStateOf("")}
    Dialog(onDismissRequest={if(!busy)close()}){Column(Modifier.verticalScroll(rememberScrollState())){Panel{
        Cap("台本校对   /   #${cue.id}");Hint("${cue.start}  →  ${cue.end}");SelectionContainer{Text(cue.text)};Field("译文",draft,multi=true){if(!busy)draft=it};Hint("只改本地译文。已另存的文件和已识别的术语候选不会随之改变。");if(msg.isNotEmpty())Hint(msg)
        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Action("取消",!busy){close()};Action(if(busy)"保存中…" else "保存校对",!busy&&draft.isNotBlank(),true){save(draft){if(it==null)close() else msg=it}}}
    }}}
}
// End workspace
@Composable private fun Preferences(vm:Desk,active:Boolean,o:Options,update:(Options)->Unit,saving:Boolean,setSaving:(Boolean)->Unit,scope:CoroutineScope,back:()->Unit){
    var error by remember {mutableStateOf("")}
    LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(bottom=18.dp)){
        item(key="connection"){if(vm.keyWarning.isNotEmpty())Hint(vm.keyWarning);Connection(o,active,update)}
        item(key="instructions"){Panel { Cap("02   /   翻译要求");Field("目标语言",o.language){update(o.copy(language=it))};Field("提示词",o.prompt,multi=true){update(o.copy(prompt=it))};Field("固定上下文 · 剧情、术语、人名称谓",o.note,multi=true){update(o.copy(note=it))};Text("思考程度",fontWeight=FontWeight.SemiBold);Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(5.dp)){listOf("default" to "默认","low" to "低","medium" to "中","high" to "高").forEach { (v,t)->Action(t,primary=o.effort==v){update(o.copy(effort=v))} }};Hint("默认不发送 reasoning_effort；低、中、高仅对支持该参数的模型有效。") }}
        item(key="budget"){Panel {Cap("03   /   分批与上下文");Field("每次发送条数 · 1–100",o.batch,number=true){update(o.copy(batch=it))};Field("历史上下文预算 · token",o.budget,number=true){update(o.copy(budget=it))};Hint("0 关闭；最多 32768 token。只限参考区，不含固定提示词、作品术语和本批正文。第三方模型按所选词表估算。")
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(4.dp)){listOf("auto","cl100k_base","o200k_base").forEach{v->Action(if(v=="auto")"自动估算" else v,primary=o.encoding==v){update(o.copy(encoding=v))}}};Hint("这是本地计算历史 token 的词表，不是模型白名单。兼容接口可能采用不同分词规则，缓存命中以服务端报告为准。")}}

        item(key="updates"){UpdatePanel()}
        item(key="storage"){CachePanel(vm)}
        if(error.isNotEmpty())item{Text(error,color=MiuixTheme.colorScheme.primary)}
        item(key="save"){Action(if(saving)"保存中…" else if(vm.busy)"任务进行中" else "保存设置",!saving&&!vm.busy&&vm.keyReady,true){setSaving(true);scope.launch{try{vm.save(o);back()}catch(e:Exception){error=e.message?:"保存失败"}finally{setSaving(false)}}}}
    }
}
@Composable private fun Connection(o:Options,active:Boolean,update:(Options)->Unit){
    var ids by remember(o.base,o.key){mutableStateOf(emptyList<String>())};var choose by remember{mutableStateOf(false)};var msg by remember(o.base,o.key,o.model,o.effort){mutableStateOf("")};var running by remember{mutableStateOf(false)};val scope=rememberCoroutineScope();val latest by rememberUpdatedState(o)
    var visible by remember(active){mutableStateOf(false)}
    Panel {Cap("01   /   模型连接");Field("HTTPS 接口地址",o.base){update(o.copy(base=it))};Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(6.dp)){Box(Modifier.weight(1f)){TextField(value=o.key,onValueChange={update(o.copy(key=it))},label="API Key",singleLine=true,modifier=Modifier.fillMaxWidth(),visualTransformation=if(visible)VisualTransformation.None else PasswordVisualTransformation(),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password))};Action(if(visible)"隐藏" else "显示"){visible=!visible}};Hint("保存设置后在本机加密记住。清空并保存可移除。");Text("当前模型：${o.model}");Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){Action("拉取模型",!running){running=true;msg="正在获取列表…";scope.launch{try{val list=Translator.models(o);if(latest.base==o.base&&latest.key==o.key){ids=list;choose=true;msg="已获取 ${list.size} 个模型"}}catch(e:Exception){msg="获取失败：${e.message}"}finally{running=false}}};Action("测试连接",!running){running=true;msg="正在测试日译中…";scope.launch{try{val reply=Translator.probe(o);if(latest==o)msg="通过：こんにちは、世界！ → $reply"}catch(e:Exception){msg="测试失败：${e.message}"}finally{running=false}}}};if(ids.isNotEmpty())Action("从已拉取列表选择"){choose=true};Hint("测试会向当前模型发送一句日语，可能计费。某些兼容接口不提供模型列表，可手动指定。");Field("模型 ID · 手动备用",o.model){update(o.copy(model=it))};if(msg.isNotEmpty())Hint(msg)}
    if(choose){var query by remember{mutableStateOf("")};Dialog(onDismissRequest={choose=false}){Panel{Cap("模型目录");Field("筛选模型",query){query=it};LazyColumn(Modifier.heightIn(max=360.dp)){items(ids.filter{it.contains(query,true)},key={it}){id->Text(id,Modifier.fillMaxWidth().clickable{update(o.copy(model=id));choose=false}.padding(10.dp))}};Action("关闭"){choose=false}}}}
}
// Group selector is shared with the archive.
@Composable private fun Works(book:Book){var name by remember{mutableStateOf("")};var src by remember(book.active){mutableStateOf("")};var dst by remember(book.active){mutableStateOf("")};var msg by remember{mutableStateOf("")}
    LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)){item {Panel{Cap("作品手帐   /   SERIES");Hint("选择本次翻译使用的作品。该组术语按固定顺序放入每批提示词。");Groups(book,book.active,book::select,"不使用");Field("新作品分组",name){name=it};Action("创建并启用"){runCatching{require(name.trim() !in book.groups){"分组已存在"};book.store(name,emptyMap());book.select(name.trim());name="";msg="分组已创建"}.onFailure{msg=it.message.orEmpty()}}}}
    if(book.active.isNotEmpty())item{Panel{Cap("${book.active}   /   词条");Field("日文原词",src){src=it};Field("统一译名",dst){dst=it};Action("添加词条"){runCatching {val n=book.store(book.active,mapOf(src.trim() to dst.trim()));msg=if(n==0)"已保存" else "已有不同译名，未覆盖";src="";dst=""}.onFailure{msg=it.message.orEmpty()}}}};item{Hint(msg)};items(book.groups[book.active].orEmpty().toSortedMap().toList()){(s,t)->Panel{Text("$s   →   $t")}}}
}
@Composable private fun Review(vm:Desk,close:()->Unit){val book=vm.book;var dest by remember{mutableStateOf(book.active)};var name by remember{mutableStateOf("")};val choices=remember(vm.candidates){mutableStateMapOf<String,String>().apply{putAll(vm.candidates)}};val skip=remember{mutableStateMapOf<String,Boolean>()};var msg by remember{mutableStateOf("")};var saved by remember{mutableStateOf(false)}
    Dialog(onDismissRequest=close){Panel {Cap("本集候选   /   入册");if(!saved){Hint("点词条可取消选择；译名可修改。同原词已有不同译名时保留旧词。");Groups(book,dest,{dest=it},"＋ 新分组");if(dest.isEmpty())Field("新作品名",name){name=it};LazyColumn(Modifier.heightIn(max=260.dp)){items(choices.keys.sorted(),key={it}){s->Column{Action((if(skip[s]==true)"○ " else "✓ ")+s){skip[s]=skip[s]!=true};if(skip[s]!=true)Field("译名",choices[s].orEmpty()){choices[s]=it}}}};Action("保存到作品",primary=true){runCatching{val target=dest.ifEmpty{name.trim()};if(dest.isEmpty())require(target !in book.groups){"分组已存在，请直接选择"};val entries=choices.filterKeys{skip[it]!=true};require(entries.isNotEmpty()){"至少选择一个词条"};val n=book.store(target,entries);book.select(target);saved=true;msg="已保存到「$target」，保留旧译名 $n 项；下次翻译生效。"}.onFailure{msg=it.message.orEmpty()}}};Hint(msg);Action(if(saved)"完成" else "取消"){close()}}}
}
@Composable private fun Sky(){Box(Modifier.fillMaxWidth().height(82.dp).background(androidx.compose.ui.graphics.Brush.horizontalGradient(listOf(Color(0xFF494271),Color(0xFF826899),Color(0xFFB987A6))),RoundedCornerShape(16.dp)).padding(14.dp)){Canvas(Modifier.fillMaxSize()){val pts=listOf(.58f to .62f,.69f to .2f,.8f to .52f,.91f to .12f);val p=pts.map{androidx.compose.ui.geometry.Offset(it.first*size.width,it.second*size.height)};for(i in 1 until p.size)drawLine(Color.White.copy(alpha=.45f),p[i-1],p[i],2f);p.forEach{drawCircle(Color(0xFFFFE5C8),4f,it)}};Text("放課後の星図\nHOSHIMI CLUB  /  01",color=Color.White,fontSize=15.sp,fontWeight=FontWeight.SemiBold)}}