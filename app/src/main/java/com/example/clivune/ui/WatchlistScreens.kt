package com.example.clivune.ui

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.clivune.catalog.JustWatchLink
import com.example.clivune.core.*
import com.example.clivune.reminders.WatchReminders
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

fun reminderLabel(time:Long)=Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("EEE, MMM d · h:mm a",Locale.US))

@Composable fun WatchlistScreen(vm:JournalViewModel,onFilm:(String)->Unit,onFind:()->Unit) {
    var remindersOnly by rememberSaveable{mutableStateOf(false)}
    val plans=vm.watchlist.entries
    val shown=plans.filter{!remindersOnly || it.reminderAt!=null}.sortedWith(compareBy<WatchPlan>{it.reminderAt?:Long.MAX_VALUE}.thenByDescending{it.addedAt})
    val next=plans.filter{it.reminderAt!=null && it.notifiedAt==null}.minByOrNull{it.reminderAt!!}
    Column(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
            item {
                Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Heading(c("wl_title"));Hint(c("wl_subtitle"))
                    val count=plans.count{it.reminderAt!=null && it.notifiedAt==null}
                    val label=if(count==1)androidx.compose.ui.res.stringResource(com.example.clivune.R.string.wl_one_reminder)else c("wl_reminders").lowercase(Locale.US)
                    SummaryStrip(listOf(plans.size.toString() to c("films_label"),count.toString() to label))
                }
            }
            if(next!=null)item {
                Surface(onClick={onFilm(next.film.id)},modifier=Modifier.fillMaxWidth(),shape=RoundedCornerShape(20.dp),color=MaterialTheme.colorScheme.primaryContainer,border=BorderStroke(1.dp,MaterialTheme.colorScheme.primary.copy(alpha=.4f))) {
                    Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)){
                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){Mark("bell",color=MaterialTheme.colorScheme.primary);Text(c("wl_next"),style=MaterialTheme.typography.labelLarge)}
                        Text(next.film.title,style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.onSurface)
                        Text(reminderLabel(next.reminderAt!!),color=MaterialTheme.colorScheme.primary)
                    }
                }
            }
            if(plans.isNotEmpty())item { SegmentedControl(listOf(c("wl_all"),c("wl_reminders")),if(remindersOnly)1 else 0){remindersOnly=it==1} }
            if(shown.isEmpty())item {
                Panel{
                    Mark("bookmark",Modifier.size(40.dp),MaterialTheme.colorScheme.primary)
                    Heading(c(if(plans.isEmpty())"wl_empty_title"else "wl_no_reminders"))
                    Hint(c("wl_empty_body"))
                }
            }
            items(shown,key={it.film.id}){plan->
                Surface(onClick={onFilm(plan.film.id)},shape=RoundedCornerShape(20.dp),color=MaterialTheme.colorScheme.surface,border=BorderStroke(1.dp,MaterialTheme.colorScheme.outline)) {
                    Row(Modifier.padding(12.dp),horizontalArrangement=Arrangement.spacedBy(12.dp),verticalAlignment=Alignment.CenterVertically) {
                        Poster(plan.film,Modifier.width(if(LocalDensity.current.fontScale>=1.5f)64.dp else 86.dp))
                        Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                            Text(plan.film.title,style=MaterialTheme.typography.titleMedium)
                            Hint(plan.film.year?.toString()?:c("g22"))
                            Text(c(if(plan.reminderAt==null)"wl_saved"else if(plan.notifiedAt!=null)"wl_sent"else "wl_reminders"),color=MaterialTheme.colorScheme.primary,style=MaterialTheme.typography.labelMedium)
                            plan.reminderAt?.let{Hint(reminderLabel(it))}
                            TextButton({onFilm(plan.film.id)},enabled=!vm.busy){Text(c(if(plan.reminderAt==null)"wl_set"else "wl_change"))}
                        }
                    }
                }
            }
        }
        Box(Modifier.padding(horizontal=20.dp,vertical=12.dp)){Action(c("wl_find"),enabled=!vm.busy,onClick=onFind)}
    }
}

@Composable fun JustWatchPanel(film:Film,onError:()->Unit) {
    val context=LocalContext.current
    val errorMessage=c("jw_failed")
    var country by rememberSaveable{mutableStateOf("us")}
    var expanded by remember{mutableStateOf(false)}
    Panel {
        Section(c("jw_heading"));Hint(c("jw_note"))
        Text(c("jw_region"),style=MaterialTheme.typography.labelMedium)
        Box {
            Secondary(JustWatchLink.countries.getValue(country)){expanded=true}
            DropdownMenu(expanded,{expanded=false}){JustWatchLink.countries.forEach{(code,name)->DropdownMenuItem(text={Text(name)},onClick={country=code;expanded=false})}}
        }
        Secondary(c("jw_open"),Modifier.fillMaxWidth()) {
            try{context.startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(JustWatchLink.search(film.title,country))))}catch(_:Exception){android.widget.Toast.makeText(context,errorMessage,android.widget.Toast.LENGTH_SHORT).show();onError()}
        }
    }
}

@Composable fun WatchPlanScreen(vm:JournalViewModel,plan:WatchPlan,onLog:()->Unit,onRemoved:()->Unit) {
    val context=LocalContext.current
    var reminder by rememberSaveable(plan.film.id){mutableStateOf(false)}
    var remove by rememberSaveable{mutableStateOf(false)}
    var notifications by remember{mutableStateOf(WatchReminders.enabled(context))}
    val owner=androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(owner){val observer=androidx.lifecycle.LifecycleEventObserver{_,event->if(event==androidx.lifecycle.Lifecycle.Event.ON_RESUME)notifications=WatchReminders.enabled(context)};owner.lifecycle.addObserver(observer);onDispose{owner.lifecycle.removeObserver(observer)}}
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)) {
            Text(c("wl_saved"),style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                if(maxWidth<320.dp || LocalDensity.current.fontScale>=1.5f)Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Poster(plan.film,Modifier.width(104.dp).align(Alignment.CenterHorizontally))
                    Heading(plan.film.title);Hint(plan.film.year?.toString()?:c("g22"))
                }else Row(horizontalArrangement=Arrangement.spacedBy(20.dp),verticalAlignment=Alignment.CenterVertically) {
                    Poster(plan.film,Modifier.width(104.dp))
                    Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(8.dp)){Heading(plan.film.title);Hint(plan.film.year?.toString()?:c("g22"))}
                }
            }
            if(plan.film.overview.isNotBlank())Text(plan.film.overview)
            Panel {
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically){Mark("bell",color=MaterialTheme.colorScheme.primary);Section(c("wl_reminders"))}
                plan.reminderAt?.let{Text(reminderLabel(it),style=MaterialTheme.typography.titleMedium)}
                if(plan.notifiedAt!=null)Hint(c("wl_sent"))
                if(plan.reminderAt!=null && !notifications){Hint(c("wl_notification_off"));Secondary(c("wl_notification_settings")){context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,context.packageName))}}
                if(plan.reminderAt==null)Hint(c("wl_no_reminders"))
                Secondary(c(if(plan.reminderAt==null)"wl_set"else "wl_change"),Modifier.fillMaxWidth(),!vm.busy){reminder=true}
                if(plan.reminderAt!=null)TextButton({vm.updateWatchlist({it.setReminder(plan.film.id,null)},"wl_reminder_removed")},enabled=!vm.busy){Text(c("wl_cancel_reminder"))}
                Hint(c("wl_time_note"))
            }
            FilmFacts(plan.film)
            JustWatchPanel(plan.film){vm.error="jw_failed"}
            CatalogCredit(plan.film)
            Hint(c("wl_notification_note"))
            Secondary(c("wl_remove"),enabled=!vm.busy){remove=true}
        }
        Box(Modifier.padding(horizontal=20.dp,vertical=12.dp)){Action(c("s16"),enabled=!vm.busy,onClick=onLog)}
    }
    if(reminder)ReminderDialog(vm,plan,{reminder=false})
    if(remove)AlertDialog(onDismissRequest={if(!vm.busy)remove=false},title={Text(c("wl_remove_title"))},text={Text(c("wl_remove_body"))},
        confirmButton={TextButton({vm.updateWatchlist({it.remove(plan.film.id)},"wl_removed"){remove=false;onRemoved()}},enabled=!vm.busy){Text(c("wl_remove"))}},
        dismissButton={TextButton({remove=false},enabled=!vm.busy){Text(c("g08"))}})
}

@Composable private fun ReminderDialog(vm:JournalViewModel,plan:WatchPlan,onDismiss:()->Unit) {
    val context=LocalContext.current
    val seed=plan.reminderAt?.takeIf{it>System.currentTimeMillis()}?:LocalDate.now().plusDays(1).atTime(20,0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    var date by rememberSaveable{mutableStateOf(Instant.ofEpochMilli(seed).atZone(ZoneId.systemDefault()).toLocalDate().toString())}
    var hour by rememberSaveable{mutableIntStateOf(Instant.ofEpochMilli(seed).atZone(ZoneId.systemDefault()).hour)}
    var minute by rememberSaveable{mutableIntStateOf(Instant.ofEpochMilli(seed).atZone(ZoneId.systemDefault()).minute)}
    var attempted by rememberSaveable{mutableStateOf(false)}
    var denied by rememberSaveable{mutableStateOf(false)}
    fun time()=LocalDate.parse(date).atTime(hour,minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    fun save(){if(time()<=System.currentTimeMillis()){attempted=true;return};if(!WatchReminders.enabled(context)){denied=true;return};vm.updateWatchlist({it.setReminder(plan.film.id,time())},"wl_reminder_saved",onDismiss)}
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){granted->if(granted)save()else denied=true}
    Dialog(onDismissRequest={if(!vm.busy)onDismiss()},properties=androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth=false)) {
        Surface(Modifier.padding(20.dp).widthIn(max=440.dp).fillMaxWidth(),shape=RoundedCornerShape(24.dp),color=MaterialTheme.colorScheme.surface) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
                Mark("bell",Modifier.size(32.dp),MaterialTheme.colorScheme.primary)
                Heading(c("wl_set"));Text(plan.film.title,style=MaterialTheme.typography.titleMedium)
                Hint(c("wl_date"));Secondary(dateLabel(date)!!,Modifier.fillMaxWidth(),!vm.busy){val d=LocalDate.parse(date);DatePickerDialog(context,{_,y,m,day->date=LocalDate.of(y,m+1,day).toString()},d.year,d.monthValue-1,d.dayOfMonth).apply{datePicker.minDate=System.currentTimeMillis()}.show()}
                Hint(c("wl_time"));Secondary(LocalTime.of(hour,minute).format(DateTimeFormatter.ofPattern("h:mm a",Locale.US)),Modifier.fillMaxWidth(),!vm.busy){TimePickerDialog(context,{_,h,m->hour=h;minute=m},hour,minute,DateFormat.is24HourFormat(context)).show()}
                Hint(ZoneId.systemDefault().id);Hint(c("wl_time_note"))
                if(attempted && time()<=System.currentTimeMillis())ErrorText("wl_future_error")
                if(denied){ErrorText("wl_notification_off");Secondary(c("wl_notification_settings")){context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,context.packageName))}}
                if(vm.error=="wl_save_failed")ErrorText("wl_save_failed")
                Action(c(if(vm.busy)"g13"else "wl_save_reminder"),enabled=!vm.busy) {
                    attempted=true
                    if(time()>System.currentTimeMillis()){
                        if(Build.VERSION.SDK_INT>=33 && androidx.core.content.ContextCompat.checkSelfPermission(context,Manifest.permission.POST_NOTIFICATIONS)!=android.content.pm.PackageManager.PERMISSION_GRANTED)permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else save()
                    }
                }
                Secondary(c("g08"),Modifier.fillMaxWidth(),!vm.busy,onDismiss)
            }
        }
    }
}
