package com.example.clivune

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.clivune.catalog.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LiveJustWatchTest {
    @Test fun realPublicSearchDetailsAndFreshPosters():Unit=runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("liveJustWatch")=="true")
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val local=SiteTestCatalog(context)
        val provider=JustWatchCatalog()
        JustWatchPosters.clear(context)
        for((title,year) in listOf("Titanic" to 1997,"Avatar" to 2009,"The Matrix" to 1999)) {
            assertEquals("Verify a genuine local miss: $title",SearchState.Empty,local.search(title,year))
            val result=withTimeout(45000){provider.search(title,year)}
            assertTrue("JustWatch search $title returned $result",result is SearchState.Content)
            val film=(result as SearchState.Content).films.firstOrNull{it.title.equals(title,true) && it.year==year}
            assertNotNull("Exact movie/year must match",film)
            val detailed=withTimeout(45000){provider.details(film!!)}
            assertTrue(detailed.details!!.complete);assertTrue(detailed.overview.isNotBlank())
            assertTrue(detailed.details!!.directors.isNotEmpty());assertNotNull(detailed.details!!.runtimeMinutes)
            val bitmap=withTimeout(45000){JustWatchPosters.poster(context,detailed)}
            assertNotNull("Actual downloaded JustWatch poster",bitmap)
            android.util.Log.i("ClivuneJustWatch","PASS $title $year id=${detailed.providerId} director=${detailed.details!!.directors.joinToString()} runtime=${detailed.details!!.runtimeMinutes} poster=${bitmap!!.width}x${bitmap.height}")
            delay(1000)
        }
    }
}
