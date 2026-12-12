package com.example.clivune

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.clivune.catalog.*
import com.example.clivune.core.*
import com.example.clivune.data.*
import kotlinx.coroutines.*
import org.json.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JustWatchCatalogTest {
    private fun page(query:String="Orbit",empty:Boolean=false,unlinked:Boolean=false):String {
        val table=JSONArray()
        fun ref(value:Any):Int {val n=table.length();table.put(value);return n}
        fun record(id:String,type:String,title:String,path:String):Int {
            val content=ref(JSONObject().put("title",ref(title)).put("fullPath",ref(path)).put("originalReleaseYear",ref(2024))
                .put("posterUrl",ref("/poster/123/{profile}/quiet-orbit.{format}")).put("genres",ref(JSONArray())))
            return ref(JSONObject().put("id",ref(id)).put("objectType",ref(type)).put("content({\"country\":\"US\",\"language\":\"en\"})",content))
        }
        val movie=record("tm123","MOVIE","Quiet Orbit","/us/movie/quiet-orbit")
        val show=record("ts321","SHOW","Quiet Orbit","/us/tv-show/quiet-orbit")
        val unrelated=record("tm999","MOVIE","Footer recommendation",if(unlinked)""else "/us/movie/footer-film")
        val edges=JSONArray()
        if(!empty)for(name in listOf("Movie:tm123","Show:ts321"))edges.put(ref(JSONObject().put("node",ref(JSONObject().put("__ref",ref(name))))))
        if(unlinked)edges.put(ref(JSONObject().put("node",ref(JSONObject().put("__ref",ref("Movie:tm999"))))))
        val result=ref(JSONObject().put("edges",ref(edges)).put("totalCount",ref(if(empty)0 else 2)))
        val key="searchTitles("+JSONObject().put("filter",JSONObject().put("searchQuery",query)).toString()+")"
        val root=ref(JSONObject().put(key,result))
        ref(JSONObject().put("ROOT_QUERY",root).put("Movie:tm123",movie).put("Show:ts321",show).put("Movie:tm999",unrelated))
        return "<html><script id=\"__NUXT_DATA__\" type=\"application/json\">$table</script></html>"
    }
    private fun detail(year:Int=2024)="""<script type="application/ld+json">{"@graph":[{"@type":"Movie","@id":"https://www.justwatch.com/us/movie/quiet-orbit","name":"Quiet Orbit","dateCreated":"$year-01-01","description":"An original fictional synopsis.","duration":"PT1H42M","director":[{"name":"Alex Fiction"}],"actor":[{"actor":{"name":"Taylor Example"}}],"genre":["Drama"],"image":{"@id":"image1"}},{"@id":"image1","@type":"ImageObject","contentUrl":"https://images.justwatch.com/poster/123/s718/quiet-orbit.jpg"}]}</script>"""
    @Test fun onlySearchEdgesProduceFilmResultsAndPosterUrls()=runBlocking {
        val provider=JustWatchCatalog{page()}
        val film=(provider.search("Orbit",2024) as SearchState.Content).films.single()
        assertEquals("Quiet Orbit",film.title);assertEquals("tm123",film.providerId);assertEquals("justwatch",film.source)
        assertTrue(film.details!!.posterUrl!!.endsWith("/s718/quiet-orbit.jpg"))
        assertFalse(film.details!!.complete)
        assertTrue((provider.search("Orbit",2023)) is SearchState.Empty)
    }
    @Test fun detailParsingChecksIdentityAndKeepsStructuredFacts()=runBlocking {
        val provider=JustWatchCatalog{url->if("/search?" in url)page()else detail()}
        val film=(provider.search("Orbit",null) as SearchState.Content).films.single()
        val complete=provider.details(film)
        assertEquals("An original fictional synopsis.",complete.overview)
        assertEquals(102,complete.details!!.runtimeMinutes);assertEquals(listOf("Alex Fiction"),complete.details!!.directors)
        assertEquals(listOf("Taylor Example"),complete.details!!.cast);assertTrue(complete.details!!.complete)
        val wrong=JustWatchCatalog{detail(1998)}
        try{wrong.details(film);fail("Must reject a different year")}catch(_:IllegalArgumentException){}
    }
    @Test fun emptyAndChangedPagesAreNotConfused()=runBlocking {
        assertEquals(SearchState.Empty,JustWatchCatalog{page(empty=true)}.search("Orbit",null))
        assertEquals(SearchState.PageError,JustWatchCatalog{"<html>Consent or changed markup</html>"}.search("Orbit",null))
        assertEquals(SearchState.PageError,JustWatchCatalog{page("Other query")}.search("Orbit",null))
    }
    @Test fun unlinkedTitleCannotPoisonOtherwiseValidResults()=runBlocking {
        val result=JustWatchCatalog{page(unlinked=true)}.search("Orbit",null) as SearchState.Content
        assertEquals(listOf("tm123"),result.films.map{it.providerId})
    }
    @Test fun descriptionsDecodeWebEntitiesIntoReadableEnglish()=runBlocking {
        val provider=JustWatchCatalog{url->if("/search?" in url)page()else detail().replace("An original fictional synopsis.","A &amp; B &rsquo;s story.")}
        val film=(provider.search("Orbit",null) as SearchState.Content).films.single()
        assertEquals("A & B ’s story.",provider.details(film).overview)
    }
    @Test fun errorsBackoffAndCancellationRemainTruthful()=runBlocking {
        var requests=0
        val limited=JustWatchCatalog{requests++;throw CatalogHttpException(429)}
        assertEquals(SearchState.RateLimited,limited.search("One",null));assertEquals(SearchState.RateLimited,limited.search("Two",null));assertEquals(1,requests)
        assertEquals(SearchState.Unavailable,JustWatchCatalog{throw CatalogHttpException(403)}.search("Film",null))
        assertEquals(SearchState.Unavailable,JustWatchCatalog{throw java.net.SocketTimeoutException()}.search("Film",null))
        assertEquals(SearchState.Offline,JustWatchCatalog{throw java.net.UnknownHostException()}.search("Film",null))
        try{JustWatchCatalog{throw CancellationException()}.search("Film",null);fail()}catch(_:CancellationException){}
    }
    @Test fun savedIdentityBackupAndSelectionRetainTheirSeparateRoles()=runBlocking {
        val p=JustWatchCatalog{url->if("/search?" in url)page()else detail()}
        val film=p.details((p.search("Orbit",null) as SearchState.Content).films.single())
        val selected=FilmSelectionState.decode(FilmSelectionState.encode(film));assertEquals(film,selected)
        Journal(listOf(film),listOf(Viewing(filmId=film.id,date=null))).validate()
        Watchlist().add(film).validate()
        val minimal=BackupCodec.filmJson(film)
        assertFalse(minimal.contains("posterUrl"));assertFalse(minimal.contains("synopsis"))
        assertEquals("tm123",BackupCodec.parseFilm(minimal).providerId)
    }
    @Test fun unsafeImageAndPageLocationsAreRejected() {
        for(url in listOf("http://images.justwatch.com/poster/1/a.jpg","https://images.justwatch.com.evil.test/a.jpg","https://user@images.justwatch.com/poster/1/a.jpg","https://images.justwatch.com:444/poster/1/a.jpg","https://127.0.0.1/a.jpg"))assertFalse(JustWatchUrls.safePoster(url))
        assertFalse(JustWatchUrls.safePath("/us/movie/../admin"));assertFalse(JustWatchUrls.safePath("https://evil.test/us/movie/film"))
        assertTrue(JustWatchUrls.safePoster("https://images.justwatch.com/poster/123/s718/quiet-orbit.jpg"))
    }
}
