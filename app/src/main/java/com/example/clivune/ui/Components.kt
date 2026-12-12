package com.example.clivune.ui

import android.content.Context
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.example.clivune.R
import com.example.clivune.core.*
import com.example.clivune.ui.theme.*
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.*
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

fun copy(context: Context, key: String, vararg values: Pair<String,Any>): String {
    val id=uiStringId(key)
    var result=if(id!=0)context.getString(id) else key
    values.forEach{(name,value)->result=result.replace("{$name}",value.toString())};return result
}
@Composable fun c(key: String, vararg values: Pair<String,Any>)=copy(LocalContext.current,key,*values)
fun dateLabel(date: String?)=date?.let{LocalDate.parse(it).format(DateTimeFormatter.ofPattern("MMM d, uuuu",Locale.US))}
fun monthLabel(month: YearMonth)=month.format(DateTimeFormatter.ofPattern("MMMM uuuu",Locale.US))
@Composable fun filmCount(n: Int)=LocalContext.current.resources.getQuantityString(R.plurals.films,n,n)
@Composable fun viewingCount(n: Int)=LocalContext.current.resources.getQuantityString(R.plurals.viewings,n,n)
@Composable fun Counts(films: Int,viewings: Int){Text("${filmCount(films)} · ${viewingCount(viewings)}",color=MaterialTheme.colorScheme.onSurfaceVariant)}
@Composable fun Heading(text: String){Text(text,style=MaterialTheme.typography.headlineMedium)}
@Composable fun Section(text: String){Text(text,style=MaterialTheme.typography.titleMedium,modifier=Modifier.padding(top=12.dp,bottom=4.dp))}
@Composable fun Hint(text: String){Text(text,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)}
@Composable fun ErrorText(key: String){Text(c(key),color=MaterialTheme.colorScheme.error,modifier=Modifier.semantics{liveRegion=LiveRegionMode.Polite})}
@Composable fun Action(text: String, enabled: Boolean=true, modifier: Modifier=Modifier, danger: Boolean=false, onClick: ()->Unit){
    val dark=MaterialTheme.colorScheme.background==Ink
    val fill=if(!enabled)listOf(MaterialTheme.colorScheme.surfaceVariant,MaterialTheme.colorScheme.surfaceVariant)else if(danger)listOf(if(dark)Color(0xFF5B2533)else Color(0xFFFFF0F1),if(dark)Color(0xFF5B2533)else Color(0xFFFFF0F1))else listOf(ElectricBlue,ElectricCyan)
    Box(modifier.fillMaxWidth().heightIn(min=48.dp).clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(fill)).then(if(danger)Modifier.border(1.dp,MaterialTheme.colorScheme.error,RoundedCornerShape(16.dp))else Modifier).semantics{role=Role.Button;if(!enabled)disabled()}.clickable(enabled=enabled,onClick=onClick).padding(horizontal=16.dp,vertical=14.dp),contentAlignment=Alignment.Center){Text(text,style=MaterialTheme.typography.labelLarge,color=if(!enabled)MaterialTheme.colorScheme.onSurfaceVariant else if(danger)if(dark)Color(0xFFFFE6EB)else Color(0xFFA52F43)else Ink)}
}
@Composable fun Secondary(text: String, modifier: Modifier=Modifier, enabled: Boolean=true,onClick: ()->Unit){OutlinedButton(onClick,modifier.heightIn(min=48.dp),enabled=enabled,shape=RoundedCornerShape(14.dp)){Text(text)}}
@Composable fun Panel(modifier: Modifier=Modifier, contentPadding: PaddingValues=PaddingValues(16.dp), content: @Composable ColumnScope.()->Unit){
    Surface(modifier.fillMaxWidth(),shape=RoundedCornerShape(20.dp),color=MaterialTheme.colorScheme.surface,border=BorderStroke(1.dp,MaterialTheme.colorScheme.outline)){
        Column(Modifier.padding(contentPadding),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
    }
}
@Composable fun Field(value: String,onChange:(String)->Unit,label:String,modifier:Modifier=Modifier,placeholder:String="",error:String?=null,max:Int?=null,multiline:Boolean=false){
    Column(modifier.fillMaxWidth(),verticalArrangement=Arrangement.spacedBy(6.dp)){
        Text(label,style=MaterialTheme.typography.labelMedium)
        Surface(shape=RoundedCornerShape(14.dp),color=MaterialTheme.colorScheme.surface,border=BorderStroke(1.dp,if(error!=null)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline)){
            BasicTextField(value,onChange,Modifier.fillMaxWidth().heightIn(min=48.dp).semantics{contentDescription=label}.padding(horizontal=13.dp,vertical=13.dp),textStyle=MaterialTheme.typography.bodyMedium.copy(color=MaterialTheme.colorScheme.onSurface),singleLine=!multiline,minLines=if(multiline)3 else 1,cursorBrush=SolidColor(MaterialTheme.colorScheme.primary),decorationBox={inner->Box{if(value.isEmpty() && placeholder.isNotEmpty())Text(placeholder,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant);inner()}})
        }
        if(error!=null)Text(c(error,"max" to (max?:120)),color=MaterialTheme.colorScheme.error,style=MaterialTheme.typography.bodySmall)
        if(max!=null)Text("${characters(value)}/$max",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
@Composable fun ChoiceRow(options: List<String>, selected: String?, onSelect:(String)->Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)){
        options.forEach { label -> FilterChip(selected==label,{onSelect(label)},label={Text(label)},modifier=Modifier.heightIn(min=48.dp)) }
    }
}
@Composable fun Toggle(label: String,checked: Boolean,onChange:(Boolean)->Unit){Row(Modifier.fillMaxWidth().heightIn(min=56.dp).toggleableCompat(checked,onChange),verticalAlignment=Alignment.CenterVertically){Text(label,modifier=Modifier.weight(1f));Switch(checked,onCheckedChange=null)}}
private fun Modifier.toggleableCompat(value:Boolean,onChange:(Boolean)->Unit)=this.semantics{role=Role.Switch;stateDescription=if(value)"On" else "Off"}.clickable{onChange(!value)}
@Composable fun Mark(name:String,modifier:Modifier=Modifier,color:Color=MaterialTheme.colorScheme.onSurface){
 Canvas(modifier.size(22.dp)){
    val k=size.width/24;val stroke=Stroke(1.7f*k,cap=StrokeCap.Round,join=StrokeJoin.Round)
    fun path(vararg p:Float){val q=Path();q.moveTo(p[0]*k,p[1]*k);for(i in 2 until p.size step 2)q.lineTo(p[i]*k,p[i+1]*k);drawPath(q,color,style=stroke)}
    when(name){
      "back"->path(15f,5f,8f,12f,15f,19f)
      "bookmark"->{path(6f,3f,18f,3f,18f,21f,12f,17f,6f,21f,6f,3f)}
      "bell"->{drawArc(color,180f,180f,false,Offset(6*k,4*k),Size(12*k,14*k),style=stroke);path(6f,11f,6f,16f,4f,18f,20f,18f,18f,16f,18f,11f);drawArc(color,0f,180f,false,Offset(9*k,18*k),Size(6*k,4*k),style=stroke)}
      "plus"->{path(12f,4f,12f,20f);path(4f,12f,20f,12f)}
      "search"->{drawCircle(color,7*k,Offset(10*k,10*k),style=stroke);path(15f,15f,21f,21f)}
      "settings"->{drawCircle(color,8*k,center,style=stroke);drawCircle(color,3*k,center,style=stroke);for(i in 0..7){val a=i*PI/4;drawLine(color,center+Offset((cos(a)*8*k).toFloat(),(sin(a)*8*k).toFloat()),center+Offset((cos(a)*11*k).toFloat(),(sin(a)*11*k).toFloat()),1.8f*k)}}
      "wall"->{drawRoundRect(color,Offset(4*k,3*k),Size(16*k,18*k),androidx.compose.ui.geometry.CornerRadius(2*k),style=stroke);path(8f,8f,16f,8f);path(8f,12f,16f,12f);path(8f,16f,13f,16f)}
      "diary"->{drawRoundRect(color,Offset(3*k,5*k),Size(18*k,16*k),androidx.compose.ui.geometry.CornerRadius(2*k),style=stroke);path(7f,3f,7f,7f);path(17f,3f,17f,7f);path(3f,10f,21f,10f);path(7f,14f,11f,14f);path(7f,17f,16f,17f)}
      "recap"->{drawArc(color,-100f,300f,false,Offset(3*k,3*k),Size(18*k,18*k),style=stroke);path(12f,7f,12f,12f,16f,14f)}
      "heart","heart-filled"->{val p=Path();p.moveTo(12*k,21*k);p.cubicTo(-8*k,8*k,4*k,-1*k,12*k,7*k);p.cubicTo(20*k,-1*k,32*k,8*k,12*k,21*k);if(name=="heart-filled")drawPath(p,color)else drawPath(p,color,style=stroke)}
      "filter"->{path(4f,6f,20f,6f);path(7f,12f,17f,12f);path(10f,18f,14f,18f)}
      "close"->{path(6f,6f,18f,18f);path(18f,6f,6f,18f)}
      else->{drawCircle(color,1.4f*k,Offset(5*k,12*k));drawCircle(color,1.4f*k,center);drawCircle(color,1.4f*k,Offset(19*k,12*k))}
    }
 }
}
@Composable fun IconAction(name:String,label:String,onClick:()->Unit){IconButton(onClick,Modifier.size(48.dp).semantics{contentDescription=label;if(name=="heart" || name=="heart-filled")selected=name=="heart-filled"}){Mark(name,color=if(name=="heart-filled")MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)}}

@Composable fun PosterHalo(modifier:Modifier=Modifier){Canvas(modifier){
    // This is the bottom sibling. Opaque artwork above it completely occludes its center.
    drawIntoCanvas { canvas ->
        val glow=android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply{color=android.graphics.Color.argb(105,100,128,255);maskFilter=android.graphics.BlurMaskFilter(10.dp.toPx(),android.graphics.BlurMaskFilter.Blur.NORMAL)}
        val inset=8.dp.toPx()
        canvas.nativeCanvas.drawRoundRect(inset,inset,size.width-inset,size.height-inset,24.dp.toPx(),24.dp.toPx(),glow)
    }
    withTransform({translate(size.width/2,size.height/2);scale(size.width/2,size.height/2,pivot=Offset.Zero)}) {
        drawCircle(Brush.radialGradient(listOf(ElectricCyan.copy(alpha=.46f),ElectricBlue.copy(alpha=.3f),Violet.copy(alpha=.16f),Color.Transparent),center=Offset.Zero,radius=1f),radius=1f,center=Offset.Zero)
    }
}}
@Composable private fun rememberSitePoster(film:Film,enabled:Boolean=true):ImageBitmap?{
    val context=LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null,film.source,film.providerId,film.details?.posterUrl,enabled){
        value=null
        if(enabled && com.example.clivune.BuildConfig.DEBUG && film.source in listOf("amj51","wikidata","justwatch") && film.providerId!=null){
            value=try{withContext(kotlinx.coroutines.Dispatchers.IO){when(film.source){"amj51"->com.example.clivune.catalog.SiteTestCatalog.poster(context,film.providerId);"justwatch"->withTimeout(30_000){com.example.clivune.catalog.JustWatchPosters.poster(context,film)};else->withTimeout(30_000){com.example.clivune.catalog.OnlinePosters.poster(context,film.providerId)}}}?.asImageBitmap()}
            catch(e:kotlinx.coroutines.CancellationException){throw e}
            catch(e:Exception){null}
        }
    }
    return bitmap
}
@Composable fun Poster(film:Film,modifier:Modifier=Modifier,image:ImageBitmap?=null){
    val siteImage=rememberSitePoster(film,image==null)
    val posterImage=image?:siteImage
    Box(modifier.padding(4.dp)){
        PosterHalo(Modifier.matchParentSize().padding(0.dp))
        Box(Modifier.padding(4.dp).fillMaxWidth().aspectRatio(2f/3f).border(1.dp,Brush.linearGradient(listOf(ElectricCyan.copy(alpha=.7f),Violet.copy(alpha=.5f))),RoundedCornerShape(19.dp)).padding(3.dp).clip(RoundedCornerShape(16.dp))){
            if(posterImage!=null){
                Image(posterImage,contentDescription=film.title,modifier=Modifier.fillMaxSize().background(Ink),contentScale=androidx.compose.ui.layout.ContentScale.Crop)
            } else {
                CoverArtwork(film,Modifier.matchParentSize())
                if(film.art==0 || film.pendingRestore)Column(Modifier.fillMaxSize().padding(12.dp),verticalArrangement=Arrangement.Center){
                    Text(film.title,style=MaterialTheme.typography.titleLarge,color=Color(0xFFF4F7FF))
                    Text(film.year?.toString()?:c("g22"),color=Color(0xFFBDCCE6),style=MaterialTheme.typography.bodySmall)
                    if(film.art==0 || film.pendingRestore)Text(c(if(film.pendingRestore)"f23" else "g23"),color=Color(0xFFBDCCE6),style=MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
@Composable internal fun CoverArtwork(film:Film,modifier:Modifier){Canvas(modifier){
    val w=size.width;val h=size.height;val thin=1.2.dp.toPx()
    when(film.art){
      1->{
          drawRect(Brush.radialGradient(0f to Color(0xFF758CFF),.08f to Color(0xFF758CFF),.09f to Color(0xFF4E56B0),.18f to Color(0xFF4E56B0),.19f to Color(0xFF28346D),.31f to Color(0xFF28346D),.69f to Color(0xFF10192F),1f to Color(0xFF10192F),center=Offset(w*.56f,h*.43f),radius=h*.75f))
          withTransform({rotate(-24f,pivot=Offset(w*.5f,h*.52f))}){drawOval(Color(0xFFC0EAFF).copy(alpha=.7f),Offset(-w*.15f,h*.32f),Size(w*1.3f,h*.4f),style=Stroke(thin))}
          drawCircle(Color(0xFFF7D6A0),w*.045f,Offset(w*.7f,h*.24f))
      }
      2->{
          drawRect(Brush.linearGradient(listOf(Color(0xFFEDA76B),Color(0xFFC76660),Color(0xFF453C73)),Offset.Zero,Offset(w,h)))
          val p=Path();p.moveTo(w*.5f,h*.22f);p.lineTo(w*.82f,h*.35f);p.lineTo(w*.70f,h*.77f);p.lineTo(w*.26f,h*.65f);p.lineTo(w*.18f,h*.37f);p.close()
          drawPath(p,Brush.linearGradient(listOf(Color(0xFFFFF1CB),Color(0xFFE2B37D),Color(0xFFFFF6DF)),Offset(w*.2f,h*.2f),Offset(w*.8f,h*.7f)))
          drawLine(Color.White.copy(alpha=.6f),Offset(0f,h*.59f),Offset(w,h*.59f),thin)
      }
      3->{
          drawRect(Brush.verticalGradient(0f to Color(0xFF1D2B62),.48f to Color(0xFF6575AD),.75f to Color(0xFFEAA282),1f to Color(0xFF263851)))
          val p=Path();p.moveTo(w*.26f,h*.21f);p.lineTo(w*.74f,h*.21f);p.lineTo(w*.8f,h);p.lineTo(w*.2f,h);p.close()
          drawPath(p,Brush.verticalGradient(listOf(Color(0xFFF6C8AD),Color(0xFF394B80)),startY=h*.21f,endY=h*.85f))
          for(i in 0..2)drawLine(Color(0xFFF2E9D9).copy(alpha=.42f),Offset(w*(.33f+i*.16f),h*.22f),Offset(w*(.30f+i*.2f),h),thin)
          withTransform({rotate(-7f)}){drawLine(Color(0xFFFFCF8B),Offset(-w*.1f,h*.8f),Offset(w*1.1f,h*.8f),thin);drawLine(Color(0xFFAEEAFF),Offset(-w*.1f,h*.84f),Offset(w*1.1f,h*.84f),thin)}
      }
      4->{
          drawRect(Brush.verticalGradient(0f to Color(0xFF284F5A),.56f to Color(0xFF7EAA67),1f to Color(0xFF1D463A)))
          drawOval(Color(0xFF5A9861),Offset(-w*.3f,h*.3f),Size(w*.8f,h*.5f));drawOval(Color(0xFF8AB776),Offset(w*.2f,h*.1f),Size(w*.75f,h*.5f));drawOval(Color(0xFF397A55),Offset(w*.6f,h*.3f),Size(w*.8f,h*.5f))
          listOf(.27f to .27f,.53f to .42f,.75f to .32f,.4f to .58f).forEach{(x,y)->drawCircle(Color(0xFFFFE6A8),2.dp.toPx(),Offset(w*x,h*y))}
      }
      else->{drawRect(Brush.linearGradient(listOf(Color(0xFF26395C),Color(0xFF34465D),Color(0xFF1A263C)),Offset.Zero,Offset(w,h)));drawCircle(Color(0xFF657998).copy(alpha=.5f),w*.25f,Offset(w*.5f,h*.35f),style=Stroke(thin))}
    }
}}
@Composable fun PosterThumbnail(film:Film,width:Dp=44.dp){
    val image=rememberSitePoster(film)
    Box(Modifier.width(width).aspectRatio(2f/3f)){
        PosterHalo(Modifier.matchParentSize())
        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(9.dp)).border(1.dp,MaterialTheme.colorScheme.outline,RoundedCornerShape(9.dp))){
            if(image!=null)Image(image,contentDescription=film.title,modifier=Modifier.fillMaxSize().background(Ink),contentScale=androidx.compose.ui.layout.ContentScale.Crop)
            else {CoverArtwork(film,Modifier.matchParentSize());if(film.art==0)Text(film.title,color=Color.White,style=MaterialTheme.typography.labelSmall,modifier=Modifier.padding(4.dp))}
        }
    }
}
@Composable fun SegmentedControl(options:List<String>,selected:Int,onSelect:(Int)->Unit){
    Surface(Modifier.fillMaxWidth(),shape=RoundedCornerShape(14.dp),color=MaterialTheme.colorScheme.surface,border=BorderStroke(1.dp,MaterialTheme.colorScheme.outline)){
        Row(Modifier.padding(4.dp)){options.forEachIndexed{index,label->Box(Modifier.weight(1f).heightIn(min=48.dp).clip(RoundedCornerShape(10.dp)).background(if(index==selected)MaterialTheme.colorScheme.surfaceVariant else Color.Transparent).semantics{this.selected=index==selected;role=Role.Tab}.clickable{onSelect(index)}.padding(horizontal=4.dp,vertical=12.dp),contentAlignment=Alignment.Center){Text(label,style=MaterialTheme.typography.labelMedium,color=if(index==selected)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)}}}
    }
}
@Composable fun SummaryStrip(items:List<Pair<String,String>>){
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)){items.forEach{(value,label)->Surface(Modifier.weight(1f).semantics{contentDescription="$value $label"},shape=RoundedCornerShape(15.dp),color=MaterialTheme.colorScheme.surface,border=BorderStroke(1.dp,MaterialTheme.colorScheme.outline)){Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(2.dp)){Text(value,style=MaterialTheme.typography.titleLarge);Text(label,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)}}}}
}
@Composable fun RatingLabel(rating:Int?){Text(if(rating==null)c("g21") else "${c("g26")}  ★ $rating/5",color=if(rating==null)MaterialTheme.colorScheme.onSurfaceVariant else if(MaterialTheme.colorScheme.background==Ink)Amber else Color(0xFF775000),style=MaterialTheme.typography.bodyMedium)}
@Composable fun RatingSelector(value:Int?,onChange:(Int?)->Unit){
    Section(c("g26"))
    val large=LocalDensity.current.fontScale>=1.5f
    val stars: @Composable ()->Unit = {
        (1..5).forEach{n->
            val label=c("g31","rating" to n)
            val color=if(value!=null && n<=value)if(MaterialTheme.colorScheme.background==Ink)Amber else Color(0xFF775000)else MaterialTheme.colorScheme.onSurfaceVariant
            Box(Modifier.size(48.dp).semantics{contentDescription=label;selected=value==n;role=Role.RadioButton}.clickable{onChange(n)},contentAlignment=Alignment.Center){
                Canvas(Modifier.size(29.dp)){
                    val path=Path();val outer=size.minDimension/2;val inner=outer*.42f
                    for(i in 0 until 10){val angle=(-PI/2+i*PI/5);val r=if(i%2==0)outer else inner;val x=center.x+cos(angle).toFloat()*r;val y=center.y+sin(angle).toFloat()*r;if(i==0)path.moveTo(x,y)else path.lineTo(x,y)}
                    path.close();drawPath(path,color)
                }
            }
        }
    }
    Row(Modifier.horizontalScroll(rememberScrollState()),verticalAlignment=Alignment.CenterVertically){stars();if(!large)TextButton({onChange(null)}){Text(c("g32"),style=MaterialTheme.typography.labelSmall)}}
    if(large)TextButton({onChange(null)}){Text(c("g32"))}
}
@Composable fun FilmIdentity(film:Film,onClick:(()->Unit)?=null,action:(@Composable ()->Unit)?=null){
    Surface(Modifier.fillMaxWidth().then(if(onClick!=null)Modifier.clickable(onClick=onClick)else Modifier),shape=RoundedCornerShape(18.dp),color=MaterialTheme.colorScheme.surface,border=BorderStroke(1.dp,MaterialTheme.colorScheme.outline)){
        Row(Modifier.padding(10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){PosterThumbnail(film);Column(Modifier.weight(1f)){Text(film.title,style=MaterialTheme.typography.titleMedium);Hint(film.year?.toString()?:c("g22"))};action?.invoke()}
    }
}
@Composable fun ViewingRow(film:Film,event:Viewing,showFilm:Boolean=true,onClick:()->Unit){
    Surface(onClick,Modifier.fillMaxWidth(),shape=RoundedCornerShape(18.dp),color=MaterialTheme.colorScheme.surface,border=BorderStroke(1.dp,MaterialTheme.colorScheme.outline)){
        Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)){
            if(showFilm)PosterThumbnail(film)
            else Surface(shape=RoundedCornerShape(12.dp),color=MaterialTheme.colorScheme.surfaceVariant){Box(Modifier.size(44.dp),contentAlignment=Alignment.Center){Text(event.date?.let{LocalDate.parse(it).format(DateTimeFormatter.ofPattern("MMM\nd",Locale.US))}?:"—",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.primary)}}
            Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
                Text(dateLabel(event.date)?:c("g20"),style=MaterialTheme.typography.labelLarge)
                if(showFilm)Text(film.title,style=MaterialTheme.typography.titleMedium)
                Text(listOfNotNull(event.rating?.let{"${c("g26")} $it/5"}?:c("g21"),event.setting,event.mood).joinToString(" · "),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                if(event.thought.isNotBlank())Text(event.thought,style=MaterialTheme.typography.bodyMedium)
            }
            Mark("back",Modifier.size(14.dp).graphicsLayer{rotationZ=180f},MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable fun FilmFacts(film:Film){
    val details=film.details?:return
    if(!details.complete)return
    var cast by androidx.compose.runtime.saveable.rememberSaveable(film.id){mutableStateOf(false)}
    if(details.directors.isEmpty() && details.runtimeMinutes==null && details.genres.isEmpty() && details.cast.isEmpty())return
    Panel {
        Section(c("jw_details_heading"))
        if(details.directors.isNotEmpty()){Hint(c("jw_director"));Text(details.directors.joinToString(", "))}
        details.runtimeMinutes?.let{Hint(c("jw_runtime"));Text("$it min")}
        if(details.genres.isNotEmpty()){Hint(c("jw_genres"));Text(details.genres.joinToString(" · "))}
        if(details.cast.isNotEmpty()){TextButton({cast=!cast}){Text(c("jw_cast"))};if(cast)Text(details.cast.joinToString(", "))}
    }
}
@Composable fun CatalogCredit(film:Film){
    if(film.source=="amj51")Hint(c("site_test_credit"))
    if(film.source=="justwatch"){
        val handler=androidx.compose.ui.platform.LocalUriHandler.current
        val context=LocalContext.current
        val error=c("jw_failed")
        Hint(c("jw_credit"))
        val path=film.details?.sourcePath?.takeIf{com.example.clivune.catalog.JustWatchUrls.safePath(it)}
        TextButton({runCatching{handler.openUri(path?.let{com.example.clivune.catalog.JustWatchUrls.page(it)}?:com.example.clivune.catalog.JustWatchLink.search(film.title,"us"))}.onFailure{android.widget.Toast.makeText(context,error,android.widget.Toast.LENGTH_SHORT).show()}}){Text(c(if(path!=null)"jw_source"else "jw_open"))}
    }
    if(film.source=="wikidata"){
        val uriHandler=androidx.compose.ui.platform.LocalUriHandler.current
        val context=androidx.compose.ui.platform.LocalContext.current
        val linkError=androidx.compose.ui.res.stringResource(com.example.clivune.R.string.catalog_link_error)
        Hint(c("catalog_credit"))
        if(film.providerId?.matches(Regex("Q[1-9][0-9]*"))==true)TextButton({
            runCatching{uriHandler.openUri("https://www.wikidata.org/wiki/${film.providerId}")}.onFailure{
                android.widget.Toast.makeText(context,linkError,android.widget.Toast.LENGTH_SHORT).show()
            }
        }){Text(c("catalog_source"))}
    }
}
