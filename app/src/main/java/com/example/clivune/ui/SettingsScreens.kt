package com.example.clivune.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.unit.dp
import com.example.clivune.BuildConfig
import com.example.clivune.core.*

@Composable private fun SettingsLink(label:String,onClick:()->Unit){
    Row(Modifier.fillMaxWidth().heightIn(min=56.dp).clickable(onClick=onClick).padding(vertical=10.dp),verticalAlignment=Alignment.CenterVertically){Text(label,style=MaterialTheme.typography.titleMedium,modifier=Modifier.weight(1f));Mark("back",Modifier.size(18.dp).graphicsLayer{rotationZ=180f},MaterialTheme.colorScheme.onSurfaceVariant)}
}
@Composable private fun SavedFilmIcons(journal:Journal,enabled:Boolean=true,onFilm:(Film)->Unit){
    val films=remember(journal){journal.wall().map{it.film}}
    if(films.isEmpty())return
    Panel{
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
            Box(Modifier.weight(1f)){Section(c("saved_films"))}
            Hint(filmCount(films.size))
        }
        LazyRow(horizontalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(horizontal=4.dp,vertical=8.dp)){
            items(films,key={it.id}){film->
                Column(Modifier.width(80.dp).clip(RoundedCornerShape(12.dp)).clickable(enabled=enabled){onFilm(film)}.padding(4.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(8.dp)){
                    PosterThumbnail(film,48.dp)
                    Text(film.title,style=MaterialTheme.typography.labelSmall,maxLines=2,overflow=TextOverflow.Ellipsis)
                }
            }
        }
    }
}
@Composable fun SettingsScreen(vm:JournalViewModel,onData:()->Unit,onInfo:(String)->Unit,onFilm:(Film)->Unit,onWatchlist:(()->Unit)?=null){
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Heading(c("g05"))
        if(onWatchlist!=null)Panel{SettingsLink(c("wl_title"),onWatchlist)}
        SavedFilmIcons(vm.journal,onFilm=onFilm)
        Panel{Section(c("t01"));SegmentedControl(listOf(c("t02"),c("t03"),c("t04")),listOf("System","Light","Dark").indexOf(vm.preferences.appearance)){vm.updatePreferences(vm.preferences.copy(appearance=listOf("System","Light","Dark")[it]))};Toggle(c("t05"),vm.preferences.reduceMotion){vm.updatePreferences(vm.preferences.copy(reduceMotion=it))}}
        Panel{SettingsLink(c("b01"),onData);HorizontalDivider();SettingsLink(c("i06")){onInfo("Privacy")};HorizontalDivider();SettingsLink(c("t06")){onInfo("Data & credits")};HorizontalDivider();SettingsLink(c("t07")){onInfo("Help")}}
        Hint(c("t08","version" to BuildConfig.VERSION_NAME))
    }
}
@Composable fun DataScreen(vm:JournalViewModel,busy:Boolean,onExport:()->Unit,onRestore:()->Unit,onCache:()->Unit,onDelete:()->Unit,onFilm:(Film)->Unit){
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
        Heading(c("b01"));if(vm.notice=="b23")Hint(c("b38"))
        SummaryStrip(listOf(vm.journal.films.size.toString() to filmCount(vm.journal.films.size).substringAfter(' '),vm.journal.viewings.size.toString() to viewingCount(vm.journal.viewings.size).substringAfter(' ')))
        SavedFilmIcons(vm.journal,enabled=!busy,onFilm=onFilm)
        Hint("${c("wl_title")} · ${filmCount(vm.watchlist.entries.size)}")
        Panel{
            Hint(vm.preferences.lastBackup?.let{c("b07","date" to java.time.Instant.parse(it).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("MMM d, uuuu",java.util.Locale.US)))}?:c("b06"))
            Hint(c("b09"));Hint(c("t19"));Hint(c("wl_backup_note"))
            if(busy){CircularProgressIndicator();Hint(c("g11"))}
            Action(c("b02"),enabled=!busy,onClick=onExport);Secondary(c("b03"),modifier=Modifier.fillMaxWidth(),enabled=!busy,onClick=onRestore)
        }
        Panel{Secondary(c("b04"),modifier=Modifier.fillMaxWidth(),enabled=!busy,onClick=onCache);Secondary(c("b05"),modifier=Modifier.fillMaxWidth(),enabled=!busy,onClick=onDelete)}
        Panel{Hint(c("b08"))}
    }
}
@Composable fun InfoScreen(tab:String,onUnavailable:()->Unit,onTab:(String)->Unit){
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
        SegmentedControl(listOf(c("i06"),c("t06"),c("t07")),listOf("Privacy","Data & credits","Help").indexOf(tab)){onTab(listOf("Privacy","Data & credits","Help")[it])}
        Heading(tab)
        when(tab){
            "Privacy"->{Panel{Text(c("t25"));Text(c("i03"));Text(c(if(com.example.clivune.BuildConfig.DEBUG)"jw_search_privacy"else "catalog_privacy"));Text(c("wl_privacy"));Text(c("jw_privacy"));Text(c("t26"));Text(c("t19"));Text(c("b31"))};Hint(c("privacy_pending"));Secondary(c("t09"),enabled=false,onClick=onUnavailable)}
            "Data & credits"->{Section(c("t20"));Text(c(if(com.example.clivune.BuildConfig.DEBUG)"jw_search_notice"else "catalog_notice"));Hint(c(if(com.example.clivune.BuildConfig.DEBUG)"site_test_credit"else "catalog_credit"));if(com.example.clivune.BuildConfig.DEBUG)Hint(c("jw_credit"));Text(c(if(com.example.clivune.BuildConfig.DEBUG)"jw_search_privacy"else "catalog_privacy"));Hint(c("demo_notice"));Text(c("i04"))}
            else->{listOf("t13" to "t14","t21" to "t22","t23" to "t24","t15" to "t16").forEach{(q,a)->Panel{Section(c(q));Text(c(a))}};Hint(c("support_pending"));Secondary(c("t11"),enabled=false,onClick=onUnavailable)}
        }
    }
}
