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
class JournalRepository(private val context: Context, val demo: Boolean, databaseName:String=if(demo)"design-demo.db"else"journal.db"):java.io.Closeable {
    private val db=Room.databaseBuilder(context,JournalDatabase::class.java,databaseName)
        .addMigrations(object:androidx.room.migration.Migration(1,2){override fun migrate(db:androidx.sqlite.db.SupportSQLiteDatabase){db.execSQL("CREATE TABLE IF NOT EXISTS `watchlist` (`id` TEXT NOT NULL, `payload` TEXT NOT NULL, PRIMARY KEY(`id`))")}}).build()
    private val dao=db.store()
    private val prefs=if(demo)context.demoPreferences else context.preferences
    private val temporary=File(context.cacheDir,"validation").apply { mkdirs() }
    fun load(): Journal {
        val films=dao.films().map { row ->
            FilmMetadataCodec.decode(row.payload)
        }
        return Journal(films,dao.viewings().map { BackupCodec.parseViewing(it.payload) }).also{it.validate()}
    }
    fun draft()=dao.draft()?.let { BackupCodec.parseDraft(it.payload) }
    fun putDraft(draft: Draft?) { if(draft==null)dao.clearDraft() else dao.putDraft(JournalDatabase.DraftRow().also{it.payload=BackupCodec.draftJson(draft)}) }
    fun watchlist():Watchlist=Watchlist(dao.watchlist().map{WatchlistCodec.parse(it.payload)}).also{it.validate()}
    private fun writeWatchlist(list:Watchlist){
        list.validate();dao.clearWatchlist();dao.putWatchlist(list.entries.map{p->JournalDatabase.WatchRow().also{it.id=p.film.id;it.payload=WatchlistCodec.json(p)}})
    }
    fun updateWatchlist(transform:(Watchlist)->Watchlist):Watchlist {
        var saved=Watchlist()
        db.runInTransaction{saved=transform(watchlist());writeWatchlist(saved)}
        return saved
    }
    fun commit(journal: Journal, preferences: Preferences, clearDraft: Boolean = false, watchlist:Watchlist?=null) {
        // Validate a stream on disk before the only database transaction.
        val file=File.createTempFile("commit", ".json", temporary)
        try {
            file.outputStream().use { BackupCodec.write(it,journal,preferences) }
            file.inputStream().use { BackupCodec.read(it) }
            db.runInTransaction {
                dao.clearViewings();dao.clearFilms()
                dao.putFilms(journal.films.map{f -> JournalDatabase.FilmRow().also { it.id=f.id;it.payload=FilmMetadataCodec.encode(f) }})
                dao.putViewings(journal.viewings.map { v -> JournalDatabase.ViewingRow().also{it.id=v.id;it.filmId=v.filmId;it.payload=BackupCodec.viewingJson(v)} })
                if(clearDraft)dao.clearDraft()
                if(watchlist!=null)writeWatchlist(watchlist)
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
    fun clearCache(){ com.example.clivune.catalog.OnlinePosters.clear(context);com.example.clivune.catalog.JustWatchPosters.clear(context); File(context.cacheDir,"share").deleteRecursively();temporary.listFiles()?.forEach { it.delete() } }
    override fun close(){db.close()}
}
