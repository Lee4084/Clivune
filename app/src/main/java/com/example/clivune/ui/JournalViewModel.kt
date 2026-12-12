package com.example.clivune.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.runtime.*
import com.example.clivune.core.*
import com.example.clivune.data.*
import com.example.clivune.catalog.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import com.example.clivune.reminders.WatchReminders

class JournalViewModel(app: Application, val demo: Boolean, val siteTest:Boolean=com.example.clivune.BuildConfig.DEBUG && !demo): AndroidViewModel(app) {
    val repository=JournalRepository(app,demo)
    var journal by mutableStateOf(Journal()); private set
    var watchlist by mutableStateOf(Watchlist()); private set
    var preferences by mutableStateOf(Preferences()); private set
    var draft by mutableStateOf<Draft?>(null); private set
    var loadFailed by mutableStateOf(false); private set
    var loading by mutableStateOf(true); private set
    var busy by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null)
    var notice by mutableStateOf<String?>(null)
    var search by mutableStateOf<SearchState>(SearchState.Idle); private set
    private val localCatalog=if(siteTest)SiteTestCatalog(app)else null
    private val justWatch=if(com.example.clivune.BuildConfig.DEBUG && (!demo || siteTest))JustWatchCatalog()else null
    private val catalog: CatalogProvider=if(localCatalog!=null)FallbackCatalog(localCatalog,justWatch?:WikidataCatalog()) else if(demo)FictionalCatalog() else justWatch?:WikidataCatalog()
    suspend fun filmDetails(film:Film)= (justWatch?:JustWatchCatalog()).details(film)
    private var queryJob: Job?=null
    private var draftJob: Job?=null
    private val mutex=Mutex()
    init { reload() }
    fun reload()=viewModelScope.launch {
        loading=true;loadFailed=false;error=null
        try {
            val loaded=withContext(Dispatchers.IO){
                var p=repository.preferences()
                var j=repository.load()
                if(demo && !p.onboarding){j=DemoData.journal();p=Preferences(appearance="Dark",onboarding=true);repository.commit(j,p);repository.savePreferences(p)}
                var savedDraft=repository.draft()
                if(siteTest){
                    val localized=localCatalog!!
                    j=j.copy(films=j.films.map{localized.localizeFilm(it)})
                    savedDraft=savedDraft?.let{it.copy(film=localized.localizeFilm(it.film))}
                }
                val plans=repository.watchlist().let{list->if(siteTest)list.copy(entries=list.entries.map{it.copy(film=localCatalog!!.localizeFilm(it.film))})else list}
                Loaded(p,j,savedDraft,plans)
            }
            preferences=loaded.preferences
            journal=loaded.journal
            draft=loaded.draft
            watchlist=loaded.watchlist
            runCatching{withContext(Dispatchers.IO){WatchReminders.sync(getApplication(),Watchlist(),watchlist,demo)}}.onFailure{error="wl_save_failed"}
        }catch(e:Exception){loadFailed=true;error="w15"}finally{loading=false}
    }
    private data class Loaded(val preferences:Preferences,val journal:Journal,val draft:Draft?,val watchlist:Watchlist)
    fun refreshWatchlist()=viewModelScope.launch {
        if(loading || busy)return@launch
        try{watchlist=withContext(Dispatchers.IO){mutex.withLock{repository.watchlist().also{WatchReminders.sync(getApplication(),Watchlist(),it,demo)}}}}catch(_:Exception){error="wl_save_failed"}
    }
    fun updateWatchlist(transform:(Watchlist)->Watchlist,success:String?=null,onDone:()->Unit={}) {
        if(busy)return
        busy=true;error=null
        viewModelScope.launch {
            try {
                val result=withContext(Dispatchers.IO){mutex.withLock{
                    val old=repository.watchlist()
                    val next=repository.updateWatchlist(transform)
                    try{WatchReminders.sync(getApplication(),old,next,demo)}catch(e:Exception){
                        // Keep the previously confirmed plan when scheduling a change fails.
                        repository.updateWatchlist{old}
                        runCatching{WatchReminders.sync(getApplication(),next,old,demo)}
                        watchlist=old
                        throw e
                    }
                    next
                }}
                watchlist=result;notice=success;onDone()
            }catch(_:Exception){error="wl_save_failed"}finally{busy=false}
        }
    }
    fun addToWatchlist(film:Film,onDone:(String)->Unit) {
        val canonical=journal.films.find{it.sameIdentity(film)}?.enrichedWith(film)?:film
        updateWatchlist({it.add(canonical)},"wl_added"){onDone(watchlist.find(canonical)!!.film.id)}
    }
    fun search(query: String, year: Int?) {
        queryJob?.cancel()
        if(query.isBlank()){search=SearchState.Idle;return}
        search=SearchState.Loading
        queryJob=viewModelScope.launch {delay(400);search=try{withTimeout(30_000){catalog.search(query.trim(),year)}}catch(e:TimeoutCancellationException){SearchState.Unavailable}}
    }
    fun newDraft(film: Film, date: String?, edit: Viewing? = null) {
        updateDraft(Draft(film,edit ?: Viewing(filmId=film.id,date=date),edit!=null,edit?.updatedAt,journal.films.any{it.id==film.id}))
    }
    fun updateDraft(value: Draft) {draft=value;draftJob?.cancel();draftJob=viewModelScope.launch {delay(500);persistDraft()} }
    suspend fun persistDraft() {val d=draft;withContext(Dispatchers.IO){mutex.withLock{repository.putDraft(d)}}}
    fun flushDraft(){draftJob?.cancel();viewModelScope.launch{persistDraft()} }
    fun discardDraft(onDone: ()->Unit = {}) {draftJob?.cancel();viewModelScope.launch {try{withContext(Dispatchers.IO){mutex.withLock{repository.putDraft(null)}};draft=null;onDone()}catch(e:Exception){error="g19"}}}
    fun updatePreferences(value: Preferences) {viewModelScope.launch{try{withContext(Dispatchers.IO){repository.savePreferences(value)};preferences=value}catch(e:Exception){error="t18"}}}
    fun mutate(transform: (Journal)->Journal, clearDraft: Boolean = false, successKey: String?=null, failureKey: String?=null, watchTransform:((Watchlist)->Watchlist)?=null, onDone: ()->Unit = {}) {
        if(busy)return
        busy=true;error=null
        viewModelScope.launch {
            try {
                draftJob?.cancel()
                val next=withContext(Dispatchers.IO){mutex.withLock {
                    val n=transform(journal);val old=repository.watchlist();val plans=watchTransform?.invoke(old)
                    repository.commit(n,preferences,clearDraft,plans)
                    val scheduled=plans==null || runCatching{WatchReminders.sync(getApplication(),old,plans,demo)}.isSuccess
                    Triple(n,plans?:old,scheduled)
                }}
                journal=next.first;watchlist=next.second;if(clearDraft)draft=null;notice=successKey;if(!next.third)error="wl_save_failed";onDone()
            }catch(e:Exception){error=when(e){is BackupCodec.BackupException -> e.key;else -> if(e.message=="B36")"b36" else failureKey ?: if(clearDraft)"g19" else "b35"}}finally{busy=false}
        }
    }
    fun saveDraft(onDone: (String)->Unit) {
        val d=draft?:return
        if(d.needsReselection){error="e46";return}
        mutate({ current ->
            val film=current.films.find{it.id==d.entry.filmId}?.enrichedWith(d.film) ?: d.film
            if(d.existingFilm)require(current.films.any{it.id==film.id})
            if(d.editing)require(current.viewings.find{it.id==d.entry.id}?.updatedAt==d.baseUpdatedAt)
            current.save(film,d.entry.copy(updatedAt=Instant.now().toString()))
        },true,"e22",watchTransform={if(d.editing)it else it.afterViewing(d.film)}){onDone(d.entry.filmId)}
    }
    fun replaceBackup(backup: BackupCodec.Backup, onDone: ()->Unit) {
        mutate({backup.journal},true,"b23",failureKey="b24",watchTransform={backup.watchlist.copy(entries=backup.watchlist.entries.map{it.copy(reminderAt=null,notifiedAt=null)})}){
            updatePreferences(backup.preferences.copy(onboarding=true,lastBackup=null));onDone()
        }
    }
    fun clearAll(onDone: ()->Unit) {mutate({Journal()},true,watchTransform={Watchlist()}){updatePreferences(Preferences());repository.clearCache();onDone()} }
}
