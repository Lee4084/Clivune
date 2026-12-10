package com.example.clivune

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.clivune.catalog.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Opt in with -e liveCatalog true. No user journal is read or written. */
@RunWith(AndroidJUnit4::class)
class LiveCatalogTest {
    @Test fun realEnglishAndChineseSearch()=runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("liveCatalog")=="true")
        val catalog=WikidataCatalog()
        for(query in listOf("Inception","盗梦空间")){
            val state=catalog.search(query,2010)
            assertTrue("Live search $query returned $state",state is SearchState.Content)
            val film=(state as SearchState.Content).films.first{it.providerId=="Q25188"}
            assertEquals("Inception",film.title);assertEquals(2010,film.year)
            assertTrue(film.overview.isNotBlank())
            android.util.Log.i("ClivuneLiveCatalog","query=$query id=${film.providerId} year=${film.year} title=${film.title}")
        }
    }
}
