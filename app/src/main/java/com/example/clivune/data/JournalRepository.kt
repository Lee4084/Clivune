package com.example.clivune.data

import android.content.Context
import androidx.room.Room
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.clivune.core.*
import com.example.clivune.core.Preferences
import kotlinx.coroutines.flow.first
import java.io.File

private val Context.preferences by preferencesDataStore("clivune_preferences")
private val Context.demoPreferences by preferencesDataStore("clivune_demo_preferences")
class JournalRepository(private val context: Context, val demo: Boolean) {
    private val db=Room.databaseBuilder(context,JournalDatabase::class.java,if(demo) "design-demo.db" else "journal.db").build()
    private val dao=db.store()
    private val prefs=if(demo)context.demoPreferences else context.preferences
    private val temporary=File(context.cacheDir,"validation").apply { mkdirs() }
    fun load(): Journal {
        val films=dao.films().map { row ->
            val j=org.json.JSONObject(row.payload)
            BackupCodec.parseFilm(row.payload).copy(pendingRestore=j.optBoolean("pendingRestore"),art=j.optInt("art"),overview=j.optString("overview"))
        }
        return Journal(films,dao.viewings().map { BackupCodec.parseViewing(it.payload) }).also{it.validate()}
    }
    fun draft()=dao.draft()?.let { BackupCodec.parseDraft(it.payload) }
    fun putDraft(draft: Draft?) { if(draft==null)dao.clearDraft() else dao.putDraft(JournalDatabase.DraftRow().also{it.payload=BackupCodec.draftJson(draft)}) }
    fun commit(journal: Journal, preferences: Preferences, clearDraft: Boolean = false) {
        // Validate a stream on disk before the only database transaction.
        val file=File.createTempFile("commit", ".json", temporary)
        try {
            file.outputStream().use { BackupCodec.write(it,journal,preferences) }
            file.inputStream().use { BackupCodec.read(it) }
            db.runInTransaction {
                dao.clearViewings();dao.clearFilms()
                dao.putFilms(journal.films.map{f -> JournalDatabase.FilmRow().also { it.id=f.id;it.payload=org.json.JSONObject(BackupCodec.filmJson(f)).put("pendingRestore",f.pendingRestore).put("art",f.art).put("overview",f.overview).toString() }})
                dao.putViewings(journal.viewings.map { v -> JournalDatabase.ViewingRow().also{it.id=v.id;it.filmId=v.filmId;it.payload=BackupCodec.viewingJson(v)} })
                if(clearDraft)dao.clearDraft()
            }
        } finally {file.delete()}
    }
    suspend fun preferences(): Preferences {
        val p=prefs.data.first()
        return Preferences(p[stringPreferencesKey("appearance")]?:"System",p[booleanPreferencesKey("motion")]?:false,p[stringPreferencesKey("wall")]?:"Carousel",p[booleanPreferencesKey("welcome")]?:false,p[stringPreferencesKey("backup")])
    }
    suspend fun savePreferences(p: Preferences) {
        prefs.edit{it[stringPreferencesKey("appearance")]=p.appearance;it[booleanPreferencesKey("motion")]=p.reduceMotion;it[stringPreferencesKey("wall")]=p.wallMode;it[booleanPreferencesKey("welcome")]=p.onboarding;if(p.lastBackup==null)it.remove(stringPreferencesKey("backup"))else it[stringPreferencesKey("backup")]=p.lastBackup}
    }
    fun clearCache(){ File(context.cacheDir,"share").deleteRecursively();temporary.listFiles()?.forEach { it.delete() } }
}
