package com.example.clivune

import android.content.Intent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import com.example.clivune.core.DemoData
import com.example.clivune.core.Preferences
import com.example.clivune.data.JournalRepository
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JournalFlowTest {
    @get:Rule val compose=createEmptyComposeRule()
    @Before fun resetIsolatedDesignFixture()=runBlocking {
        withContext(Dispatchers.IO){
            val context=InstrumentationRegistry.getInstrumentation().targetContext
            val repo=JournalRepository(context,true)
            val preferences=Preferences(appearance="Dark",onboarding=true)
            repo.commit(DemoData.journal(),preferences,true)
            repo.savePreferences(preferences)
        }
    }
    private fun launch(page:String="P02"):ActivityScenario<MainActivity>{
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        return ActivityScenario.launch(Intent(context,MainActivity::class.java).putExtra("demo",true).putExtra("page",page))
    }
    @Test fun wallModesAndNavigationUseSameJournal(){launch().use{
        compose.waitUntil(15000){compose.onAllNodesWithText("5 films · 7 viewings").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("List view",useUnmergedTree=true).performClick()
        compose.onNodeWithText("Quiet Orbit").assertExists()
        compose.onNodeWithText("Diary",useUnmergedTree=true).performClick()
        compose.onNodeWithText("November 2026").assertExists()
        compose.onNodeWithText("Recap",useUnmergedTree=true).performClick()
        compose.onNodeWithContentDescription("4 films · 5 viewings").assertExists()
    }}
    @Test fun draftUnknownDateCanSaveAndRewatchDoesNotDuplicateFilm(){launch("P05").use{
        compose.waitUntil(15000){compose.onAllNodesWithText("I don't remember the date").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("I don't remember the date").performClick()
        compose.onNodeWithText("Save viewing").performClick()
        compose.waitUntil(15000){compose.onAllNodesWithText("Viewing saved").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithContentDescription("4 viewings").assertExists()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithText("5 films · 8 viewings").assertExists()
    }}
    @Test fun sameTitleSearchRequiresYearConfirmation(){launch("P03").use{
        compose.waitUntil(15000){compose.onAllNodesWithText("Search by film title").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithContentDescription("Search by film title").performTextInput("Quiet Orbit")
        compose.waitUntil(10000){compose.onAllNodesWithText("1998").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithText("2024").assertExists()
        compose.onNodeWithText("1998").performClick()
        compose.onNodeWithText("Check the title and year.").assertExists()
    }}

    @Test fun backFromFilmRestoresWallSearch(){launch().use{
        compose.waitUntil(15000){compose.onAllNodesWithContentDescription("Search your films").fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithContentDescription("Search your films").performTextInput("Quiet")
        compose.onNodeWithText("Quiet Orbit").performClick()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.onNodeWithContentDescription("Search your films").assertTextContains("Quiet")
    }}

    @Test fun backFromFilmRestoresWallScroll(){launch().use{
        compose.waitUntil(15000){compose.onAllNodesWithText("Quiet Orbit").fetchSemanticsNodes().isNotEmpty()}
        val initial=compose.onNodeWithText("Quiet Orbit").fetchSemanticsNode().boundsInRoot.top
        compose.onNode(hasScrollAction() and hasAnyDescendant(hasContentDescription("Search your films"))).performTouchInput{swipeUp()}
        compose.waitForIdle()
        val before=compose.onNodeWithText("Quiet Orbit").fetchSemanticsNode().boundsInRoot.top
        org.junit.Assert.assertTrue("The wall must actually scroll before checking restoration",before<initial)
        compose.onNodeWithText("Quiet Orbit").performClick()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        val after=compose.onNodeWithText("Quiet Orbit").fetchSemanticsNode().boundsInRoot.top
        org.junit.Assert.assertEquals(before,after,2f)
    }}
}
