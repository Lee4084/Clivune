package com.example.clivune.ui

import android.content.Intent
import com.example.clivune.catalog.FilmSelectionState
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.clivune.core.*
import com.example.clivune.data.*
import com.example.clivune.ui.theme.*
import kotlinx.coroutines.*
import java.io.File
import java.time.*

@Composable fun ClivuneApp(vm:JournalViewModel,previewPage:String?=null,initialPlanId:String?=null){
    val context=LocalContext.current
    val scope=rememberCoroutineScope()
    val screenStates=rememberSaveableStateHolder()
    val wallScroll=rememberScrollState()
    var wallOffset by rememberSaveable{mutableIntStateOf(0)}
    var stack by rememberSaveable{mutableStateOf(listOf("P02"))}
    var initialized by rememberSaveable{mutableStateOf(false)}
    val route=stack.last();val page=route.substringBefore(':');val routeId=route.substringAfter(':',"")
    var monthText by rememberSaveable{mutableStateOf(if(vm.demo)"2026-11"else YearMonth.now().toString())}
    val month=YearMonth.parse(monthText)
    var filter by rememberSaveable{mutableStateOf(Filter())}
    var candidateJson by rememberSaveable{mutableStateOf(FilmSelectionState.encode(DemoData.films.first()))}
    val candidate=remember(candidateJson){FilmSelectionState.decode(candidateJson)}
    var detailLoading by remember{mutableStateOf(false)}
    var detailFailed by remember{mutableStateOf(false)}
    var detailAttempt by remember{mutableIntStateOf(0)}
    LaunchedEffect(page,candidate.id,detailAttempt){
        detailFailed=false;detailLoading=false
        if(page=="P04" && candidate.source=="justwatch" && candidate.details?.complete!=true){
            detailLoading=true
            try{val complete=withTimeout(30_000){vm.filmDetails(candidate)};candidateJson=FilmSelectionState.encode(complete)}
            catch(e:CancellationException){if(e is TimeoutCancellationException)detailFailed=true else throw e}
            catch(_:Exception){detailFailed=true}
            finally{detailLoading=false}
        }
    }
    var correctId by rememberSaveable{mutableStateOf<String?>(null)}
    var titleEditId by rememberSaveable{mutableStateOf<String?>(null)}
    var planning by rememberSaveable{mutableStateOf(false)}
    var dateSeed by rememberSaveable{mutableStateOf<String?>(LocalDate.now().toString())}
    var modal by rememberSaveable{mutableStateOf<String?>(null)}
    var modalTarget by rememberSaveable{mutableStateOf("")}
    var pending by remember{mutableStateOf<()->Unit>({})}
    var manualCandidate by remember{mutableStateOf<Film?>(null)}
    var restore by remember{mutableStateOf<BackupCodec.Backup?>(null)}
    var transferBusy by remember{mutableStateOf(false)}
    var transferPath by rememberSaveable{mutableStateOf<String?>(null)}
    var transferKind by rememberSaveable{mutableStateOf("backup")}
    val busy=vm.busy || transferBusy
    fun clearScreenStates(){wallOffset=0;scope.launch{wallScroll.scrollTo(0)};(1..16).forEach{screenStates.removeState("P"+it.toString().padStart(2,'0'))}}
    fun push(r:String){
        if(page=="P02")wallOffset=wallScroll.value
        if(r.startsWith("P07:"))screenStates.removeState("P07")
        if(r.startsWith("P08:"))screenStates.removeState("P08")
        if(r.startsWith("P16:"))screenStates.removeState("P16")
        if(r=="P06" && page=="P07")screenStates.removeState("P06")
        if(r=="P03" && page=="P07"){screenStates.removeState("P03");vm.search("",null)}
        stack=stack+r;vm.error=null
    }
    fun root(r:String){if(page=="P02" && r!="P02")wallOffset=wallScroll.value;stack=listOf(r);vm.error=null}
    fun filmRoute(id:String){screenStates.removeState("P07");stack=listOf(stack.first().takeIf{it in listOf("P02","P09","P11")}?:"P02","P07:$id")}
    fun guarded(variant:String="M02Conflict",action:()->Unit){if(vm.draft==null)action()else{pending=action;modal=variant}}
    fun guardAffected(ids:Set<String>,action:()->Unit){if(vm.draft?.entry?.filmId in ids)guarded(action=action)else action()}
    fun openAdd(date:String?=LocalDate.now().toString(),forWatchlist:Boolean=false){guarded("M02New"){screenStates.removeState("P03");screenStates.removeState("P06");vm.search("",null);dateSeed=date;correctId=null;titleEditId=null;planning=forWatchlist;push("P03")}}
    fun begin(film:Film,event:Viewing?=null){screenStates.removeState("P05");vm.newDraft(film,dateSeed,event);push("P05")}
    fun selectFilm(film:Film){candidateJson=FilmSelectionState.encode(film);push("P04")}
    fun resolvedCandidate():Film=vm.journal.films.find{it.source==candidate.source && it.providerId!=null && it.providerId==candidate.providerId}?.enrichedWith(candidate)?:candidate
    fun resumeDraft(){
        val draft=vm.draft?:return
        val current=vm.journal.viewings.find{it.id==draft.entry.id}
        val film=vm.journal.films.find{it.id==(current?.filmId?:draft.entry.filmId)}
        when{
            draft.needsReselection->{modal="M02MissingFilm"}
            draft.editing && current==null->{modal="M02MissingEntry"}
            draft.existingFilm && film==null->{modal="M02MissingFilm"}
            draft.editing && current?.updatedAt!=draft.baseUpdatedAt->{modal="M02Changed"}
            else->{vm.updateDraft(draft.copy(film=film?:draft.film,entry=draft.entry.copy(filmId=film?.id?:draft.entry.filmId)));modal=null;if(page!="P05")push("P05")}
        }
    }
    fun back(){if(page=="P05"){pending={stack=stack.dropLast(1).ifEmpty{listOf("P02")}};modal="M02Leave";vm.flushDraft()}else if(stack.size>1){stack=stack.dropLast(1);vm.error=null}}
    fun save(){
        val d=vm.draft?:return
        if(d.editing && vm.journal.viewings.find{it.id==d.entry.id}?.updatedAt!=d.baseUpdatedAt){modal="M02Changed";return}
        if(!d.editing && d.entry.date!=null && vm.journal.viewings.any{it.filmId==d.entry.filmId && it.date==d.entry.date})modal="M03"
        else vm.saveDraft{filmRoute(it)}
    }
    val owner=LocalLifecycleOwner.current
    DisposableEffect(owner){val observer=LifecycleEventObserver{_,event->if(event==Lifecycle.Event.ON_STOP)vm.flushDraft() else if(event==Lifecycle.Event.ON_RESUME)vm.refreshWatchlist()};owner.lifecycle.addObserver(observer);onDispose{owner.lifecycle.removeObserver(observer);vm.flushDraft()}}
    LaunchedEffect(vm.loading){if(!vm.loading && !initialized && vm.error==null){initialized=true;stack=if(!vm.preferences.onboarding)listOf("P01")else if(previewPage!=null && vm.demo){
        when(previewPage){"P07"->listOf("P02","P07:${DemoData.films.first().id}");"P08"->listOf("P02","P08:${DemoData.journal().viewings[1].id}");"P05"->{vm.newDraft(DemoData.films.first(),LocalDate.now().toString());listOf("P02","P05")};"P04"->listOf("P02","P03","P04");"P15"->listOf("P02","P15");else->listOf(previewPage)}
    }else listOf("P02");if(initialPlanId!=null && vm.preferences.onboarding)stack=listOf("P02","P15","P16:$initialPlanId")}}
    LaunchedEffect(page,vm.loading){
        if(page=="P02" && !vm.loading && wallOffset>0){
            repeat(2){withFrameNanos{}}
            wallScroll.scrollTo(wallOffset)
        }
    }
    BackHandler(enabled=modal==null && (stack.size>1 || page=="P05")){back()}

    // SAF callbacks are silent on cancellation; success is emitted only after completed I/O.
    val saveDocument=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")){uri->
        if(uri!=null){transferBusy=true;scope.launch{
            try{withContext(Dispatchers.IO){val source=File(transferPath?:error("missing"));context.contentResolver.openOutputStream(uri,"wt")!!.use{out->source.inputStream().use{it.copyTo(out)}};context.contentResolver.openInputStream(uri)!!.use{BackupCodec.read(it)}};vm.notice="b25";vm.updatePreferences(vm.preferences.copy(lastBackup=Instant.now().toString()))}
            catch(e:Exception){withContext(Dispatchers.IO){runCatching{android.provider.DocumentsContract.deleteDocument(context.contentResolver,uri)}};vm.error="b26"}
            finally{transferPath?.let{File(it).delete()};transferPath=null;transferBusy=false}
        }}else{transferPath?.let{File(it).delete()};transferPath=null}
    }
    val saveImage=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")){uri->
        if(uri!=null){transferBusy=true;scope.launch{try{withContext(Dispatchers.IO){context.contentResolver.openOutputStream(uri,"wt")!!.use{out->File(transferPath?:error("missing")).inputStream().use{it.copyTo(out)}}};vm.notice="c10"}catch(e:Exception){withContext(Dispatchers.IO){runCatching{android.provider.DocumentsContract.deleteDocument(context.contentResolver,uri)}};vm.error="c11"}finally{transferPath?.let{File(it).delete()};transferPath=null;transferBusy=false}}}else{transferPath?.let{File(it).delete()};transferPath=null}
    }
    val openDocument=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null){transferBusy=true;scope.launch{try{
            restore=withContext(Dispatchers.IO){context.contentResolver.openInputStream(uri)!!.use{BackupCodec.read(it)}};modal="M08"
        }catch(e:Exception){vm.error=if(e is BackupCodec.BackupException)e.key else "b34"}finally{transferBusy=false}}}
    }
    fun exportBackup(){
        modal=null;transferBusy=true;val snapshot=vm.journal;val preferences=vm.preferences;val plans=vm.watchlist
        scope.launch{try{val file=withContext(Dispatchers.IO){File.createTempFile("clivune-backup", ".json",context.cacheDir).also{f->f.outputStream().use{BackupCodec.write(it,snapshot,preferences,plans)};f.inputStream().use{BackupCodec.read(it)}}};transferPath=file.absolutePath;transferKind="backup";saveDocument.launch("Clivune-${LocalDate.now()}.json")}
        catch(e:Exception){vm.error="b26"}finally{transferBusy=false}}
    }
    fun outputCard(bitmap:Bitmap,share:Boolean){
        transferBusy=true
        scope.launch{try{
            val file=withContext(Dispatchers.IO){val dir=File(context.cacheDir,"share").apply{mkdirs()};dir.listFiles()?.filter{it.lastModified()<System.currentTimeMillis()-86400000L}?.forEach{it.delete()};File.createTempFile("Clivune-", ".png",dir).also{f->f.outputStream().use{require(bitmap.compress(Bitmap.CompressFormat.PNG,100,it))}}}
            if(share){val uri=FileProvider.getUriForFile(context,context.packageName+".files",file);val intent=Intent(Intent.ACTION_SEND).apply{type="image/png";putExtra(Intent.EXTRA_STREAM,uri);clipData=android.content.ClipData.newUri(context.contentResolver,"Clivune",uri);addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)};context.startActivity(Intent.createChooser(intent,copy(context,"c07")))}else{transferPath=file.absolutePath;transferKind="image";saveImage.launch("Clivune-$month.png")}
        }catch(e:Exception){vm.error=if(share)"c09"else "c11"}finally{transferBusy=false}}
    }
    val main=page in listOf("P02","P09","P11")
    val activeFilm=vm.journal.films.find{it.id==routeId}
    val activeEvent=vm.journal.viewings.find{it.id==routeId}
    val targetFilm=vm.journal.films.find{it.id==modalTarget}
    val targetEvent=vm.journal.viewings.find{it.id==modalTarget}
    ClivuneTheme(vm.preferences.appearance){
        Scaffold(containerColor=MaterialTheme.colorScheme.background,
            topBar={if(page!="P01")Surface(color=MaterialTheme.colorScheme.background){Row(Modifier.statusBarsPadding().fillMaxWidth().padding(horizontal=12.dp),verticalAlignment=Alignment.CenterVertically){if(!main){IconAction("back",c("g07")){back()};Text(c(when(page){"P03"->if(correctId==null)"s01"else "s14";"P04"->"confirmation_title";"P05"->if(vm.draft?.editing==true)"e02"else "e01";"P06"->if(titleEditId==null)"m01"else "m10";"P07"->"journal_title";"P08"->"memory_title";"P10"->"c01";"P12"->"b01";"P13"->"g05";"P15","P16"->"wl_title";else->when(routeId){"Help"->"t07";"Data & credits"->"t06";else->"i06"}}),style=MaterialTheme.typography.labelLarge)}else Text(c(when(page){"P02"->"g02";"P09"->"r01";else->"g03"}),style=MaterialTheme.typography.labelLarge,modifier=Modifier.weight(1f).padding(start=8.dp));if(main)IconAction("settings",c("g05")){push("P13")}else Spacer(Modifier.weight(1f))}}},
            bottomBar={if(main)NavigationBar(containerColor=MaterialTheme.colorScheme.surface){listOf(Triple("P02","g02","wall"),Triple("P11","g03","diary"),Triple("P09","g04","recap")).forEach{(r,label,icon)->NavigationBarItem(selected=page==r,onClick={root(r)},icon={Mark(icon,color=if(page==r)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)},label={Text(c(label))},colors=NavigationBarItemDefaults.colors(selectedTextColor=MaterialTheme.colorScheme.primary,selectedIconColor=MaterialTheme.colorScheme.primary))}}}
        ){insets->Column(Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets)){
            if(vm.error!=null)Surface(color=MaterialTheme.colorScheme.errorContainer){Column(Modifier.fillMaxWidth().padding(12.dp)){ErrorText(vm.error!!);TextButton({vm.error=null}){Text(c("g09"))}}}
            if(vm.notice!=null)Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant).padding(horizontal=16.dp),verticalAlignment=Alignment.CenterVertically){Text(c(vm.notice!!),Modifier.weight(1f).semantics{liveRegion=LiveRegionMode.Polite});TextButton({vm.notice=null}){Text(c("g16"))}}
            if(vm.loading)Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){CircularProgressIndicator()}
            else if(vm.loadFailed){Column(Modifier.padding(20.dp)){Secondary(c("g10")){vm.reload()}}}
            else screenStates.SaveableStateProvider(page){when(page){
                "P01"->WelcomeScreen({vm.updatePreferences(vm.preferences.copy(onboarding=true));root("P02")},{push("P14:Privacy")})
                "P02"->WallScreen(vm,filter,wallScroll,{modal="M01"},{filter=Filter()},{push("P07:${it.id}")},{openAdd()},{resumeDraft()},{push("P15")})
                "P03"->SearchScreen(vm,vm.journal.films.find{it.id==correctId},onFilm={selectFilm(it)},onManual={titleEditId=null;push("P06")})
                "P04"->{val existing=vm.journal.films.find{it.source==candidate.source && it.providerId!=null && it.providerId==candidate.providerId};ConfirmScreen(candidate,existing,correctId!=null,vm.journal.viewings.count{it.filmId==existing?.id},{if(correctId!=null){modalTarget=correctId!!;guardAffected(setOf(modalTarget,resolvedCandidate().id)){modal="M06"}}else{val film=resolvedCandidate();if(vm.draft!=null){val d=vm.draft!!;vm.updateDraft(d.copy(film=film,entry=d.entry.copy(filmId=film.id),existingFilm=vm.journal.films.any{it.id==film.id},needsReselection=false));push("P05")}else begin(film)}},{existing?.let{push("P07:${it.id}")}},{vm.addToWatchlist(candidate){push("P16:$it")}},vm.watchlist.find(candidate)!=null,vm.busy || detailLoading,detailLoading,detailFailed,{detailAttempt++})}
                "P05"->EditorScreen(vm,{correctId=null;push("P03")},{save()})
                "P06"->ManualScreen(vm.journal.films.find{it.id==titleEditId}){film->
                    manualCandidate=film
                    val duplicate=vm.journal.films.any{it.id!=titleEditId && it.title.trim().equals(film.title.trim(),true) && it.year==film.year}
                    if(duplicate)modal="M05"else if(titleEditId!=null){vm.mutate({it.copy(films=it.films.map{f->if(f.id==film.id)film else f})},successKey="f14"){filmRoute(film.id)}}else if(planning){selectFilm(film)}else if(vm.draft!=null){val d=vm.draft!!;vm.updateDraft(d.copy(film=film,entry=d.entry.copy(filmId=film.id),existingFilm=false,needsReselection=false));push("P05")}else begin(film)
                }
                "P07"->if(activeFilm!=null)FilmJournalScreen(vm,activeFilm,{push("P08:${it.id}")},{dateSeed=LocalDate.now().toString();guarded("M02New"){begin(activeFilm)}},{modalTarget=activeFilm.id;modal="Options"})
                "P08"->if(activeEvent!=null){val film=vm.journal.films.first{it.id==activeEvent.filmId};MemoryScreen(film,activeEvent,{push("P07:${film.id}")},{guarded("M02New"){begin(film,activeEvent)}},{modalTarget=activeEvent.id;guardAffected(setOf(activeEvent.filmId)){modal="M04V"}})}
                "P09"->RecapScreen(vm,month,{modal="M07"},{monthText=it.toString()},{push("P07:${it.id}")},{push("P08:${it.id}")},{openAdd()},{push("P10")},{root("P11")})
                "P10"->RecapCardScreen(vm,month,busy,{outputCard(it,false)},{outputCard(it,true)})
                "P11"->DiaryScreen(vm,month,{modal="M07"},{monthText=it.toString()},{push("P08:${it.id}")},{modal="M10"},{openAdd(it)})
                "P12"->DataScreen(vm,busy,{modal="M09Export"},{guarded{openDocument.launch(arrayOf("application/json","text/plain","application/octet-stream"))}},{modal="M09Cache"},{guarded{modal="M09Delete"}},{push("P07:${it.id}")})
                "P13"->SettingsScreen(vm,{push("P12")},{push("P14:$it")},{push("P07:${it.id}")},{push("P15")})
                "P14"->InfoScreen(routeId.ifBlank{"Privacy"},{vm.error="t17"}){stack=stack.dropLast(1)+"P14:$it"}
                "P15"->WatchlistScreen(vm,{push("P16:$it")},{openAdd(forWatchlist=true)})
                "P16"->{val plan=vm.watchlist.entries.find{it.film.id==routeId};if(plan!=null)WatchPlanScreen(vm,plan,{dateSeed=LocalDate.now().toString();guarded("M02New"){begin(vm.journal.films.find{it.sameIdentity(plan.film)}?:plan.film)}},{back()})else Column(Modifier.padding(20.dp)){Hint(c("wl_missing"));Secondary(c("wl_title")){root("P15")}}}
            }}
        }}
        if(modal!=null){
            ClivuneModal(modal!!,vm,filter,month,manualCandidate,targetFilm,targetEvent,candidate,restore,busy,
                onDismiss={modal=null},onFilter={filter=it;modal=null},onMonth={monthText=it.toString();modal=null},
                onResume={resumeDraft()},onKeep={modal=null;vm.flushDraft();pending()},
                onDiscard={val action=if(modal in listOf("M02MissingFilm","M02MissingEntry"))({root("P02")})else pending;vm.discardDraft{modal=null;action()}},
                onDraftNew={val d=vm.draft?:return@ClivuneModal;val current=vm.journal.viewings.find{it.id==d.entry.id};val f=if(modal=="M02MissingEntry" || modal=="M02MissingFilm")null else vm.journal.films.find{it.id==(current?.filmId?:d.entry.filmId)};vm.updateDraft(d.asNew(f));modal=null;if(f!=null)push("P05")else{correctId=null;push("P03")}},
                onLoadCurrent={vm.draft?.let{d->vm.journal.viewings.find{it.id==d.entry.id}?.let{v->val f=vm.journal.films.first{it.id==v.filmId};vm.newDraft(f,v.date,v);modal=null;if(page!="P05")push("P05")}}},
                onSameSave={modal=null;vm.saveDraft{filmRoute(it)}},onSameView={val d=vm.draft;val existing=vm.journal.viewings.filter{it.filmId==d?.entry?.filmId && it.date==d?.entry?.date}.sortedWith(eventOrder).firstOrNull();modal=null;if(existing!=null)push("P08:${existing.id}")},
                onDelete={val m=modal;val f=if(m=="M04V")targetEvent?.filmId else targetFilm?.id;vm.mutate({if(m=="M04V")it.deleteViewing(modalTarget)else it.deleteFilm(modalTarget)},successKey=if(m=="M04V")"f15"else "f16"){modal=null;if(f!=null && vm.journal.films.any{it.id==f})filmRoute(f)else root("P02")}},
                onManual={film->modal=null;if(titleEditId!=null){vm.mutate({it.copy(films=it.films.map{f->if(f.id==film.id)film else f})},successKey="f14"){filmRoute(film.id)}}else if(planning){selectFilm(film)}else if(vm.draft!=null){val d=vm.draft!!;vm.updateDraft(d.copy(film=film,entry=d.entry.copy(filmId=film.id),existingFilm=vm.journal.films.any{it.id==film.id},needsReselection=false));push("P05")}else begin(film)},
                editingTitle=titleEditId!=null,
                onMatch={val film=resolvedCandidate();guardAffected(setOf(modalTarget,film.id)){vm.mutate({it.match(modalTarget,film)},successKey="f14",failureKey="f20"){modal=null;correctId=null;filmRoute(film.id)}}},
                onRestore={if(restore?.journal?.viewings?.isEmpty()==true && restore?.watchlist?.entries?.isEmpty()==true && modal!="M08Empty")modal="M08Empty"else restore?.let{vm.replaceBackup(it){modal=null;restore=null;clearScreenStates();filter=Filter();monthText=YearMonth.now().toString();root("P12")}}},
                onExport={exportBackup()},onCache={modal=null;scope.launch{try{withContext(Dispatchers.IO){vm.repository.clearCache()};vm.notice="b29"}catch(e:Exception){vm.error="b35"}}},onClearAll={vm.clearAll{modal=null;clearScreenStates();filter=Filter();monthText=YearMonth.now().toString();root("P01")}},
                onUndated={modal=null;push("P08:${it.id}")},onAddUndated={modal=null;openAdd(null)},
                onOption={option->modal=null;when(option){"edit"->guardAffected(setOf(modalTarget)){titleEditId=modalTarget;push("P06")};"match"->guardAffected(setOf(modalTarget)){correctId=modalTarget;push("P03")};"delete"->guardAffected(setOf(modalTarget)){modal="M04F"}}})
        }
    }
}
