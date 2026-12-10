package com.example.clivune

import android.content.Intent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.clivune.catalog.*
import com.example.clivune.core.*
import com.example.clivune.data.JournalRepository
import kotlinx.coroutines.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsMovieIconsTest {
    @get:Rule val compose=createEmptyComposeRule()
    @Before fun seedOnlyIsolatedTestJournal()=runBlocking {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val film=(SiteTestCatalog(context).search("Inception",2010) as SearchState.Content).films.single()
        withContext(Dispatchers.IO){
            val repo=JournalRepository(context,true);val prefs=Preferences(onboarding=true,appearance="Dark")
            repo.commit(Journal(listOf(film),listOf(Viewing(filmId=film.id,date="2026-11-28"),Viewing(filmId=film.id,date=null))),prefs,true)
            repo.savePreferences(prefs)
        }
    }
    private fun verify(page:String){
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java).putExtra("demo",true).putExtra("siteTest",true).putExtra("page",page)).use{
            compose.waitUntil(6000){compose.onAllNodesWithText("Your films").fetchSemanticsNodes().isNotEmpty()}
            compose.waitUntil(6000){compose.onAllNodesWithContentDescription("Inception",useUnmergedTree=true).fetchSemanticsNodes().isNotEmpty()}
            // Two saved viewing events must still produce one film icon.
            compose.onAllNodesWithContentDescription("Inception",useUnmergedTree=true).assertCountEquals(1)
            compose.onNodeWithContentDescription("Inception",useUnmergedTree=true).performClick()
            compose.onNodeWithText("Film journal").assertExists()
            compose.onNodeWithContentDescription("Back").performClick()
            compose.onNodeWithText("Your films").assertExists()
            compose.onAllNodesWithContentDescription("Inception",useUnmergedTree=true).assertCountEquals(1)
        }
    }
    @Test fun settingsShowsSavedMovieIconAndReturnsFromFilm(){verify("P13")}
    @Test fun yourDataShowsSavedMovieIconAndReturnsFromFilm(){verify("P12")}
}
