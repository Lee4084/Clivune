package com.example.clivune

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.clivune.catalog.*
import com.example.clivune.core.*
import com.example.clivune.ui.ViewingRow
import com.example.clivune.ui.theme.ClivuneTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SavedMovieThumbnailTest {
    @get:Rule val compose=createComposeRule()
    private fun film()=runBlocking {
        (SiteTestCatalog(InstrumentationRegistry.getInstrumentation().targetContext).search("Inception",2010) as SearchState.Content).films.single()
    }
    @Test fun savedViewingRowShowsItsOwnPosterAndStillOpensTheRecord(){
        val film=film();var opened=false
        compose.setContent{ClivuneTheme{ViewingRow(film,Viewing(filmId=film.id,date="2026-11-28")){opened=true}}}
        compose.waitUntil(5000){compose.onAllNodesWithContentDescription("Inception",useUnmergedTree=true).fetchSemanticsNodes().isNotEmpty()}
        compose.onNodeWithContentDescription("Inception",useUnmergedTree=true).performClick()
        compose.runOnIdle{assertTrue(opened)}
    }
    @Test fun persistedMovieLoadsItsPosterWhenTheListIsOpenedAgain()=runBlocking {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val film=film()
        val restored=kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO){
            val repository=com.example.clivune.data.JournalRepository(context,true)
            repository.commit(Journal(listOf(film),listOf(Viewing(filmId=film.id,date="2026-11-28"))),Preferences(onboarding=true),true)
            repository.load().films.single()
        }
        assertEquals(film.providerId,restored.providerId)
        compose.setContent{ClivuneTheme{ViewingRow(restored,Viewing(filmId=restored.id,date="2026-11-28")){}}}
        compose.waitUntil(5000){compose.onAllNodesWithContentDescription("Inception",useUnmergedTree=true).fetchSemanticsNodes().isNotEmpty()}
    }
    @Test fun filmHistoryKeepsItsDateBadgeWithoutRepeatingTheSamePoster(){
        val film=film()
        compose.setContent{ClivuneTheme{ViewingRow(film,Viewing(filmId=film.id,date="2026-11-28"),showFilm=false){}}}
        compose.onNodeWithContentDescription("Inception",useUnmergedTree=true).assertDoesNotExist()
        compose.onNodeWithText("Nov\n28").assertExists()
    }
}
