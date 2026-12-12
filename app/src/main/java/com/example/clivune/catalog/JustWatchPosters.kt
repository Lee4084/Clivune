package com.example.clivune.catalog

import android.content.Context
import android.graphics.*
import android.util.LruCache
import com.example.clivune.core.Film
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicInteger

/** Downloaded images are private disposable cache, never bundled APK assets or backup payloads. */
object JustWatchPosters {
    const val DISK_BUDGET=24_000_000L
    private val generation=AtomicInteger()
    private val lock=Mutex()
    private val images=object:LruCache<String,Bitmap>(4*1024){override fun sizeOf(key:String,value:Bitmap)=maxOf(1,value.allocationByteCount/1024)}
    suspend fun poster(context:Context,film:Film,download:suspend(String)->ByteArray={JustWatchHttp.image(it)}):Bitmap?=withContext(Dispatchers.IO){lock.withLock{
        require(film.source=="justwatch" && film.providerId?.matches(Regex("tm[1-9][0-9]{0,11}"))==true)
        val id=film.providerId!!
        val dir=File(context.cacheDir,"justwatch-posters").apply{mkdirs()}
        val start=generation.get()
        var url=film.details?.posterUrl?.takeIf{JustWatchUrls.safePoster(it)}
        if(url==null){
            // Minimal restored backups keep identity, not poster URLs. Revalidate a fresh match.
            val result=JustWatchCatalog().search(film.title,film.year)
            url=(result as? SearchState.Content)?.films?.find{it.providerId==id}?.details?.posterUrl?:return@withLock null
        }
        val digest=MessageDigest.getInstance("SHA-256").digest(url.toByteArray()).take(8).joinToString(""){"%02x".format(it)}
        val key="$id-$digest"
        images.get(key)?.let{return@withLock it}
        val file=File(dir,"$key.image")
        if(file.exists()){
            if(file.length() in 1..4_000_000){val image=runCatching{decode(file.readBytes())}.getOrNull();if(image!=null){file.setLastModified(System.currentTimeMillis());images.put(key,image);return@withLock image}}
            file.delete()
        }
        val bytes=download(url)
        val image=decode(bytes)?:return@withLock null
        currentCoroutineContext().ensureActive()
        if(generation.get()!=start)return@withLock image
        dir.mkdirs()
        var size=dir.listFiles().orEmpty().sumOf{it.length()}
        for(old in dir.listFiles().orEmpty().sortedBy{it.lastModified()}){if(size+bytes.size<=DISK_BUDGET)break;val n=old.length();if(old.delete())size-=n}
        val temp=File.createTempFile("download-",".tmp",dir)
        try{temp.writeBytes(bytes);currentCoroutineContext().ensureActive();check(temp.renameTo(file))}finally{temp.delete()}
        images.put(key,image);image
    }}
    private fun decode(bytes:ByteArray):Bitmap? {
        val options=BitmapFactory.Options().apply{inJustDecodeBounds=true}
        BitmapFactory.decodeByteArray(bytes,0,bytes.size,options)
        require(options.outWidth in 1..12000 && options.outHeight in 1..12000)
        options.inSampleSize=1
        while(options.outWidth/options.inSampleSize>360 || options.outHeight/options.inSampleSize>540)options.inSampleSize*=2
        options.inJustDecodeBounds=false
        return BitmapFactory.decodeByteArray(bytes,0,bytes.size,options)
    }
    fun clear(context:Context){generation.incrementAndGet();images.evictAll();File(context.cacheDir,"justwatch-posters").deleteRecursively()}
}
