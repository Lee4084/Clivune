package com.example.clivune.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.compose.ui.semantics.*
import com.example.clivune.core.*
import com.example.clivune.ui.theme.*
import java.time.*

@Composable fun WelcomeScreen(onStart:()->Unit,onPrivacy:()->Unit){
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(androidx.compose.ui.graphics.Color(0xFF172C4F),androidx.compose.ui.graphics.Color(0xFF101A2D)))).padding(18.dp)){
            Column(verticalArrangement=Arrangement.spacedBy(12.dp)){Text(c("g01").uppercase(),style=MaterialTheme.typography.labelLarge,color=ElectricCyan);Text(c("i01"),style=MaterialTheme.typography.displaySmall,color=androidx.compose.ui.graphics.Color.White);Text(c("i02"),color=androidx.compose.ui.graphics.Color(0xFFBAC5DA));Poster(DemoData.films.first(),Modifier.width(240.dp).align(Alignment.CenterHorizontally))}
        }
        Panel{Section(c("s01"));Hint(c("i02"));HorizontalDivider();Section(c("f02"));Hint(c("t25"));HorizontalDivider();Section(c("r01"));Hint(c("r02"))}
        Panel{Hint(c("i03"));Hint(c("i04"))}
        Action(c("i05"),onClick=onStart);TextButton(onPrivacy,Modifier.align(Alignment.CenterHorizontally)){Text(c("i06"))}
    }
}
@Composable fun WallScreen(vm:JournalViewModel,filter:Filter,scrollState:ScrollState,onFilter:()->Unit,onClear:()->Unit,onFilm:(Film)->Unit,onAdd:()->Unit,onResume:()->Unit,onWatchlist:(()->Unit)?=null){
    var query by rememberSaveable{mutableStateOf("")}
    val cards=vm.journal.wall(filter.copy(query=query))
    val favoriteLabel=c("g27")
    Column(Modifier.fillMaxSize()){
        Column(Modifier.weight(1f).verticalScroll(scrollState)) {
        Column(Modifier.padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Heading(c("g02"));SummaryStrip(listOf(cards.size.toString() to c("films_label"),cards.sumOf{it.events.size}.toString() to c("viewings_label")))
            if(onWatchlist!=null)Surface(onClick=onWatchlist,shape=RoundedCornerShape(18.dp),color=MaterialTheme.colorScheme.primaryContainer){Row(Modifier.fillMaxWidth().padding(14.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){Mark("bookmark",color=MaterialTheme.colorScheme.primary);Column(Modifier.weight(1f)){Text(c("wl_entry"),style=MaterialTheme.typography.labelLarge);Hint(c("wl_entry_hint"))};Text(vm.watchlist.entries.size.toString(),style=MaterialTheme.typography.titleMedium)}}
            if(vm.draft!=null)Panel{Hint(c("e30"));TextButton(onResume){Text(c("e26"))}}
            Field(query,{query=it},c("w01"),placeholder=c("w01"))
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween){Secondary(filter.month?.let{monthLabel(it)}?:filter.year?.toString()?:c("w02"),onClick=onFilter);Secondary(c("w03"),onClick=onFilter)}
            SegmentedControl(listOf(c("carousel"),c("w04"),c("w05")),listOf("Carousel","Grid","List").indexOf(vm.preferences.wallMode)){vm.updatePreferences(vm.preferences.copy(wallMode=listOf("Carousel","Grid","List")[it]))}
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(c("collection"),style=MaterialTheme.typography.labelLarge);Text("${filmCount(cards.size)} · ${viewingCount(cards.sumOf{it.events.size})}",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}
        }
        if(cards.isEmpty()){
            Column(Modifier.fillMaxWidth().padding(24.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                Spacer(Modifier.height(32.dp));Mark("wall",Modifier.size(48.dp),MaterialTheme.colorScheme.primary)
                Heading(c(if(vm.journal.films.isEmpty())"w06" else "w08"));Hint(c("w07"))
                if(vm.journal.films.isNotEmpty())Secondary(c("w09"),onClick={query="";onClear()})
            }
        }else when(vm.preferences.wallMode){
            "Carousel" -> BoxWithConstraints(Modifier.fillMaxWidth()){
                val cardWidth=if(maxWidth>600.dp)168.dp else 148.dp
                LazyRow(contentPadding=PaddingValues(horizontal=12.dp,vertical=12.dp),horizontalArrangement=Arrangement.spacedBy(4.dp)){
                    items(cards,key={it.film.id}){card->Column(Modifier.width(cardWidth)){WallCard(card,onFilm)}}
                }
            }
            "Grid" -> BoxWithConstraints(Modifier.fillMaxWidth()){
                val columns=if(LocalDensity.current.fontScale>=1.5f)1 else if(maxWidth>=600.dp)3 else 2
                Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                    cards.chunked(columns).forEach{row->Row{row.forEach{card->Column(Modifier.weight(1f)){WallCard(card,onFilm)}};repeat(columns-row.size){Spacer(Modifier.weight(1f))}}}
                }
            }
            else -> Column(Modifier.padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
                cards.forEach{card->Surface(onClick={onFilm(card.film)},shape=RoundedCornerShape(18.dp),color=MaterialTheme.colorScheme.surface){Row(Modifier.padding(8.dp),verticalAlignment=Alignment.CenterVertically){Poster(card.film,Modifier.width(82.dp));Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(4.dp)){Row(verticalAlignment=Alignment.CenterVertically){Text(card.film.title,style=MaterialTheme.typography.titleMedium,modifier=Modifier.weight(1f));if(card.film.favorite)Mark("heart-filled",Modifier.size(18.dp).semantics{contentDescription=favoriteLabel},MaterialTheme.colorScheme.primary)};Hint(card.film.year?.toString()?:c("g22"));RatingLabel(card.latest.rating);Hint(viewingCount(card.events.size));Hint(dateLabel(card.latest.date)?:c("g20"))}}}}
            }
        }
        }
        Box(Modifier.padding(horizontal=20.dp,vertical=12.dp)){Action(c("g06"),onClick=onAdd)}
    }
}
@Composable private fun WallCard(card:FilmCard,onFilm:(Film)->Unit){
    val favoriteLabel=c("g27")
    Column(Modifier.fillMaxWidth().semantics{if(card.film.favorite)stateDescription=favoriteLabel}.clickable(onClickLabel=card.film.title){onFilm(card.film)}){
        Poster(card.film,Modifier.fillMaxWidth())
        Column(Modifier.padding(horizontal=12.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
            Row{Text(card.film.title,style=MaterialTheme.typography.labelLarge,modifier=Modifier.weight(1f));if(card.film.favorite)Mark("heart",Modifier.size(14.dp),MaterialTheme.colorScheme.primary)}
            Text("${card.film.year?:c("g22")} · ${card.latest.date?.let{java.time.LocalDate.parse(it).format(java.time.format.DateTimeFormatter.ofPattern("MMM d",java.util.Locale.US))}?:c("g20")}",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
            Text(if(card.latest.rating==null)c("g21")else "${c("g26")} ${card.latest.rating}/5",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)
            Text(viewingCount(card.events.size),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
@Composable fun FilmJournalScreen(vm:JournalViewModel,film:Film,onEvent:(Viewing)->Unit,onLog:()->Unit,onOptions:()->Unit){
    val entries=vm.journal.viewings.filter{it.filmId==film.id}.sortedWith(eventOrder)
    Column(Modifier.fillMaxSize()){
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal=20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Poster(film,Modifier.widthIn(max=152.dp).fillMaxWidth().align(Alignment.CenterHorizontally))
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){Heading(film.title);Hint(film.year?.toString()?:c("g22"))};IconAction(if(film.favorite)"heart-filled"else"heart",c(if(film.favorite)"g28"else "g27")){vm.mutate({it.copy(films=it.films.map{f->if(f.id==film.id)f.copy(favorite=!f.favorite)else f})})}}
            if(film.overview.isNotBlank())Text(film.overview)
            FilmFacts(film)
            CatalogCredit(film)
            SummaryStrip(listOf(entries.size.toString() to viewingCount(entries.size).substringAfter(' '),(entries.firstOrNull()?.date?.let{java.time.LocalDate.parse(it).format(java.time.format.DateTimeFormatter.ofPattern("MMM d",java.util.Locale.US))}?:c("g20")) to c("w14","date" to "").trim(),(entries.firstOrNull()?.rating?.let{"$it/5"}?:c("g21")) to c("g26")))
            if(film.pendingRestore && film.source !in listOf("amj51","justwatch")){Secondary(c("f21")){vm.error="s09"};Hint(c("provider_pending"))}
            Secondary(c("g29"),onClick=onOptions)
            Section(c("f02"));entries.forEach{event->ViewingRow(film,event,showFilm=false){onEvent(event)}}
            Spacer(Modifier.height(12.dp))
        }
        Box(Modifier.padding(20.dp)){Action(c("f01"),onClick=onLog)}
    }
}
@Composable fun MemoryScreen(film:Film,event:Viewing,onFilm:()->Unit,onEdit:()->Unit,onDelete:()->Unit){
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
        Heading(dateLabel(event.date)?:c("g20"));FilmIdentity(film,onFilm)
        Panel{RatingLabel(event.rating);if(event.thought.isNotBlank())Text(event.thought,style=MaterialTheme.typography.titleLarge)}
        Panel{
            if(event.setting!=null){Section(c("e08"));Text(event.setting)}
            if(event.mood!=null){Section(c("e12"));Text(event.mood)}
            if(event.companions.isNotBlank()){Section(c("e18"));Text(event.companions)}
            Section(c("e20"));if(event.note.isBlank())TextButton(onEdit){Text(c("f17"))}else Text(event.note)
        }
        Hint(c("f18"));Hint(c("f19"));Action(c("g15"),onClick=onEdit);Secondary(c("g14"),onClick=onDelete)
    }
}
