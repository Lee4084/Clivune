package com.example.clivune

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.clivune.core.*
import com.example.clivune.data.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import org.json.JSONObject

@RunWith(AndroidJUnit4::class)
class WatchlistIntegrationTest {
    private val context get()=InstrumentationRegistry.getInstrumentation().targetContext
    private val film=Film(title="Test Tomorrow",overview="A private plan.")
    @Test fun plansSurviveReopenWithoutInflatingJournalAndCommitTogetherOnViewing() {
        val name="watchlist-integration.db";context.deleteDatabase(name)
        try {
            JournalRepository(context,true,name).use{repo->
                repo.updateWatchlist{it.add(film).setReminder(film.id,System.currentTimeMillis()+86400000)}
                assertTrue(repo.load().viewings.isEmpty())
            }
            JournalRepository(context,true,name).use{repo->
                val plan=repo.watchlist().entries.single();assertEquals(film,plan.film)
                val journal=repo.load().save(film,Viewing(filmId=film.id,date=null))
                repo.commit(journal,Preferences(),true,repo.watchlist().afterViewing(film))
                assertTrue(repo.watchlist().entries.isEmpty());assertNull(repo.load().viewings.single().date)
            }
        }finally{context.deleteDatabase(name)}
    }
    @Test fun backupsRoundTripPlansAndReadLegacyVersionOne() {
        val list=Watchlist().add(film).setReminder(film.id,System.currentTimeMillis()+86400000)
        val out=ByteArrayOutputStream();BackupCodec.write(out,Journal(),Preferences(),list)
        val restored=BackupCodec.read(out.toByteArray().inputStream())
        assertEquals(film.title,restored.watchlist.entries.single().film.title)
        assertEquals(list.entries.single().reminderAt,restored.watchlist.entries.single().reminderAt)
        assertTrue(restored.journal.viewings.isEmpty())
        val legacy=JSONObject(out.toString("UTF-8")).put("schemaVersion",1).apply{remove("watchlist")}
        assertTrue(BackupCodec.read(legacy.toString().byteInputStream()).watchlist.entries.isEmpty())
    }
    @Test fun versionOneDatabaseMigratesWithoutLosingViewingsOrDraft() {
        val name="watchlist-migration.db";context.deleteDatabase(name)
        val entry=Viewing(filmId=film.id,date=null);val draft=Draft(film,entry)
        context.openOrCreateDatabase(name,0,null).use{db->
            db.execSQL("CREATE TABLE films (id TEXT NOT NULL PRIMARY KEY, payload TEXT NOT NULL)")
            db.execSQL("CREATE TABLE viewings (id TEXT NOT NULL PRIMARY KEY, filmId TEXT NOT NULL, payload TEXT NOT NULL, FOREIGN KEY(filmId) REFERENCES films(id) ON DELETE CASCADE)")
            db.execSQL("CREATE INDEX index_viewings_filmId ON viewings(filmId)")
            db.execSQL("CREATE TABLE draft (id INTEGER NOT NULL PRIMARY KEY, payload TEXT NOT NULL)")
            db.execSQL("INSERT INTO films VALUES (?,?)",arrayOf(film.id,BackupCodec.filmJson(film)))
            db.execSQL("INSERT INTO viewings VALUES (?,?,?)",arrayOf(entry.id,film.id,BackupCodec.viewingJson(entry)))
            db.execSQL("INSERT INTO draft VALUES (1,?)",arrayOf(BackupCodec.draftJson(draft)))
            db.version=1
        }
        try{JournalRepository(context,true,name).use{repo->
            assertEquals(entry,repo.load().viewings.single());assertEquals(draft,repo.draft())
            assertTrue(repo.watchlist().entries.isEmpty());repo.updateWatchlist{it.add(film)}
            assertEquals(entry,repo.load().viewings.single())
        }}finally{context.deleteDatabase(name)}
    }
    @Test fun justWatchLinkEncodesQueryAndDoesNotInventCountryOrSuccess()=runBlocking {
        val url=com.example.clivune.catalog.JustWatchLink.search("A & B / C","gb")
        assertEquals("https://www.justwatch.com/gb/search?q=A+%26+B+%2F+C",url)
        assertThrows(IllegalArgumentException::class.java){com.example.clivune.catalog.JustWatchLink.search("Film","xx")}
        assertEquals(com.example.clivune.catalog.PartnerDetailsResult.NotConfigured,com.example.clivune.catalog.UnconfiguredJustWatch().details("test","us"))
    }
}
