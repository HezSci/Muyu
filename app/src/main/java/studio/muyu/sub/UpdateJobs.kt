package studio.muyu.sub

import android.app.*
import android.app.job.*
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import android.Manifest
import androidx.lifecycle.viewModelScope
import androidx.compose.runtime.*
import kotlinx.coroutines.*

internal object UpdateJobs {
    const val id=7101;const val action="studio.muyu.sub.CHECK_UPDATE";const val channel="app-updates"
    fun prefs(c:Context)=c.getSharedPreferences("release-notices",0)
    fun allowed(c:Context)=Build.VERSION.SDK_INT<33||c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED
    fun schedule(c:Context):Boolean = optionalBackgroundJob {
        val scheduler=c.getSystemService(JobScheduler::class.java) ?: return@optionalBackgroundJob false
        scheduler.getPendingJob(id)!=null || scheduler.schedule(JobInfo.Builder(id,ComponentName(c,ReleaseJob::class.java)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(6*3600000L).build())==JobScheduler.RESULT_SUCCESS
    }
    fun canNotify(c:Context):Boolean {
        val nm=c.getSystemService(NotificationManager::class.java)?:return false
        return allowed(c)&&nm.areNotificationsEnabled()&&nm.getNotificationChannel(channel)?.importance!=NotificationManager.IMPORTANCE_NONE
    }
    fun notify(c:Context,r:AppRelease){val nm=c.getSystemService(NotificationManager::class.java)?:return;if(!allowed(c)||!nm.areNotificationsEnabled())return;nm.createNotificationChannel(NotificationChannel(channel,"幕语版本更新",NotificationManager.IMPORTANCE_DEFAULT));if(nm.getNotificationChannel(channel)?.importance==NotificationManager.IMPORTANCE_NONE)return
        val tap=PendingIntent.getActivity(c,id,Intent(c,MainActivity::class.java).setAction(action).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        nm.notify(id,Notification.Builder(c,channel).setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle("幕语 ${r.tag} 可更新").setContentText("${ReleaseFeed.size(r.bytes)} · 点此查看更新内容").setContentIntent(tap).setAutoCancel(true).build());prefs(c).edit().putString("notified",r.tag).apply()}
}
class ReleaseJob:JobService(){private var task:Job?=null
    override fun onStartJob(p:JobParameters):Boolean{task=CoroutineScope(Dispatchers.Main).launch{try{val pref=UpdateJobs.prefs(this@ReleaseJob);if(UpdateJobs.canNotify(this@ReleaseJob)&&!ReleaseFeed.muted(pref.getLong("until",0),System.currentTimeMillis(),false)){val r=withContext(Dispatchers.IO){ReleaseFeed.load(BuildConfig.VERSION_NAME)};if(r!=null&&r.tag!=pref.getString("notified",null)&&!ReleaseFeed.muted(pref.getLong("until",0),System.currentTimeMillis(),false))UpdateJobs.notify(this@ReleaseJob,r)}}catch(e:CancellationException){throw e}catch(_:Exception){};jobFinished(p,false)};return true}
    override fun onStopJob(p:JobParameters):Boolean{task?.cancel();return false}
}
internal class UpdateModel(val app:Application):androidx.lifecycle.AndroidViewModel(app){
    var release by mutableStateOf<AppRelease?>(null);private set
    var checking by mutableStateOf(false);private set
    var message by mutableStateOf("");private set
    private var last=0L;private val prefs=UpdateJobs.prefs(app)
    val backgroundAvailable=UpdateJobs.schedule(app)
    fun check(manual:Boolean){val now=System.currentTimeMillis();if(checking||ReleaseFeed.muted(prefs.getLong("until",0),now,manual)||(!manual&&now-last in 0 until 1800000L))return;last=now;checking=true;message="正在检查 GitHub…";viewModelScope.launch{try{val found=withContext(Dispatchers.IO){ReleaseFeed.load(BuildConfig.VERSION_NAME)};release=found;message=if(found==null)"当前已是最新正式版。" else "发现 ${found.tag}"}catch(e:Exception){message="检查失败：${e.localizedMessage}"}finally{checking=false}}}
    fun dismiss(week:Boolean=false){if(week)prefs.edit().putLong("until",System.currentTimeMillis()+ReleaseFeed.week).remove("notified").apply();app.getSystemService(NotificationManager::class.java)?.cancel(UpdateJobs.id);release=null}
}