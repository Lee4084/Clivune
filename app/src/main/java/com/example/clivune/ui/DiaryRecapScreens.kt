package com.example.clivune.ui

import android.graphics.Bitmap
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.example.clivune.core.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.*

@Composable fun MonthBar(month:YearMonth,onMonth:()->Unit,onChange:(YearMonth)->Unit){
 Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
    val previous=c("d07");val next=c("d08")
    IconButton({onChange(month.minusMonths(1))},Modifier.semantics{contentDescription=previous}){Mark("back")}
    TextButton(onMonth,Modifier.weight(1f)){Text(monthLabel(month),style=MaterialTheme.typography.titleMedium)}
    IconButton({onChange(month.plusMonths(1))},enabled=month<YearMonth.now(),modifier=Modifier.semantics{contentDescription=next}){Text("›",fontSize=28.sp)}
 }
}
@Composable fun DiaryScreen(vm:JournalViewModel,month:YearMonth,onMonth:()->Unit,onChange:(YearMonth)->Unit,onEvent:(Viewing)->Unit,onUndated:()->Unit,onAdd:(String?)->Unit){
    var mode by rememberSaveable{mutableStateOf("Calendar")}
    var selected by rememberSaveable(month.toString()){mutableStateOf(if(vm.demo && month==YearMonth.of(2026,11))28 else if(month==YearMonth.now())LocalDate.now().dayOfMonth else 1)}
    val entries=vm.journal.recap(month).events
    val context=LocalContext.current
    Column(Modifier.fillMaxSize()){
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Heading(c("g03"));MonthBar(month,onMonth,onChange)
            SegmentedControl(listOf(c("d01"),c("d02")),if(mode=="Calendar")0 else 1){mode=if(it==0)"Calendar"else "Timeline"}
            if(mode=="Calendar"){
                BoxWithConstraints {
                    val calendarWidth=if(LocalDensity.current.fontScale>=1.5f)maxOf(maxWidth,504.dp)else maxWidth
                    Box(Modifier.horizontalScroll(rememberScrollState())) { Panel(Modifier.width(calendarWidth),contentPadding=PaddingValues(horizontal=0.dp,vertical=16.dp)){
                    Row(Modifier.fillMaxWidth()){listOf("mon","tue","wed","thu","fri","sat","sun").forEach{Text(c(it),Modifier.weight(1f),style=MaterialTheme.typography.labelSmall)}}
                    val offset=month.atDay(1).dayOfWeek.value-1
                    val cells=(0 until offset).map{0}+(1..month.lengthOfMonth()).toList()
                    cells.chunked(7).forEach{week->Row(Modifier.fillMaxWidth()){
                        week.forEach{day->
                            if(day==0)Spacer(Modifier.weight(1f).height(52.dp))else{
                                val date=month.atDay(day);val count=entries.count{it.date==date.toString()}
                                Column(Modifier.weight(1f).heightIn(min=52.dp).background(if(day==selected)MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,RoundedCornerShape(10.dp)).semantics{contentDescription="${dateLabel(date.toString())}, ${context.resources.getQuantityString(com.example.clivune.R.plurals.viewings,count,count)}";this.selected=day==selected}.clickable{selected=day}.padding(vertical=8.dp),horizontalAlignment=Alignment.CenterHorizontally){Text(day.toString());if(count>0)Text("· $count",color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.labelSmall)}
                            }
                        };repeat(7-week.size){Spacer(Modifier.weight(1f))}
                    }}
                }
                }}
                val dayEntries=entries.filter{it.date==month.atDay(selected).toString()}
                Section(dateLabel(month.atDay(selected).toString())!!)
                if(dayEntries.isEmpty())Hint(c("d03"))else dayEntries.forEach{v->vm.journal.films.find{it.id==v.filmId}?.let{ViewingRow(it,v){onEvent(v)}}}
            }else{
                if(entries.isEmpty())Hint(c("d04"))
                entries.forEach{v->vm.journal.films.find{it.id==v.filmId}?.let{ViewingRow(it,v){onEvent(v)}}}
            }
            if(entries.isEmpty() && mode=="Calendar")Hint(c("d04"))
            Secondary("${c("g20")} · ${viewingCount(vm.journal.viewings.count{it.date==null})}",onClick=onUndated)
        }
        Box(Modifier.padding(20.dp)){Action(c("g06")){val date=month.atDay(selected);onAdd(if(date<=LocalDate.now())date.toString()else LocalDate.now().toString())}}
    }
}
@Composable fun RecapScreen(vm:JournalViewModel,month:YearMonth,onMonth:()->Unit,onChange:(YearMonth)->Unit,onFilm:(Film)->Unit,onEvent:(Viewing)->Unit,onAdd:()->Unit,onShare:()->Unit,onRatings:()->Unit){
    val recap=vm.journal.recap(month)
    val recapCounts="${filmCount(recap.films)} · ${viewingCount(recap.events.size)}"
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
        Heading(c("r01"));MonthBar(month,onMonth,onChange)
        Box(Modifier.fillMaxWidth().semantics{contentDescription=recapCounts}.clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(Color(0xFF1C3564),Color(0xFF293963),Color(0xFF152441)))).padding(18.dp)){
            Column(verticalArrangement=Arrangement.spacedBy(10.dp)){Text(monthLabel(month),style=MaterialTheme.typography.titleLarge,color=Color(0xFFB9CCFF));Row(horizontalArrangement=Arrangement.spacedBy(36.dp)){Column{Text(recap.films.toString(),style=MaterialTheme.typography.headlineMedium,color=Color.White);Text(c("films_label"),color=Color(0xFFC0CEEA),style=MaterialTheme.typography.labelSmall)};Column{Text(recap.events.size.toString(),style=MaterialTheme.typography.headlineMedium,color=Color.White);Text(c("viewings_label"),color=Color(0xFFC0CEEA),style=MaterialTheme.typography.labelSmall)}}}
        }
        if(recap.events.isEmpty()){
            Section(c("r08"));Action(c("g06"),onClick=onAdd)
        }else{
            Section(c("r03"));Hint(c("r11"))
            if(recap.top.isEmpty()){TextButton(onRatings){Text(c("r06"))}}else recap.top.forEach{card->
                Surface(onClick={onFilm(card.film)},shape=RoundedCornerShape(18.dp),color=MaterialTheme.colorScheme.surface){Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){PosterThumbnail(card.film,39.dp);Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f)){Text(card.film.title,style=MaterialTheme.typography.titleMedium);RatingLabel(card.latest.rating)}}}
            }
            Section(c("r04"));Hint(c("r05","filled" to recap.moods.values.sum(),"total" to recap.events.size))
            if(recap.moods.isEmpty())Hint(c("r07"))else Panel{moods.filter{it in recap.moods}.forEach{mood->Row(verticalAlignment=Alignment.CenterVertically){Text(mood,Modifier.weight(1f));Text(recap.moods[mood].toString())};LinearProgressIndicator(progress={recap.moods.getValue(mood).toFloat()/recap.events.size},modifier=Modifier.fillMaxWidth().height(5.dp),color=MaterialTheme.colorScheme.primary,trackColor=MaterialTheme.colorScheme.surfaceVariant)}}
            Section(c("d02"));recap.events.forEach{v->vm.journal.films.find{it.id==v.filmId}?.let{ViewingRow(it,v){onEvent(v)}}}
        }
        Hint(c("r09"));Action(c("r10"),enabled=recap.events.isNotEmpty(),onClick=onShare)
    }
}
@Composable fun RecapCardScreen(vm:JournalViewModel,month:YearMonth,busy:Boolean,onSave:(Bitmap)->Unit,onShare:(Bitmap)->Unit){
    var story by rememberSaveable{mutableStateOf(false)}
    var titles by rememberSaveable{mutableStateOf(false)}
    var generation by remember{mutableIntStateOf(0)}
    val recap=vm.journal.recap(month)
    val bitmap by produceState<Bitmap?>(null,recap,story,titles,generation){value=null;value=try{withContext(Dispatchers.Default){RecapRenderer.render(recap,story,titles)}}catch(e:Exception){vm.error="c09";null}}
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
        Heading(c("c01"));SegmentedControl(listOf(c("c02"),c("c03")),if(story)1 else 0){story=it==1}
        if(bitmap==null) {if(vm.error=="c09")Secondary(c("g10")){vm.error=null;generation++}else{CircularProgressIndicator();Hint(c("c08"))}}else Image(bitmap!!.asImageBitmap(),contentDescription="${monthLabel(month)}, ${filmCount(recap.films)}, ${viewingCount(recap.events.size)}",modifier=Modifier.fillMaxWidth().aspectRatio(if(story)9f/16f else 1f))
        Toggle(c("c04"),titles){titles=it};Hint(c("c05"))
        Action(c(if(busy)"g13"else "c06"),enabled=!busy && bitmap!=null){bitmap?.let(onSave)}
        Secondary(c("c07"),enabled=!busy && bitmap!=null){bitmap?.let(onShare)}
    }
}
