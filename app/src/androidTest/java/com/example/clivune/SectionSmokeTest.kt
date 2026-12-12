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
import java.io.File

/** User-requested device recheck. Writes exclusively to the isolated design demo database. */
@RunWith(AndroidJUnit4::class)
class SectionSmokeTest {
    @get:Rule val compose=createEmptyComposeRule()
    @Test fun allSectionsOpenAndStayUsable():Unit=runBlocking {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val pages=linkedMapOf("P01" to "Start my journal","P02" to "Film wall","P03" to "Search films","P04" to "Film confirmation","P05" to "Log a viewing","P06" to "Add film manually","P07" to "Film journal","P08" to "Viewing memory","P09" to "Monthly recap","P10" to "Recap card","P11" to "Diary","P12" to "Your data","P13" to "Settings","P14" to "Privacy","P15" to "Watchlist","P16" to "Saved for later")
        for((page,label) in pages) {
            withContext(Dispatchers.IO){JournalRepository(context,true).use{repo->
                WatchReminders.sync(context,repo.watchlist(),Watchlist(),true)
                val p=Preferences(onboarding=true,appearance="Dark")
                repo.commit(DemoData.journal(),p,true,Watchlist().add(DemoData.films.first()));repo.savePreferences(p)
            }}
            val intent=Intent(context,MainActivity::class.java).putExtra("demo",true).putExtra("page",if(page=="P16")"P15"else page)
            if(page=="P16")intent.putExtra("watchFilm",DemoData.films.first().id)
            ActivityScenario.launch<MainActivity>(intent).use{
                compose.waitUntil(10000){compose.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty()}
                compose.onNodeWithText(context.getString(R.string.w15)).assertDoesNotExist()
                if(page=="P11" && context.resources.configuration.fontScale<1.5f) {
                    val sunday=compose.onNode(hasContentDescription("Nov 22, 2026",substring=true)).fetchSemanticsNode().boundsInRoot
                    val contentRight=compose.onRoot().fetchSemanticsNode().boundsInRoot.right-20*context.resources.displayMetrics.density
                    Assert.assertTrue("Sunday must fit inside the calendar viewport",sunday.right<=contentRight+1)
                }
                val bitmap=InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
                val dir=File(context.cacheDir,"section-check").apply{mkdirs()}
                File(dir,"$page.png").outputStream().use{out->bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out)};bitmap.recycle()
                android.util.Log.i("ClivuneSections","PASS $page $label")
            }
        }
        withContext(Dispatchers.IO){JournalRepository(context,true).use{it.commit(DemoData.journal(),Preferences(onboarding=true,appearance="Dark"),true,Watchlist())}}
    }
}
