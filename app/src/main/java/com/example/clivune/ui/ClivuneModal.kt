package com.example.clivune.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.example.clivune.core.*
import com.example.clivune.data.*
import java.time.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun ClivuneModal(
    kind:String,vm:JournalViewModel,filter:Filter,month:YearMonth,manual:Film?,film:Film?,event:Viewing?,candidate:Film,backup:BackupCodec.Backup?,busy:Boolean,
    onDismiss:()->Unit,onFilter:(Filter)->Unit,onMonth:(YearMonth)->Unit,onResume:()->Unit,onKeep:()->Unit,onDiscard:()->Unit,onDraftNew:()->Unit,onLoadCurrent:()->Unit,
    onSameSave:()->Unit,onSameView:()->Unit,onDelete:()->Unit,onManual:(Film)->Unit,editingTitle:Boolean,onMatch:()->Unit,onRestore:()->Unit,onExport:()->Unit,onCache:()->Unit,onClearAll:()->Unit,onUndated:(Viewing)->Unit,onAddUndated:()->Unit,onOption:(String)->Unit
){
    var temp by remember(kind){mutableStateOf(filter)}
    var period by remember(kind){mutableStateOf(if(filter.month!=null)"Month"else if(filter.year!=null)"Year"else "All time")}
    var periodValue by remember(kind){mutableStateOf(filter.month?.toString()?:filter.year?.toString()?:month.toString())}
    var selectedMonth by remember(kind){mutableStateOf(month)}
    var selectedDuplicate by remember(kind){mutableStateOf<String?>(null)}
    val duplicates=vm.journal.films.filter{manual!=null && it.id!=(if(editingTitle)manual.id else "") && it.title.trim().equals(manual.title.trim(),true) && it.year==manual.year}
    val title=when(kind){
        "M01"->c("w03");"M03"->c("e30");"M04V"->c("f06");"M04F"->c("f05");"M05"->c("m07");"M06"->c("f10");"M07"->c("d09");"M08","M08Empty"->c("b15");"M09Export"->c("b02");"M09Cache"->c("b04");"M09Delete"->c("b05");"M10"->c("d05");"Options"->c("g29");else->c("e30")
    }
    val content: @Composable ()->Unit = {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(horizontal=24.dp).padding(bottom=24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Heading(title)
            when(kind){
                "M01"->{
                    ChoiceRow(listOf(c("w02"),c("period_year"),c("period_month")),period){period=it;periodValue=if(it=="Year")month.year.toString()else month.toString()}
                    if(period!="All time")Field(periodValue,{periodValue=it},if(period=="Year")c("period_year")else c("d09"),placeholder=if(period=="Year")"2026"else "2026-11")
                    Section(c("g26"));ChoiceRow(listOf(c("w10"),"1","2","3","4","5",c("g21")),if(temp.unrated)c("g21")else temp.rating?.toString()?:c("w10")){temp=temp.copy(rating=it.toIntOrNull(),unrated=it=="Not rated")}
                    Toggle(c("w11"),temp.favorites){temp=temp.copy(favorites=it)}
                    val valid=when(period){"Year"->periodValue.toIntOrNull()?.let{it in 1..LocalDate.now().year}==true;"Month"->runCatching{YearMonth.parse(periodValue)<=YearMonth.now()}.getOrDefault(false);else->true}
                    Action(c("w12"),enabled=valid){onFilter(temp.copy(month=if(period=="Month")YearMonth.parse(periodValue)else null,year=if(period=="Year")periodValue.toInt()else null))}
                    Secondary(c("w13")){temp=Filter();period="All time";periodValue=month.toString()}
                }
                "M02Leave"->{Hint(c("e31"));Action(c("e27"),onClick=onKeep);Secondary(c("e28"),onClick=onDiscard);Secondary(c("e29"),onClick=onDismiss)}
                "M02New"->{Hint(c("e30"));Action(c("e26"),onClick=onResume);Secondary(c("e32"),onClick=onDiscard)}
                "M02Conflict"->{Hint(c("e41"));Action(c("e26"),onClick=onResume);Secondary(c("e40"),onClick=onDiscard)}
                "M02Changed"->{Hint(c("e42"));Action(c("e43"),onClick=onLoadCurrent);Secondary(c("e44"),onClick=onDraftNew)}
                "M02MissingFilm","M02MissingEntry"->{Hint(c(if(kind=="M02MissingFilm")"e46"else "e36"));Action(c("e45"),onClick=onDraftNew);Secondary(c("e28"),onClick=onDiscard)}
                "M03"->{val draft=vm.draft;val existing=vm.journal.viewings.filter{it.filmId==draft?.entry?.filmId && it.date==draft?.entry?.date}.sortedWith(eventOrder).firstOrNull();Hint(c("e33","date" to (dateLabel(draft?.entry?.date)?:c("g20"))));if(existing!=null){RatingLabel(existing.rating);if(existing.thought.isNotBlank())Text(existing.thought)};Action(c("e35"),enabled=!busy,onClick=onSameSave);Secondary(c("e34"),onClick=onSameView)}
                "M04V","M04F"->{
                    if(kind=="M04F" && film!=null)Text(c("f09","count" to vm.journal.viewings.count{it.filmId==film.id}))
                    if(kind=="M04V" && event!=null){Text(dateLabel(event.date)?:c("g20"));if(vm.journal.viewings.count{it.filmId==event.filmId}==1)Text(c("f08"))}
                    Text(c("f07"));Action(c("g14"),enabled=!busy,danger=true,onClick=onDelete)
                }
                "M05"->{
                    Hint(c("m07"))
                    if(!editingTitle)duplicates.forEach{f->
                        val views=vm.journal.viewings.filter{it.filmId==f.id}.sortedWith(eventOrder)
                        Row(Modifier.fillMaxWidth().heightIn(min=64.dp).semantics{selected=selectedDuplicate==f.id;role=Role.RadioButton}.clickable{selectedDuplicate=f.id},verticalAlignment=Alignment.CenterVertically){RadioButton(selectedDuplicate==f.id,{selectedDuplicate=f.id});Column{Text("${f.title} · ${f.year?:c("g22")}");Hint(viewingCount(views.size));Hint(dateLabel(views.firstOrNull()?.date)?:c("g20"))}}
                    }
                    if(!editingTitle)Action(c("m08"),enabled=selectedDuplicate!=null){duplicates.find{it.id==selectedDuplicate}?.let(onManual)}
                    Secondary(c("m09")){manual?.let(onManual)}
                }
                "M06"->{
                    if(film!=null){FilmIdentity(film);Text(c("f11","count" to vm.journal.viewings.count{it.filmId==film.id},"oldTitle" to film.title,"newTitle" to candidate.title));FilmIdentity(candidate);if(vm.journal.films.any{it.id!=film.id && it.source==candidate.source && it.providerId==candidate.providerId})Text(c("f12"));Hint(c("f13"));Action(c("f10"),enabled=!busy,onClick=onMatch)}
                }
                "M07"->{
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Secondary("−",Modifier.weight(1f)){selectedMonth=selectedMonth.minusYears(1)};Text(selectedMonth.year.toString(),Modifier.padding(16.dp));Secondary("+",Modifier.weight(1f),enabled=selectedMonth.year<YearMonth.now().year){selectedMonth=selectedMonth.plusYears(1).let{if(it>YearMonth.now())YearMonth.now()else it}}}
                    (1..12).chunked(3).forEach{row->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){row.forEach{n->val m=YearMonth.of(selectedMonth.year,n);FilterChip(selectedMonth.monthValue==n,{selectedMonth=m},enabled=m<=YearMonth.now(),label={Text(m.month.getDisplayName(java.time.format.TextStyle.SHORT,java.util.Locale.US))},modifier=Modifier.weight(1f).heightIn(min=48.dp))}}}
                    Action(c("w12"),enabled=selectedMonth<=YearMonth.now()){onMonth(selectedMonth)}
                }
                "M08","M08Empty"->{
                    if(backup!=null){Hint(backup.exportedAt);Text(c("b16","films" to backup.journal.films.size,"viewings" to backup.journal.viewings.size));Text(c("b17","films" to vm.journal.films.size,"viewings" to vm.journal.viewings.size));Text(c("b18"));Text("${c("wl_title")} · ${filmCount(backup.watchlist.entries.size)}");Hint(c("wl_backup_note"));Hint(c("t27"));if(backup.journal.viewings.isEmpty() && backup.watchlist.entries.isEmpty())ErrorText("b20");Action(c(if(kind=="M08Empty")"b21"else "b19"),enabled=!busy,onClick=onRestore)}else ErrorText("b34")
                }
                "M09Export"->{Text(c("b09"));Text(c("t19"));Action(c("b02"),enabled=!busy,onClick=onExport)}
                "M09Cache"->{Text(c("b27"));Action(c("b28"),enabled=!busy,onClick=onCache)}
                "M09Delete"->{Text(c("b30"));Text(c("b31"));Action(c("b32"),enabled=!busy,danger=true,onClick=onClearAll)}
                "M10"->{Hint(c("d06"));val entries=vm.journal.viewings.filter{it.date==null}.sortedWith(eventOrder);if(entries.isEmpty())Hint(c("d11"));entries.forEach{v->vm.journal.films.find{it.id==v.filmId}?.let{f->ViewingRow(f,v){onUndated(v)}}};Action(c("g06"),onClick=onAddUndated)}
                "Options"->{if(film?.source=="manual")Secondary(c("m10")){onOption("edit")};Secondary(c(if(film?.source=="manual")"f03"else "f04")){onOption("match")};Secondary(c("f05")){onOption("delete")}}
            }
            TextButton(onDismiss,Modifier.fillMaxWidth()){Text(c(if(kind=="M10")"g09"else "g08"))}
        }
    }
    if(vm.preferences.reduceMotion) {
        androidx.compose.ui.window.Dialog(onDismissRequest=onDismiss) {
            Surface(Modifier.fillMaxWidth().heightIn(max=640.dp),shape=androidx.compose.foundation.shape.RoundedCornerShape(24.dp),color=MaterialTheme.colorScheme.surface) { Box(Modifier.padding(top=24.dp)){content()} }
        }
    } else {
        ModalBottomSheet(onDismissRequest=onDismiss,sheetState=rememberModalBottomSheetState(skipPartiallyExpanded=true),containerColor=MaterialTheme.colorScheme.surface) { content() }
    }

}
