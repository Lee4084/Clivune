package com.example.clivune

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.clivune.catalog.*
import com.example.clivune.core.*
import com.example.clivune.data.BackupCodec
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import android.graphics.BitmapFactory
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

@RunWith(AndroidJUnit4::class)
class SiteTestCatalogTest {
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    @Test fun realImportedMoviesHaveDecodableCoversAndSourceIdentity()=runBlocking {
        val catalog=SiteTestCatalog(context)
        val records=catalog.entries()
        assertTrue("Expanded movie catalogue",records.size>=80)
        assertEquals(records.size,records.map{it.film.providerId}.distinct().size)
        records.forEach{entry->
            assertEquals("amj51",entry.film.source)
            assertTrue(entry.film.overview.isNotBlank())
            val options=BitmapFactory.Options().apply{inJustDecodeBounds=true}
            context.assets.open(entry.posterAsset).use{BitmapFactory.decodeStream(it,null,options)}
            assertTrue("Decodable poster ${entry.film.title}",options.outWidth>0 && options.outHeight>0)
        }
    }
    @Test fun partialTitleYearAndEmptySearchAreHonestLocalResults()=runBlocking {
        val c=SiteTestCatalog(context)
        assertEquals(SearchState.Idle,c.search("",null))
        val first=(c.search("克拉拉",null) as SearchState.Content).films.single()
        assertEquals(first.id,(c.search(first.title,first.year) as SearchState.Content).films.first().id)
        assertEquals(SearchState.Empty,c.search("Clivune_unmatched_012345",null))
        assertEquals(SearchState.Empty,c.search("克拉拉",1800))
        assertTrue(first.overview.contains("Source:"))
        assertEquals(first,FilmSelectionState.decode(FilmSelectionState.encode(first)))
    }
    @Test fun overseasSearchUsesEnglishTitlesAndKeepsChineseAliases()=runBlocking {
        val c=SiteTestCatalog(context)
        for((query,expected) in listOf("inception" to "Inception","INTERSTELLAR" to "Interstellar","shawshank" to "The Shawshank Redemption","Klara" to "Klara and the Sun","Mr Poppers Penguins" to "Mr. Popper's Penguins")){
            val films=(c.search(query,null) as SearchState.Content).films
            assertTrue("English match for $query",films.any{it.title==expected})
        }
        assertEquals("Inception",(c.search("盗梦空间",2010) as SearchState.Content).films.single().title)
        c.entries().forEach{entry->
            assertFalse("English title: ${entry.film.title}",entry.film.title.any{it in '\u3400'..'\u9fff'})
            assertFalse("English details: ${entry.film.title}",entry.film.overview.any{it in '\u3400'..'\u9fff'})
        }
    }
    @Test fun existingImportedRecordsUseEnglishMetadataWithoutChangingIdentity()=runBlocking {
        val c=SiteTestCatalog(context)
        val current=(c.search("Inception",null) as SearchState.Content).films.single()
        val old=current.copy(id=uuid(),title="盗梦空间",overview="旧版中文信息",favorite=true)
        val localized=c.localizeFilm(old)
        assertEquals("Inception",localized.title)
        assertEquals(old.id,localized.id);assertEquals(old.favorite,localized.favorite)
        assertEquals(old.createdAt,localized.createdAt);assertEquals(old.updatedAt,localized.updatedAt)
        val manual=Film(title="My own title")
        assertEquals(manual,c.localizeFilm(manual))
    }
    @Test fun backupKeepsIdentityButNoPosterOrWebsitePlaybackData()=runBlocking {
        val film=(SiteTestCatalog(context).search("克拉拉",null) as SearchState.Content).films.first()
        val journal=Journal(listOf(film),listOf(Viewing(filmId=film.id)));journal.validate()
        val bytes=ByteArrayOutputStream().also{BackupCodec.write(it,journal,Preferences())}.toByteArray()
        val text=bytes.toString(Charsets.UTF_8)
        assertFalse(text.contains("posterAsset"));assertFalse(text.contains("vodplay"))
        val restored=BackupCodec.read(ByteArrayInputStream(bytes)).journal
        assertEquals(film.providerId,restored.films.single().providerId)
        assertEquals("amj51",restored.films.single().source)
    }
}
