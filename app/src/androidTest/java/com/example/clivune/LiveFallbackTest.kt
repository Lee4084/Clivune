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
class LiveFallbackTest {
    @Test fun outsideCatalogueMoviesComeFromNetworkAndHaveRealPoster()=runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("liveFallback")=="true")
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val local=SiteTestCatalog(context);val provider=FallbackCatalog(local,WikidataCatalog())
        for((title,year)in listOf("Titanic" to 1997,"Avatar" to 2009,"The Matrix" to 1999)){
            assertEquals("Must not be bundled: $title",SearchState.Empty,local.search(title,year))
            val result=withTimeout(45_000){provider.search(title,year)}
            assertTrue("Network search $title returned $result",result is SearchState.Content)
            val content=result as SearchState.Content;assertEquals(SearchOrigin.ONLINE,content.origin)
            val film=content.films.firstOrNull{it.title.equals(title,true)&&it.year==year}
            assertNotNull("Exact title/year: $title",film)
            val bitmap=withTimeout(45_000){OnlinePosters.poster(context,film!!.providerId!!)}
            assertNotNull("Real downloaded poster for $title",bitmap)
            android.util.Log.i("ClivuneLiveFallback","PASS $title $year id=${film!!.providerId} poster=${bitmap!!.width}x${bitmap.height}")
            delay(1500)
        }
    }
}
