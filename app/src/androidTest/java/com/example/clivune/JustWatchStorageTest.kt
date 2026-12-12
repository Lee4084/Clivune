package com.example.clivune

import android.content.ContextWrapper
import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.clivune.catalog.*
import com.example.clivune.core.*
import com.example.clivune.data.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.*

@RunWith(AndroidJUnit4::class)
class JustWatchStorageTest {
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private val film=Film(title="Quiet Orbit",year=2024,source="justwatch",providerId="tm987654321",overview="An original test description.",details=FilmDetails(
        "/us/movie/quiet-orbit","https://images.justwatch.com/poster/987654321/s718/quiet-orbit.jpg",listOf("Alex Fiction"),listOf("Taylor Example"),listOf("Drama"),102,true))
    @Test fun roomDraftAndWatchlistKeepDetailsButBackupsRemainSmall() {
        val name="justwatch-storage.db";context.deleteDatabase(name)
        try{JournalRepository(context,true,name).use{repo->
            val draft=Draft(film,Viewing(filmId=film.id,date=null));repo.putDraft(draft)
            assertEquals(film,repo.draft()!!.film)
            val plans=Watchlist().add(film)
            val journal=Journal().save(film,draft.entry)
            repo.commit(journal,Preferences(),true,plans)
            assertEquals(film,repo.load().films.single());assertEquals(film,repo.watchlist().entries.single().film)
            val bytes=ByteArrayOutputStream().also{BackupCodec.write(it,journal,Preferences(),plans)}.toByteArray()
            val text=String(bytes,Charsets.UTF_8);assertFalse(text.contains("images.justwatch.com"));assertFalse(text.contains(film.overview))
            val restored=BackupCodec.read(bytes.inputStream())
            assertEquals("tm987654321",restored.journal.films.single().providerId);assertNull(restored.journal.films.single().details)
            assertEquals("tm987654321",restored.watchlist.entries.single().film.providerId);assertNull(restored.journal.viewings.single().date)
        }}finally{context.deleteDatabase(name)}
    }
    @Test fun downloadedPosterCacheIsBoundedReusedAndClearable():Unit=runBlocking {
        val root=File(context.cacheDir,"justwatch-fixture")
        val isolated=object:ContextWrapper(context){override fun getCacheDir()=root.apply{mkdirs()}}
        var requests=0
        val image=Bitmap.createBitmap(1000,1500,Bitmap.Config.ARGB_8888)
        image.eraseColor(android.graphics.Color.DKGRAY)
        val bytes=ByteArrayOutputStream().also{image.compress(Bitmap.CompressFormat.JPEG,80,it)}.toByteArray();image.recycle()
        try {
            JustWatchPosters.clear(isolated)
            val dir=File(root,"justwatch-posters").apply{mkdirs()}
            File(dir,"old.image").outputStream().use{out->val block=ByteArray(1_000_000);repeat(25){out.write(block)}}
            val first=JustWatchPosters.poster(isolated,film){requests++;bytes}
            assertNotNull(first);assertTrue(first!!.width<=360 && first.height<=540)
            assertTrue(dir.listFiles().orEmpty().sumOf{it.length()}<=JustWatchPosters.DISK_BUDGET)
            assertNotNull(JustWatchPosters.poster(isolated,film){requests++;bytes});assertEquals(1,requests)
            JustWatchPosters.clear(isolated)
            assertFalse(dir.exists())
            assertNotNull(JustWatchPosters.poster(isolated,film){requests++;bytes});assertEquals(2,requests)
        }finally{JustWatchPosters.clear(isolated);root.deleteRecursively()}
    }
}
