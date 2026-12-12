package com.example.clivune.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.example.clivune.core.*
import com.example.clivune.catalog.*
import java.time.*

@Composable fun SearchScreen(vm:JournalViewModel,correct:Film?,initialQuery:String="",onFilm:(Film)->Unit,onManual:()->Unit){
    var query by rememberSaveable{mutableStateOf(initialQuery)}
    var year by rememberSaveable{mutableStateOf("")}
    val invalidYear=year.isNotBlank() && (year.toIntOrNull()==null || year.toInt() !in 1888..LocalDate.now().year+5)
    LaunchedEffect(query,year){if(!invalidYear && characters(query)<=120)vm.search(query,year.toIntOrNull())}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Heading(c(if(correct==null)"s01" else "s14"))
        if(vm.siteTest)Hint(c("jw_search_notice"))else if(vm.demo)Hint(c("demo_notice"))else Hint(c("catalog_notice"))
        if(correct!=null){FilmIdentity(correct);Hint(c("f11","count" to vm.journal.viewings.count{it.filmId==correct.id},"oldTitle" to correct.title,"newTitle" to c("s14")))}
        Field(query,{query=it},c("s02"),max=120,error=if(characters(query)>120)"e24" else null)
        if(query.isNotBlank())TextButton({query=""}){Text(c("s13"))}
        Field(year,{year=it},"${c("s03")} · ${c("g17")}",error=if(invalidYear)"m06"else null)
        if(!invalidYear && characters(query)<=120)when(val state=vm.search){
            SearchState.Idle->Hint(c("s05"))
            SearchState.Loading->{CircularProgressIndicator();Hint(c("g11"))}
            SearchState.Empty->{Section(c("s06"));Hint(c(if(vm.siteTest)"jw_empty"else "s07"))}
            SearchState.Offline->ErrorText("s08")
            SearchState.Unavailable->ErrorText("s09")
            SearchState.RateLimited->ErrorText("s10")
            SearchState.PageError->ErrorText("s12")
            is SearchState.Content->{Hint(c(if(state.films.firstOrNull()?.source=="justwatch")"jw_results"else if(state.origin==SearchOrigin.ONLINE)"online_results"else if(state.origin==SearchOrigin.LOCAL)"local_results"else "demo_notice"));state.films.forEach{film->Surface(onClick={onFilm(film)},shape=androidx.compose.foundation.shape.RoundedCornerShape(18.dp),color=MaterialTheme.colorScheme.surface){Column(Modifier.padding(10.dp)){FilmIdentity(film);if(film.source!="justwatch" || film.overview.isNotBlank())Hint(film.overview.ifBlank{c("s20")})}}}}
        }
        if(vm.search is SearchState.Unavailable || vm.search is SearchState.Offline || vm.search is SearchState.PageError || vm.search is SearchState.RateLimited)Secondary(c("g10")){vm.search(query,year.toIntOrNull())}
        if(correct==null)Secondary(c("s04"),onClick=onManual)
    }
}
@Composable fun ConfirmScreen(film:Film,existing:Film?,correcting:Boolean,viewings:Int,onLog:()->Unit,onHistory:()->Unit,onWatchlist:(()->Unit)?=null,inWatchlist:Boolean=false,busy:Boolean=false,loadingDetails:Boolean=false,detailsFailed:Boolean=false,onRetryDetails:()->Unit={}){
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
        Hint(c("s15"));Poster(film,Modifier.widthIn(max=188.dp).fillMaxWidth().align(Alignment.CenterHorizontally));Heading(film.title);Hint(film.year?.toString()?:c("g22"))
        if(loadingDetails){CircularProgressIndicator();Hint(c("jw_loading_details"))}
        if(detailsFailed){ErrorText("jw_details_failed");Secondary(c("g10"),onClick=onRetryDetails)}
        Text(film.overview.ifBlank{c("s20")});FilmFacts(film);CatalogCredit(film)
        if(existing!=null){Text(viewingCount(viewings));Secondary(c("s17"),onClick=onHistory)}
        Action(c(if(correcting)"f10"else "s16"),enabled=!busy,onClick=onLog)
        if(!correcting && onWatchlist!=null){Secondary(c(if(inWatchlist)"wl_open"else "wl_add"),Modifier.fillMaxWidth(),!busy,onWatchlist);JustWatchPanel(film){}}
    }
}
@Composable fun EditorScreen(vm:JournalViewModel,onChangeFilm:()->Unit,onSave:()->Unit){
    val draft=vm.draft ?: return
    val entry=draft.entry
    var more by rememberSaveable(entry.id){mutableStateOf(entry.setting!=null || entry.mood!=null || entry.note.isNotBlank() || entry.companions.isNotBlank())}
    val context=LocalContext.current
    fun update(e:Viewing){vm.error=null;vm.updateDraft(draft.copy(entry=e))}
    val future=entry.date?.let{LocalDate.parse(it)>LocalDate.now()}==true
    val thoughtError=characters(entry.thought)>120
    val companionError=characters(entry.companions)>80
    val noteError=characters(entry.note)>2000
    val limit=!draft.editing && vm.journal.viewings.size>=10000
    Column(Modifier.fillMaxSize().imePadding()){
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            FilmIdentity(draft.film,action=if(!draft.editing)({TextButton(onChangeFilm){Text(c("e25"),style=MaterialTheme.typography.labelSmall)}})else null)
            Section(c("e03"));Secondary(dateLabel(entry.date)?:c("g20"),enabled=entry.date!=null){
                val date=entry.date?.let{LocalDate.parse(it)}?:LocalDate.now()
                DatePickerDialog(context,{_,y,m,d->update(entry.copy(date=LocalDate.of(y,m+1,d).toString()))},date.year,date.monthValue-1,date.dayOfMonth).apply{datePicker.maxDate=System.currentTimeMillis()}.show()
            }
            Toggle(c("e04"),entry.date==null){update(entry.copy(date=if(it)null else LocalDate.now().toString()))}
            if(future)ErrorText("e23")
            RatingSelector(entry.rating){update(entry.copy(rating=it))}
            Field(entry.thought,{update(entry.copy(thought=it))},c("e05"),placeholder=c("e06"),max=120,error=if(thoughtError)"e24"else null,multiline=true)
            Secondary(c("e07")){more=!more}
            if(more){
                Section(c("e08"));ChoiceRow(settings,entry.setting){update(entry.copy(setting=it))}
                Section(c("e12"));ChoiceRow(moods,entry.mood){update(entry.copy(mood=it))}
                TextButton({update(entry.copy(setting=null,mood=null))}){Text(c("e38"))}
                Field(entry.companions,{update(entry.copy(companions=it))},c("e18"),placeholder=c("e19"),max=80,error=if(companionError)"e24"else null)
                Field(entry.note,{update(entry.copy(note=it))},c("e20"),max=2000,error=if(noteError)"e24"else null,multiline=true)
            }
            if(draft.needsReselection){ErrorText("e46");Secondary(c("e45"),onClick=onChangeFilm)}
            if(limit)ErrorText("b36")
            Spacer(Modifier.height(12.dp))
        }
        Surface(color=MaterialTheme.colorScheme.background,shadowElevation=8.dp){Box(Modifier.padding(horizontal=20.dp,vertical=12.dp)){Action(c(if(vm.busy)"g13"else "e21"),enabled=!vm.busy && !future && !thoughtError && !noteError && !companionError && !limit && !draft.needsReselection,onClick=onSave)}}
    }
}
@Composable fun ManualScreen(edit:Film?,onSubmit:(Film)->Unit){
    var title by rememberSaveable(edit?.id){mutableStateOf(edit?.title?:"")}
    var year by rememberSaveable(edit?.id){mutableStateOf(edit?.year?.toString()?:"")}
    var attempted by rememberSaveable{mutableStateOf(false)}
    val titleFocus=remember{FocusRequester()};val yearFocus=remember{FocusRequester()}
    val badTitle=title.isBlank() || characters(title.trim())>120
    val badYear=year.isNotBlank() && (year.toIntOrNull()==null || year.toInt() !in 1888..LocalDate.now().year+5)
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
        Hint(c("m02"))
        Field(title,{title=it},c("m03"),modifier=Modifier.focusRequester(titleFocus),max=120,error=if(attempted && badTitle)"m05"else null)
        Field(year,{year=it},"${c("s03")} · ${c("g17")}",modifier=Modifier.focusRequester(yearFocus),error=if(attempted && badYear)"m06"else null)
        Poster(Film(title=title.ifBlank{c("m03")},year=year.toIntOrNull()),Modifier.width(138.dp).align(Alignment.CenterHorizontally))
        Action(c(if(edit==null)"m04"else "m11")){attempted=true;if(badTitle)titleFocus.requestFocus()else if(badYear)yearFocus.requestFocus();if(!badTitle && !badYear)onSubmit((edit?:Film(title=title.trim())).copy(title=title.trim(),year=year.toIntOrNull(),updatedAt=java.time.Instant.now().toString()))}
    }
}
