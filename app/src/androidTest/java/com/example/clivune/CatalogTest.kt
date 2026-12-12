package com.example.clivune

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.clivune.catalog.*
import com.example.clivune.core.*
import com.example.clivune.data.BackupCodec
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class CatalogTest {
    private val search="""{"search":[{"id":"Q1"},{"id":"Q2"}]}"""
    private val entities="""{"entities":{"Q1":{"id":"Q1","labels":{"en":{"value":"Test Film"},"zh":{"value":"测试电影"}},"descriptions":{"en":{"value":"A fictional test film"},"zh":{"value":"虚构测试电影"}},"claims":{"P31":[{"mainsnak":{"datavalue":{"value":{"id":"Q11424"}}}}],"P577":[{"mainsnak":{"datavalue":{"value":{"time":"+2020-01-01T00:00:00Z"}}}}]}},"Q2":{"id":"Q2","labels":{"en":{"value":"A person"}},"claims":{}}}}"""
    @Test fun searchFiltersNonFilmsAndPreservesBilingualMetadata()= runBlocking {
        val catalog=WikidataCatalog { params -> if(params["action"]=="wbsearchentities")search else entities }
        val films=(catalog.search("测试电影",2020) as SearchState.Content).films
        assertEquals(1,films.size);val film=films.single()
        assertEquals("Test Film",film.title);assertEquals("测试电影",film.originalTitle)
        assertEquals("wikidata",film.source);assertEquals("Q1",film.providerId)
        assertEquals(2020,film.year);assertTrue(film.overview.contains("A fictional test film"));assertFalse(film.overview.contains("虚构测试电影"))
        assertEquals(0,film.art)
        val j=Journal(listOf(film),listOf(Viewing(filmId=film.id)));j.validate()
        assertEquals(1,j.wall(Filter(query="测试")).size)
        assertEquals("wikidata",BackupCodec.parseFilm(BackupCodec.filmJson(j.films.single())).source)
    }
    @Test fun selectionRetainsDescriptionsButExportStillOmitsThem() {
        val film=Film(title="Test Film",source="wikidata",providerId="Q1",overview="English description\n中文简述",originalTitle="测试电影")
        assertEquals(film,FilmSelectionState.decode(FilmSelectionState.encode(film)))
        assertFalse(BackupCodec.filmJson(film).contains("English description"))
        assertEquals("",FilmSelectionState.decode(BackupCodec.filmJson(film)).overview)
    }
    @Test fun sharedMultilingualLabelsAreNotDiscardedAsMissingEnglish()=runBlocking {
        val shared=entities.replace("\"labels\":{\"en\":", "\"labels\":{\"mul\":")
        val catalog=WikidataCatalog{p->if(p["action"]=="wbsearchentities")search else shared}
        assertEquals("Test Film",(catalog.search("Test Film",2020) as SearchState.Content).films.single().title)
    }
    @Test fun yearFilterAndEmptyQuery()=runBlocking {
        var calls=0
        val catalog=WikidataCatalog { p -> calls++;if(p["action"]=="wbsearchentities")search else entities }
        assertEquals(SearchState.Idle,catalog.search(" ",null));assertEquals(0,calls)
        assertEquals(SearchState.Empty,catalog.search("Test",2021))
    }
    @Test fun mapsNetworkAndProtocolFailures()=runBlocking {
        assertEquals(SearchState.Offline,WikidataCatalog{throw IOException()}.search("Test",null))
        assertEquals(SearchState.Unavailable,WikidataCatalog{throw java.net.SocketTimeoutException("Read timed out")}.search("Test",null))
        assertEquals(SearchState.Unavailable,WikidataCatalog{throw javax.net.ssl.SSLHandshakeException("Handshake failed")}.search("Test",null))
        assertEquals(SearchState.RateLimited,WikidataCatalog{throw CatalogHttpException(429)}.search("Test",null))
        assertEquals(SearchState.Unavailable,WikidataCatalog{throw CatalogHttpException(403)}.search("Test",null))
        assertEquals(SearchState.PageError,WikidataCatalog{"not json"}.search("Test",null))
        assertEquals(SearchState.PageError,WikidataCatalog{"{}"}.search("Test",null))
    }
    @Test fun throttlingBacksOffWithoutRepeatingRequests()=runBlocking {
        var requests=0
        val catalog=WikidataCatalog{requests++;throw CatalogHttpException(429)}
        assertEquals(SearchState.RateLimited,catalog.search("One",null))
        assertEquals(SearchState.RateLimited,catalog.search("Two",null))
        assertEquals(1,requests)
    }
    @Test fun cancellationIsNeverConvertedToNetworkFailure()=runBlocking {
        try { WikidataCatalog{throw CancellationException()}.search("Test",null);fail("Must propagate cancellation") }
        catch(expected:CancellationException) { }
    }
    @Test fun followsFilmSubclassesAndKeepsStableIdentityFromCache()=runBlocking {
        var calls=0
        val subclassEntities=entities.replace("Q11424","Q999")
        val c=WikidataCatalog { p -> calls++;when {
            p["action"]=="wbsearchentities" -> search
            p["ids"]=="Q999" -> """{"entities":{"Q999":{"claims":{"P279":[{"mainsnak":{"datavalue":{"value":{"id":"Q11424"}}}}]}}}}"""
            else -> subclassEntities
        }}
        val first=(c.search("Test",null) as SearchState.Content).films.single()
        val count=calls
        assertEquals(first.id,(c.search("Test",null) as SearchState.Content).films.single().id)
        assertEquals(count,calls)
    }
}
