package com.example.clivune

import android.content.Intent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SiteSearchUiTest {
    @get:Rule val compose=createEmptyComposeRule()
    @Test fun importedMovieSearchShowsRealThumbnailAndConfirmationPoster(){
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        ActivityScenario.launch<MainActivity>(Intent(context,MainActivity::class.java).putExtra("demo",true).putExtra("siteTest",true).putExtra("page","P03")).use{
            compose.waitUntil(15000){compose.onAllNodesWithContentDescription("Search by film title").fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithContentDescription("Search by film title").performTextInput("Inception")
            // Only the real Image emits this content description; the old text placeholder does not.
            compose.waitUntil(10000){compose.onAllNodesWithContentDescription("Inception",useUnmergedTree=true).fetchSemanticsNodes().isNotEmpty()}
            compose.onNodeWithContentDescription("Inception",useUnmergedTree=true).performScrollTo().performClick()
            compose.onNodeWithText("Film confirmation").assertExists()
            compose.waitUntil(10000){compose.onAllNodesWithContentDescription("Inception",useUnmergedTree=true).fetchSemanticsNodes().isNotEmpty()}
        }
    }
}
