package com.example.clivune.catalog

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.example.clivune.core.Film
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.UUID

/** User-authorized local snapshot. It never represents these results as a live site search. */
class SiteTestCatalog(private val context:Context):CatalogProvider {
    data class Entry(val film:Film,val posterAsset:String,val aliases:String)
    suspend fun entries():List<Entry> = withContext(Dispatchers.IO){load(context)}
    suspend fun localizeFilm(film:Film):Film {
        if(film.source!="amj51")return film
        val metadata=entries().firstOrNull{it.film.providerId==film.providerId}?.film?:return film
        return film.copy(title=metadata.title,overview=metadata.overview,originalTitle=metadata.originalTitle)
    }
    override suspend fun search(query:String,year:Int?):SearchState {
        val text=normalize(query)
        if(text.isEmpty())return SearchState.Idle
        return try {
            val films=entries().filter{(year==null || it.film.year==year) &&
                (normalize(it.film.title).contains(text) || normalize(it.aliases).contains(text))}
                .sortedBy{if(normalize(it.film.title)==text)0 else 1}.take(40).map{it.film}
            if(films.isEmpty())SearchState.Empty else SearchState.Content(films,SearchOrigin.LOCAL)
        }catch(e:kotlinx.coroutines.CancellationException){throw e}
        catch(e:Exception){SearchState.PageError}
    }
    companion object {
        private fun normalize(value:String)=java.text.Normalizer.normalize(value,java.text.Normalizer.Form.NFKD).lowercase(java.util.Locale.ROOT).filter{it.isLetterOrDigit()}
        @Volatile private var data:List<Entry>?=null
        @Synchronized private fun load(context:Context):List<Entry> {
            data?.let{return it}
            val raw=context.assets.open("site-test/catalog.json").bufferedReader().use{it.readText()}
            val json=JSONObject(raw);require(json.getInt("schemaVersion")==1)
            val array=json.getJSONArray("movies");require(array.length()<=180)
            val entries=(0 until array.length()).map{index->
                val r=array.getJSONObject(index);val id=r.getString("id")
                require(id.matches(Regex("[1-9][0-9]*")))
                val poster=r.getString("posterAsset")
                require(poster.matches(Regex("site-test/posters/$id\\.(jpg|png|webp)")))
                val film=Film(id=UUID.nameUUIDFromBytes("amj51:$id".toByteArray(Charsets.UTF_8)).toString(),title=r.getString("title"),year=if(r.isNull("year"))null else r.getInt("year"),source="amj51",providerId=id,overview=r.getString("overview"),originalTitle=r.optString("aliases").takeIf{it.isNotBlank()}?.take(500))
                Entry(film,poster,r.optString("aliases"))
            }
            require(entries.map{it.film.providerId}.distinct().size==entries.size)
            data=entries;return entries
        }
        private val posters=object:LruCache<String,Bitmap>(8*1024){override fun sizeOf(key:String,value:Bitmap)=value.allocationByteCount/1024}
        suspend fun poster(context:Context,id:String):Bitmap?=withContext(Dispatchers.IO){
            if(!id.matches(Regex("[1-9][0-9]*")))return@withContext null
            posters.get(id)?.let{return@withContext it}
            val entry=load(context).firstOrNull{it.film.providerId==id}?:return@withContext null
            val options=BitmapFactory.Options().apply{inJustDecodeBounds=true}
            context.assets.open(entry.posterAsset).use{BitmapFactory.decodeStream(it,null,options)}
            require(options.outWidth in 1..10000 && options.outHeight in 1..10000)
            options.inSampleSize=1
            while(options.outWidth/options.inSampleSize>360 || options.outHeight/options.inSampleSize>540)options.inSampleSize*=2
            options.inJustDecodeBounds=false
            val bitmap=context.assets.open(entry.posterAsset).use{BitmapFactory.decodeStream(it,null,options)}
            if(bitmap!=null)posters.put(id,bitmap)
            bitmap
        }
    }
}
