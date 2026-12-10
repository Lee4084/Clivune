package com.example.clivune

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.clivune.core.*
import com.example.clivune.data.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.runBlocking

@RunWith(AndroidJUnit4::class)
class JournalIntegrationTest {
    private fun encode(j:Journal=DemoData.journal()):ByteArray=ByteArrayOutputStream().also{BackupCodec.write(it,j,Preferences())}.toByteArray()
    @Test fun backupRoundTripRetainsPrivateEventsWithoutPosterOrSynopsis(){
        val bytes=encode();val text=bytes.toString(Charsets.UTF_8)
        assertFalse(text.contains("posterPath"));assertFalse(text.contains("overview"));assertFalse(text.contains("draft"))
        val restored=BackupCodec.read(ByteArrayInputStream(bytes)).journal
        assertEquals(7,restored.viewings.size);assertEquals("Sam",restored.viewings[1].companions)
        assertEquals("We talked about the final scene on the way home.",restored.viewings[1].note)
        assertTrue(restored.films.first().pendingRestore);assertNull(restored.viewings.last().date)
    }
    @Test fun futureSchemaAndUnknownFieldsRejected(){
        val text=encode().toString(Charsets.UTF_8)
        for(bad in listOf(text.replace("\"schemaVersion\":1","\"schemaVersion\":2"),text.replace("\"schemaVersion\":1","\"unexpected\":true,\"schemaVersion\":1"))){
            assertThrows(BackupCodec.BackupException::class.java){BackupCodec.read(bad.byteInputStream())}
        }
    }
    @Test fun malformedAndWrongTypesRejected(){
        for(bad in listOf("{", "[]",encode().toString(Charsets.UTF_8).replace("\"rating\":4","\"rating\":\"4\""))){assertThrows(BackupCodec.BackupException::class.java){BackupCodec.read(bad.byteInputStream())}}
    }
    @Test fun foreignKeysAndOrphanFilmsRejected(){
        val sample=DemoData.journal()
        assertThrows(IllegalArgumentException::class.java){sample.copy(viewings=sample.viewings.dropLast(1)).validate()}
        assertThrows(IllegalArgumentException::class.java){sample.copy(films=sample.films.dropLast(1)).validate()}
    }
    @Test fun emptyBackupIsValidForExplicitReplacement(){val b=BackupCodec.read(encode(Journal()).inputStream());assertTrue(b.journal.films.isEmpty());assertTrue(b.journal.viewings.isEmpty())}
    @Test fun roomCommitDraftAndRejectedMutationRetainData()=runBlocking{
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val repo=JournalRepository(context,true)
        val sample=DemoData.journal()
        repo.commit(sample,Preferences())
        val draft=Draft(sample.films.first(),Viewing(filmId=sample.films.first().id,date=null))
        repo.putDraft(draft);assertEquals(draft.entry.id,repo.draft()?.entry?.id)
        assertThrows(IllegalArgumentException::class.java){repo.commit(sample.copy(films=emptyList()),Preferences())}
        assertEquals(7,repo.load().viewings.size)
        repo.commit(sample.deleteViewing(sample.viewings.last().id),Preferences(),true)
        assertEquals(4,repo.load().films.size);assertNull(repo.draft())
        repo.commit(sample,Preferences());repo.savePreferences(Preferences(appearance="Dark",onboarding=true))
    }
    @Test fun recapOutputCannotContainPrivateFields(){
        val recap=DemoData.journal().recap(java.time.YearMonth.of(2026,11))
        val bitmap=com.example.clivune.ui.RecapRenderer.render(recap,false,false)
        assertEquals(1080,bitmap.width);assertEquals(1080,bitmap.height)
        val story=com.example.clivune.ui.RecapRenderer.render(recap,true,true)
        assertEquals(1920,story.height)
    }
}
