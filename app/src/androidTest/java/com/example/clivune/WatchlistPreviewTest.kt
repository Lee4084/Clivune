package com.example.clivune

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.clivune.core.*
import com.example.clivune.data.JournalRepository
import com.example.clivune.reminders.WatchReminders
import kotlinx.coroutines.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.*

/** Screenshot fixture only. All writes are restricted to design-demo.db. */
@RunWith(AndroidJUnit4::class)
class WatchlistPreviewTest {
    @Test fun prepareOrClearIsolatedPreview():Unit=runBlocking {
        val args=InstrumentationRegistry.getArguments()
        assumeTrue(args.getString("watchlistPreview")=="true")
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        withContext(Dispatchers.IO){
            JournalRepository(context,false).use{repo->
                val j=repo.load()
                android.util.Log.i("ClivunePreview","Normal journal read only: ${j.films.size} films / ${j.viewings.size} viewings; ${repo.watchlist().entries.size} watchlist films")
            }
            JournalRepository(context,true).use{repo->
                val old=repo.watchlist()
                WatchReminders.sync(context,old,Watchlist(),true)
                if(args.getString("clearPreview")=="true"){repo.updateWatchlist{Watchlist()};return@use}
                val tomorrow=LocalDate.now().plusDays(1).atTime(20,0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val plans=Watchlist().add(DemoData.films[0]).add(DemoData.films[1]).add(DemoData.films[2]).setReminder(DemoData.films[0].id,tomorrow)
                val prefs=Preferences(appearance="Dark",onboarding=true)
                repo.commit(DemoData.journal(),prefs,true,plans);repo.savePreferences(prefs)
            }
        }
    }
}
