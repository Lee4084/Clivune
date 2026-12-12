package com.example.clivune.reminders

import android.Manifest
import android.app.*
import android.content.*
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.clivune.MainActivity
import com.example.clivune.R
import com.example.clivune.core.*
import com.example.clivune.data.JournalRepository
import kotlinx.coroutines.*

object WatchReminders {
    const val CHANNEL="watchlist_reminders"
    fun channel(context:Context) {
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL,context.getString(R.string.wl_channel),NotificationManager.IMPORTANCE_DEFAULT).apply{
                description=context.getString(R.string.wl_channel_description);lockscreenVisibility=Notification.VISIBILITY_PRIVATE
            })
    }
    fun enabled(context:Context):Boolean {
        channel(context)
        return (Build.VERSION.SDK_INT<33 || ContextCompat.checkSelfPermission(context,Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled() && context.getSystemService(NotificationManager::class.java).getNotificationChannel(CHANNEL).importance!=NotificationManager.IMPORTANCE_NONE
    }
    private fun alarmIntent(context:Context,id:String,time:Long,demo:Boolean):PendingIntent=PendingIntent.getBroadcast(context,0,
        Intent(context,WatchReminderReceiver::class.java).setData(Uri.parse("clivune://reminder/$demo/$id"))
            .putExtra("filmId",id).putExtra("scheduled",time).putExtra("demo",demo),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    fun cancel(context:Context,id:String,demo:Boolean) {
        context.getSystemService(AlarmManager::class.java).cancel(alarmIntent(context,id,0,demo))
        NotificationManagerCompat.from(context).cancel("$demo:$id",1)
    }
    fun sync(context:Context,previous:Watchlist,next:Watchlist,demo:Boolean) {
        previous.entries.filter{p->next.entries.none{it.film.id==p.film.id && it.reminderAt==p.reminderAt && it.notifiedAt==p.notifiedAt}}.forEach{cancel(context,it.film.id,demo)}
        for(plan in next.entries) {
            val time=plan.reminderAt?:continue
            if(plan.notifiedAt==null)context.getSystemService(AlarmManager::class.java).setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,maxOf(time,System.currentTimeMillis()+1000),alarmIntent(context,plan.film.id,time,demo))
        }
    }
    /** Exact stored timestamp and delivery flag prevent stale/duplicate notifications. */
    suspend fun deliver(context:Context,id:String,scheduled:Long,demo:Boolean):Boolean=withContext(Dispatchers.IO) {
        if(!enabled(context))return@withContext false
        JournalRepository(context,demo).use{repository->
        var due:WatchPlan?=null
        repository.updateWatchlist{list->
            due=list.entries.find{it.film.id==id && it.isDue(System.currentTimeMillis(),scheduled)}
            list.copy(entries=list.entries.map{if(it==due)it.copy(notifiedAt=System.currentTimeMillis())else it})
        }
        val plan=due?:return@withContext false
        if(repository.watchlist().entries.none{it.film.id==id && it.reminderAt==scheduled})return@withContext false
        val open=Intent(context,MainActivity::class.java).setData(Uri.parse("clivune://watchlist/$demo/$id"))
            .putExtra("watchFilm",id).putExtra("demo",demo).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pending=PendingIntent.getActivity(context,0,open,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val public=NotificationCompat.Builder(context,CHANNEL).setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Clivune").setContentText(context.getString(R.string.wl_notification_private)).build()
        val notification=NotificationCompat.Builder(context,CHANNEL).setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.wl_notification_title)).setContentText(plan.film.title)
            .setContentIntent(pending).setAutoCancel(true).setVisibility(NotificationCompat.VISIBILITY_PRIVATE).setPublicVersion(public)
            .setCategory(NotificationCompat.CATEGORY_REMINDER).build()
        fun rollback():Boolean {repository.updateWatchlist{list->list.copy(entries=list.entries.map{if(it.film.id==id && it.reminderAt==scheduled)it.copy(notifiedAt=null)else it})};return false}
        try { NotificationManagerCompat.from(context).notify("$demo:$id",1,notification);true }
        catch(e:SecurityException){rollback()}
        catch(e:RuntimeException){rollback()}
        }
    }
}

class WatchReminderReceiver:BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        val result=goAsync()
        CoroutineScope(SupervisorJob()+Dispatchers.IO).launch {
            try {
                if(intent.action in listOf(Intent.ACTION_BOOT_COMPLETED,Intent.ACTION_MY_PACKAGE_REPLACED,Intent.ACTION_TIME_CHANGED)) {
                    JournalRepository(context,false).use{repo->WatchReminders.sync(context,Watchlist(),repo.watchlist(),false)}
                }else{
                    val id=intent.getStringExtra("filmId")?:return@launch
                    val demo=com.example.clivune.BuildConfig.DEBUG && intent.getBooleanExtra("demo",false)
                    WatchReminders.deliver(context,id,intent.getLongExtra("scheduled",0),demo)
                }
            }catch(_:Exception){/* Stored plans remain visible; app resume reconciles scheduling. */}
            finally{result.finish()}
        }
    }
}
