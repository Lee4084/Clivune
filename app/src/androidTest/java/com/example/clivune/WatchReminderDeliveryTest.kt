package com.example.clivune

import android.app.NotificationManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.clivune.core.*
import com.example.clivune.data.JournalRepository
import com.example.clivune.reminders.WatchReminders
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WatchReminderDeliveryTest {
    @Test fun realSystemAlarmPostsOnceAndRemovalCancelsNotification():Unit=runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("liveReminder")=="true")
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        assertTrue("Grant notifications using Android's permission dialog first",WatchReminders.enabled(context))
        val film=DemoData.films.first()
        withContext(Dispatchers.IO){JournalRepository(context,true).use{repo->
            val original=repo.watchlist()
            val at=System.currentTimeMillis()+5000
            val plans=Watchlist().add(film).setReminder(film.id,at)
            try {
                repo.updateWatchlist{plans};WatchReminders.sync(context,original,plans,true)
                val manager=context.getSystemService(NotificationManager::class.java)
                withTimeout(75000){while(manager.activeNotifications.none{it.tag=="true:${film.id}"})delay(500)}
                assertNotNull(repo.watchlist().entries.single().notifiedAt)
                assertFalse(WatchReminders.deliver(context,film.id,at,true))
                val notification=manager.activeNotifications.single{it.tag=="true:${film.id}"}.notification
                assertEquals(film.title,notification.extras.getString("android.text"))
                assertNotNull(notification.contentIntent)
                val instrumentation=InstrumentationRegistry.getInstrumentation()
                if(InstrumentationRegistry.getArguments().getString("reminderScreenshot")=="true") {
                    instrumentation.uiAutomation.executeShellCommand("cmd statusbar expand-notifications").close()
                    delay(1000)
                    val image=instrumentation.uiAutomation.takeScreenshot()
                    java.io.File(context.cacheDir,"watchlist-notification.png").outputStream().use{image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)}
                    image.recycle()
                    instrumentation.uiAutomation.executeShellCommand("cmd statusbar collapse").close()
                }
                val monitor=instrumentation.addMonitor(MainActivity::class.java.name,null,false)
                try {
                    notification.contentIntent.send()
                    val activity=instrumentation.waitForMonitorWithTimeout(monitor,6000)
                    assertNotNull("Notification opens the app",activity)
                    assertEquals(film.id,activity!!.intent.getStringExtra("watchFilm"))
                    assertTrue(activity.intent.getBooleanExtra("demo",false))
                    instrumentation.runOnMainSync{activity.finish()}
                }finally{instrumentation.removeMonitor(monitor)}
                WatchReminders.sync(context,repo.watchlist(),Watchlist(),true)
                withTimeout(5000){while(manager.activeNotifications.any{it.tag=="true:${film.id}"})delay(100)}
                android.util.Log.i("ClivuneReminder","Real AlarmManager broadcast delivered one notification; duplicate suppressed; notification tap opened correct film; removal cancelled it")
            }finally{WatchReminders.sync(context,plans,Watchlist(),true);repo.updateWatchlist{original}}
        }}
    }
}
