package studio.muyu.sub
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import top.yukonga.miuix.kmp.basic.Text
internal val LocalUpdates=staticCompositionLocalOf<UpdateModel>{error("update state missing")}
@Composable internal fun UpdatePanel(){val m=LocalUpdates.current;val c=LocalContext.current;var permission by remember{mutableStateOf(UpdateJobs.allowed(c))};val ask=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){permission=it}
 Panel{Cap("05   /   软件更新");Text("幕语 ${BuildConfig.VERSION_NAME}");if(!m.backgroundAvailable)Hint("系统未允许注册后台检查。打开软件和手动检查更新仍可使用。");Hint("从 GitHub 检查正式版，不发送字幕或 API Key。后台约每 6 小时检查，送达时间由系统决定。");Action(if(m.checking)"检查中…" else "检查更新",!m.checking,true){m.check(true)};if(m.message.isNotEmpty())Hint(m.message);if(Build.VERSION.SDK_INT>=33&&!permission)Action("允许后台更新通知"){ask.launch(Manifest.permission.POST_NOTIFICATIONS)}}}
@Composable internal fun UpdatePrompt(m:UpdateModel){val r=m.release?:return;val c=LocalContext.current;var err by remember(r){mutableStateOf("")};Dialog(onDismissRequest={m.dismiss()}){Column(Modifier.verticalScroll(rememberScrollState())){Panel{Cap("发现新版本");Text("幕语 ${r.tag}  ·  ${ReleaseFeed.size(r.bytes)}");Hint("当前版本 ${BuildConfig.VERSION_NAME}");Cap("更新内容");Text(r.notes);if(err.isNotBlank())Hint(err);Action("下载更新",primary=true){try{c.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(r.url)));m.dismiss()}catch(_:Exception){err="没有可打开下载链接的浏览器"}};Action("七天内不提醒"){m.dismiss(true)};Action("取消更新"){m.dismiss()}}}}}
