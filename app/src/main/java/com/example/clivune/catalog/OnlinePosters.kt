package com.example.clivune.catalog

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.io.File

/** Debug-only online poster testing. No diary data is sent; cache keys are public movie IDs. */
object OnlinePosters {
    private const val MAX_IMAGE=4_000_000
    private val bitmaps=object:LruCache<String,Bitmap>(4*1024){override fun sizeOf(key:String,value:Bitmap)=value.allocationByteCount/1024}
    suspend fun poster(context:Context,id:String):Bitmap?=withContext(Dispatchers.IO){
        require(id.matches(Regex("Q[1-9][0-9]*")))
        bitmaps.get(id)?.let{return@withContext it}
        val dir=File(context.cacheDir,"online-posters").apply{mkdirs()}
        val file=File(dir,"$id.image")
        if(!file.exists()){
            val body=WikidataHttp.get(mapOf("action" to "wbgetentities","ids" to id,"props" to "sitelinks","sitefilter" to "enwiki","format" to "json","maxlag" to "5"))
            val title=JSONObject(body).getJSONObject("entities").getJSONObject(id).optJSONObject("sitelinks")?.optJSONObject("enwiki")?.optString("title")?.takeIf{it.isNotBlank()}?:return@withContext null
            val path=URLEncoder.encode(title,"UTF-8").replace("+","%20")
            val summary=JSONObject(String(fetch("https://en.wikipedia.org/api/rest_v1/page/summary/$path",1_000_000),Charsets.UTF_8))
            // Verify the page refers to this exact movie, not a title collision.
            if(summary.optString("wikibase_item")!=id)return@withContext null
            val url=summary.optJSONObject("thumbnail")?.optString("source")?.takeIf{it.isNotBlank()}?:return@withContext null
            val parsed=URL(url)
            require(parsed.protocol=="https" && parsed.host=="upload.wikimedia.org" && parsed.userInfo==null && parsed.port in listOf(-1,443))
            val bytes=fetch(url,MAX_IMAGE)
            checkNotNull(decode(bytes)).recycle()
            // Bounded cache; atomic replacement prevents partially written images after cancellation.
            val total=dir.listFiles().orEmpty().sumOf{it.length()}
            var remaining=total
            for(old in dir.listFiles().orEmpty().sortedBy{it.lastModified()}){if(remaining+bytes.size<=16_000_000)break;val length=old.length();if(old.delete())remaining-=length}
            val temp=File.createTempFile("poster-",".tmp",dir)
            try{temp.writeBytes(bytes);currentCoroutineContext().ensureActive();check(temp.renameTo(file))}finally{temp.delete()}
        }
        val bitmap=runCatching{decode(file.readBytes())}.getOrNull()
        if(bitmap==null){file.delete();return@withContext null}
        bitmaps.put(id,bitmap);bitmap
    }
    private fun decode(bytes:ByteArray):Bitmap? {
        val options=BitmapFactory.Options().apply{inJustDecodeBounds=true}
        BitmapFactory.decodeByteArray(bytes,0,bytes.size,options)
        require(options.outWidth in 1..12000 && options.outHeight in 1..12000)
        options.inSampleSize=1
        while(options.outWidth/options.inSampleSize>360 || options.outHeight/options.inSampleSize>540)options.inSampleSize*=2
        options.inJustDecodeBounds=false
        return BitmapFactory.decodeByteArray(bytes,0,bytes.size,options)
    }
    internal suspend fun fetch(url:String,maxBytes:Int):ByteArray {
        val connection=URL(url).openConnection() as HttpURLConnection
        try{
            connection.instanceFollowRedirects=false;connection.connectTimeout=12_000;connection.readTimeout=15_000
            connection.setRequestProperty("User-Agent","Clivune/1.0 (Android movie journal; mailto:clivuneapp@gmail.com)")
            if(connection.responseCode!=200)throw CatalogHttpException(connection.responseCode)
            return connection.inputStream.use{input->
                val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192)
                while(true){currentCoroutineContext().ensureActive();val n=input.read(buffer);if(n<0)break;require(out.size()+n<=maxBytes);out.write(buffer,0,n)}
                out.toByteArray()
            }
        }finally{connection.disconnect()}
    }
    fun clear(context:Context){bitmaps.evictAll();File(context.cacheDir,"online-posters").deleteRecursively()}
}
