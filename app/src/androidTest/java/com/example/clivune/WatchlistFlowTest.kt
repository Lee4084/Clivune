package com.example.clivune

import android.content.Intent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.clivune.core.*
import com.example.clivune.data.JournalRepository
import com.example.clivune.reminders.WatchReminders
import kotlinx.coroutines.*
import org.junit.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WatchlistFlowTest {
    @get:Rule val compose=createEmptyComposeRule()
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private fun seed(plans:Watchlist=Watchlist(),journal:Journal=Journal())=runBlocking {
        withContext(Dispatchers.IO){JournalRepository(context,true).use{repo->
            WatchReminders.sync(context,repo.watchlist(),Watchlist(),true)
            val prefs=Preferences(onboarding=true,appearance="Dark")
            repo.commit(journal,prefs,true,plans);repo.savePreferences(prefs)
        }}
    }
    @After fun cleanPlans():Unit=runBlocking{withContext(Dispatchers.IO){JournalRepository(context,true).use{repo->WatchReminders.sync(context,repo.watchlist(),Watchlist(),true);repo.updateWatchlist{Watchlist()}}}}
    private fun launch()=ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java).putExtra("demo",true).putExtra("page","P15"))
    @Test fun addFromSearchRecreateThenLogUnknownDate() {
        seed()
        launch().use{scenario->
            compose.waitUntil(10000){compose.onAllNodesWithText("Something to look forward to.").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithText("Find a film").performClick()
            compose.onNodeWithContentDescription("Search by film title").performTextInput("Quiet Orbit")
            compose.waitUntil(10000){compose.onAllNodesWithText("2024").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithText("2024").performClick()
            compose.onNodeWithText("Add to watchlist").performScrollTo().performClick()
            compose.waitUntil(10000){compose.onAllNodesWithText("Saved for later").fetchSemanticsNodes().isNotEmpty()}
            runBlocking{withContext(Dispatchers.IO){JournalRepository(context,true).use{Assert.assertTrue(it.load().viewings.isEmpty());Assert.assertEquals(1,it.watchlist().entries.size)}}}
            scenario.recreate()
            compose.waitUntil(10000){compose.onAllNodesWithText("Saved for later").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithText("Log viewing").performClick()
            compose.onNodeWithText("I don't remember the date").performClick()
            compose.onNodeWithText("Save viewing").performClick()
            compose.waitUntil(10000){compose.onAllNodesWithText("Viewing saved").fetchSemanticsNodes().isNotEmpty()}
            runBlocking{withContext(Dispatchers.IO){JournalRepository(context,true).use{Assert.assertTrue(it.watchlist().entries.isEmpty());Assert.assertNull(it.load().viewings.single().date)}}}
        }
    }
    @Test fun removeReminderAndPlanKeepExistingViewingHistory() {
        val film=DemoData.films.first()
        seed(Watchlist().add(film).setReminder(film.id,System.currentTimeMillis()+86400000),DemoData.journal())
        launch().use{
            compose.waitUntil(10000){compose.onAllNodesWithText("Change reminder").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithText("Change reminder").performScrollTo().performClick()
            compose.onNodeWithText("Remove reminder").performScrollTo().performClick()
            compose.waitUntil(10000){compose.onAllNodesWithText("Reminder removed. The film stays in your watchlist.").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithText("Remove from watchlist").performScrollTo().performClick()
            compose.onNodeWithText("Remove this film?").assertExists()
            compose.onAllNodesWithText("Remove from watchlist").onLast().performClick()
            compose.waitUntil(10000){compose.onAllNodesWithText("Something to look forward to.").fetchSemanticsNodes().isNotEmpty()}
            runBlocking{withContext(Dispatchers.IO){JournalRepository(context,true).use{Assert.assertEquals(7,it.load().viewings.size);Assert.assertTrue(it.watchlist().entries.isEmpty())}}}
        }
    }
    @Test fun openingAndCancellingReminderDoesNotSaveAPlanTime() {
        val film=DemoData.films.first();seed(Watchlist().add(film))
        launch().use{
            compose.waitUntil(10000){compose.onAllNodesWithText("Set reminder").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithText("Set reminder").performScrollTo().performClick()
            compose.onNodeWithText("Set reminder").performScrollTo().performClick()
            compose.onNodeWithText("Save reminder").assertExists()
            compose.onNodeWithText("Cancel").performScrollTo().performClick()
            runBlocking{withContext(Dispatchers.IO){JournalRepository(context,true).use{Assert.assertNull(it.watchlist().entries.single().reminderAt)}}}
        }
    }
}
