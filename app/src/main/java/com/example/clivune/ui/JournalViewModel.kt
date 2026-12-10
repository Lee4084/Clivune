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

class JournalViewModel(app: Application, val demo: Boolean, val siteTest:Boolean=com.example.clivune.BuildConfig.DEBUG && !demo): AndroidViewModel(app) {
    val repository=JournalRepository(app,demo)
    var journal by mutableStateOf(Journal()); private set
    var preferences by mutableStateOf(Preferences()); private set
    var draft by mutableStateOf<Draft?>(null); private set
    var loadFailed by mutableStateOf(false); private set
    var loading by mutableStateOf(true); private set
    var busy by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null)
    var notice by mutableStateOf<String?>(null)
    var search by mutableStateOf<SearchState>(SearchState.Idle); private set
    private val catalog: CatalogProvider=if(siteTest)SiteTestCatalog(app) else if(demo)FictionalCatalog() else WikidataCatalog()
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
                    val localized=catalog as SiteTestCatalog
                    j=j.copy(films=j.films.map{localized.localizeFilm(it)})
                    savedDraft=savedDraft?.let{it.copy(film=localized.localizeFilm(it.film))}
                }
                Triple(p,j,savedDraft)
            }
            preferences=loaded.first
            journal=loaded.second
            draft=loaded.third
        }catch(e:Exception){loadFailed=true;error="w15"}finally{loading=false}
    }
    fun search(query: String, year: Int?) {
        queryJob?.cancel()
        if(query.isBlank()){search=SearchState.Idle;return}
        search=SearchState.Loading
        queryJob=viewModelScope.launch {delay(400);search=try{withTimeout(30_000){catalog.search(query.trim(),year)}}catch(e:TimeoutCancellationException){SearchState.Offline}}
    }
    fun newDraft(film: Film, date: String?, edit: Viewing? = null) {
        updateDraft(Draft(film,edit ?: Viewing(filmId=film.id,date=date),edit!=null,edit?.updatedAt,journal.films.any{it.id==film.id}))
    }
    fun updateDraft(value: Draft) {draft=value;draftJob?.cancel();draftJob=viewModelScope.launch {delay(500);persistDraft()} }
    suspend fun persistDraft() {val d=draft;withContext(Dispatchers.IO){mutex.withLock{repository.putDraft(d)}}}
    fun flushDraft(){draftJob?.cancel();viewModelScope.launch{persistDraft()} }
    fun discardDraft(onDone: ()->Unit = {}) {draftJob?.cancel();viewModelScope.launch {try{withContext(Dispatchers.IO){mutex.withLock{repository.putDraft(null)}};draft=null;onDone()}catch(e:Exception){error="g19"}}}
    fun updatePreferences(value: Preferences) {viewModelScope.launch{try{withContext(Dispatchers.IO){repository.savePreferences(value)};preferences=value}catch(e:Exception){error="t18"}}}
    fun mutate(transform: (Journal)->Journal, clearDraft: Boolean = false, successKey: String?=null, failureKey: String?=null, onDone: ()->Unit = {}) {
        if(busy)return
        busy=true;error=null
        viewModelScope.launch {
            try {
                draftJob?.cancel()
                val next=withContext(Dispatchers.IO){mutex.withLock {val n=transform(journal);repository.commit(n,preferences,clearDraft);n}}
                journal=next;if(clearDraft)draft=null;notice=successKey;onDone()
            }catch(e:Exception){error=when(e){is BackupCodec.BackupException -> e.key;else -> if(e.message=="B36")"b36" else failureKey ?: if(clearDraft)"g19" else "b35"}}finally{busy=false}
        }
    }
    fun saveDraft(onDone: (String)->Unit) {
        val d=draft?:return
        if(d.needsReselection){error="e46";return}
        mutate({ current ->
            val film=current.films.find{it.id==d.entry.filmId} ?: d.film
            if(d.existingFilm)require(current.films.any{it.id==film.id})
            if(d.editing)require(current.viewings.find{it.id==d.entry.id}?.updatedAt==d.baseUpdatedAt)
            current.save(film,d.entry.copy(updatedAt=Instant.now().toString()))
        },true,"e22"){onDone(d.entry.filmId)}
    }
    fun replaceBackup(backup: BackupCodec.Backup, onDone: ()->Unit) {
        mutate({backup.journal},true,"b23",failureKey="b24"){
            updatePreferences(backup.preferences.copy(onboarding=true,lastBackup=null));onDone()
        }
    }
    fun clearAll(onDone: ()->Unit) {mutate({Journal()},true){updatePreferences(Preferences());repository.clearCache();onDone()} }
}
