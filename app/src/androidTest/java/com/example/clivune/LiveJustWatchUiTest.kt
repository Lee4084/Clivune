package com.example.clivune

import android.content.Intent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.clivune.core.*
import com.example.clivune.data.JournalRepository
import com.example.clivune.reminders.WatchReminders
import kotlinx.coroutines.*
import org.junit.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LiveJustWatchUiTest {
    @get:Rule val compose=createEmptyComposeRule()
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    @Test fun searchPosterDetailsWatchlistAndViewingSurviveRecreation():Unit=runBlocking {
        Assume.assumeTrue(InstrumentationRegistry.getArguments().getString("liveJustWatchUi")=="true")
        val p=Preferences(appearance="Dark",onboarding=true)
        withContext(Dispatchers.IO){JournalRepository(context,true).use{repo->WatchReminders.sync(context,repo.watchlist(),Watchlist(),true);repo.commit(Journal(),p,true,Watchlist());repo.savePreferences(p)}}
        try {
            ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java).putExtra("demo",true).putExtra("siteTest",true).putExtra("page","P03")).use{scenario->
                compose.waitUntil(10000){compose.onAllNodesWithContentDescription("Search by film title").fetchSemanticsNodes().isNotEmpty()}
                compose.onNodeWithContentDescription("Release year · Optional").performTextInput("1997")
                compose.onNodeWithContentDescription("Search by film title").performTextInput("Titanic")
                compose.waitUntil(35000){compose.onAllNodesWithContentDescription("Titanic",useUnmergedTree=true).fetchSemanticsNodes().isNotEmpty()}
                compose.onNodeWithText("Top film matches · JustWatch (US)").assertExists()
                compose.onNodeWithContentDescription("Titanic",useUnmergedTree=true).performScrollTo().performClick()
                compose.waitUntil(35000){compose.onAllNodesWithText("James Cameron").fetchSemanticsNodes().isNotEmpty()}
                compose.onNodeWithText("194 min").performScrollTo().assertIsDisplayed()
                compose.onNodeWithText("Add to watchlist").performScrollTo().performClick()
                compose.waitUntil(10000){compose.onAllNodesWithText("Saved for later").fetchSemanticsNodes().isNotEmpty()}
                scenario.recreate()
                compose.waitUntil(10000){compose.onAllNodesWithText("Saved for later").fetchSemanticsNodes().isNotEmpty()}
                withContext(Dispatchers.IO){JournalRepository(context,true).use{repo->
                    val film=repo.watchlist().entries.single().film
                    Assert.assertEquals("justwatch",film.source);Assert.assertTrue(film.details!!.complete);Assert.assertEquals(194,film.details!!.runtimeMinutes)
                    Assert.assertTrue(repo.load().viewings.isEmpty())
                }}
                compose.onNodeWithText("Log viewing").performClick()
                compose.onNodeWithText("I don't remember the date").performClick()
                compose.onNodeWithText("Save viewing").performClick()
                compose.waitUntil(10000){compose.onAllNodesWithText("Viewing saved").fetchSemanticsNodes().isNotEmpty()}
                withContext(Dispatchers.IO){JournalRepository(context,true).use{repo->
                    val journal=repo.load();Assert.assertEquals("justwatch",journal.films.single().source);Assert.assertEquals(194,journal.films.single().details!!.runtimeMinutes)
                    Assert.assertNull(journal.viewings.single().date);Assert.assertTrue(repo.watchlist().entries.isEmpty())
                }}
                android.util.Log.i("ClivuneJustWatchUi","PASS real search/photo/details -> watchlist -> recreate -> unknown-date viewing with saved metadata; normal journal untouched")
            }
        }finally{withContext(Dispatchers.IO){JournalRepository(context,true).use{repo->WatchReminders.sync(context,repo.watchlist(),Watchlist(),true);repo.commit(Journal(),p,true,Watchlist())}}}
    }
}
