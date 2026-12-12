package com.example.clivune.catalog

import com.example.clivune.core.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.*
import java.io.IOException
import java.net.*
import java.time.Duration
import java.util.UUID
import javax.net.ssl.SSLException

object JustWatchUrls {
    fun safePath(path:String)=path.matches(Regex("^/(us|gb|ca|au)/movie/[a-z0-9][a-z0-9-]{0,220}$"))
    fun safePoster(url:String):Boolean=runCatching {
        val u=URI(url)
        u.scheme=="https" && u.host=="images.justwatch.com" && u.userInfo==null && u.port in listOf(-1,443) && u.query==null && u.fragment==null &&
            u.path.matches(Regex("^/poster/[1-9][0-9]*/s[0-9]+/[^/?#]{1,300}\\.jpg$")) && ".." !in u.path
    }.getOrDefault(false)
    fun page(path:String):String {require(safePath(path));return "https://www.justwatch.com$path"}
    fun search(query:String)="https://www.justwatch.com/us/search?q=${URLEncoder.encode(query,"UTF-8")}"
    fun poster(template:String):String? {
        val path=template.replace("{profile}","s718").replace("{format}","jpg")
        return (if(path.startsWith('/'))"https://images.justwatch.com$path"else path).takeIf{safePoster(it)}
    }
}

/** Parses only the actual search connection, never recommendation/footer movie objects. */
internal object JustWatchPages {
    private fun readable(value:String)=if('&' in value || '<' in value)android.text.Html.fromHtml(value,android.text.Html.FROM_HTML_MODE_LEGACY).toString().trim()else value.trim()
    private fun scripts(html:String)=Regex("<script\\b([^>]*)>([\\s\\S]*?)</script\\s*>",RegexOption.IGNORE_CASE).findAll(html)
    private class Pool(val data:JSONArray) {
        init{require(data.length() in 1..150000)}
        fun at(ref:Any?):Any? {val n=(ref as? Number)?.toInt()?:return null;return if(n in 0 until data.length())data.opt(n).takeUnless{it==JSONObject.NULL}else null}
        fun field(o:JSONObject,key:String)=at(o.opt(key))
        fun text(o:JSONObject,key:String)=field(o,key) as? String
        val store:JSONObject=(0 until data.length()).mapNotNull{data.optJSONObject(it)}.firstOrNull{it.has("ROOT_QUERY")}?:error("Missing search store")
        fun entity(o:JSONObject):JSONObject {
            val name=text(o,"__ref")?:return o
            return at(store.opt(name)) as? JSONObject?:error("Missing referenced entity")
        }
    }
    fun search(html:String,query:String):List<Film> {
        val script=scripts(html).firstOrNull{Regex("\\bid\\s*=\\s*[\"']__NUXT_DATA__[\"']",RegexOption.IGNORE_CASE).containsMatchIn(it.groupValues[1])}?:error("Search page structure changed")
        val p=Pool(JSONArray(script.groupValues[2]))
        val root=p.at(p.store.get("ROOT_QUERY")) as? JSONObject?:error("Missing query")
        val searchKey=root.keys().asSequence().firstOrNull{key->
            if(!key.startsWith("searchTitles("))false else runCatching{JSONObject(key.substringAfter('(').removeSuffix(")")).getJSONObject("filter").getString("searchQuery").trim().equals(query.trim(),true)}.getOrDefault(false)
        }?:error("Search response does not match query")
        val result=p.field(root,searchKey) as? JSONObject?:error("Missing search result")
        val edges=p.field(result,"edges") as? JSONArray?:error("Missing search edges")
        return (0 until minOf(edges.length(),20)).mapNotNull{index->
            val edge=p.at(edges.get(index)) as? JSONObject?:error("Invalid edge")
            val node=p.entity(p.field(edge,"node") as? JSONObject?:error("Missing movie node"))
            if(p.text(node,"objectType")!="MOVIE")return@mapNotNull null
            val id=p.text(node,"id")?.takeIf{it.matches(Regex("tm[1-9][0-9]{0,11}"))}?:error("Invalid movie identity")
            val contentKey=node.keys().asSequence().firstOrNull{key->key.startsWith("content(") && runCatching{
                val params=JSONObject(key.substringAfter('(').removeSuffix(")"));params.optString("country")=="US" && params.optString("language")=="en"
            }.getOrDefault(false)}?:error("Missing English movie content")
            val content=p.field(node,contentKey) as? JSONObject?:error("Missing movie content")
            val title=p.text(content,"title")?.let{readable(it)}?.takeIf{it.isNotBlank() && characters(it)<=500}?:error("Missing title")
            require(content.has("fullPath")){"Missing movie page field"}
            // Public search explicitly includes titles without a detail URL. One such hit must
            // not discard valid movies in the same response or trigger a guessed title slug.
            val path=p.text(content,"fullPath")?.takeIf{JustWatchUrls.safePath(it)}?:return@mapNotNull null
            val year=(p.field(content,"originalReleaseYear") as? Number)?.toInt()?.takeIf{it in 1888..9999}
            val image=p.text(content,"posterUrl")?.let{JustWatchUrls.poster(it)}
            Film(id=UUID.nameUUIDFromBytes("justwatch:$id".toByteArray(Charsets.UTF_8)).toString(),title=title,year=year,source="justwatch",providerId=id,
                details=FilmDetails(path,image))
        }.distinctBy{it.providerId}
    }
    private fun objects(value:Any?):List<JSONObject> =when(value){is JSONObject->listOf(value);is JSONArray->(0 until value.length()).mapNotNull{value.optJSONObject(it)};else->emptyList()}
    fun details(html:String,film:Film):Film {
        val path=film.details?.sourcePath?:error("Missing source path")
        val graphs=scripts(html).filter{it.groupValues[1].contains("ld+json",true)}.flatMap{match->
            val root=JSONObject(match.groupValues[2]);objects(root.opt("@graph")).ifEmpty{listOf(root)}.asSequence()
        }.toList()
        val movie=graphs.firstOrNull{it.optString("@type")=="Movie" && it.optString("@id")==JustWatchUrls.page(path)}?:error("Missing exact movie details")
        require(readable(movie.optString("name")).equals(film.title.trim(),true))
        val year=Regex("^[0-9]{4}").find(movie.optString("dateCreated"))?.value?.toIntOrNull()
        require(film.year==null || year==null || year==film.year){"Movie year mismatch"}
        val image=movie.opt("image").let{value->when(value){is String->value;is JSONObject->{val id=value.optString("@id");val imageObject=graphs.find{it.optString("@id")==id};imageObject?.optString("contentUrl")};else->null}}?.takeIf{JustWatchUrls.safePoster(it)}?:film.details.posterUrl
        fun names(key:String)=objects(movie.opt(key)).mapNotNull{o->readable(o.optJSONObject("actor")?.optString("name")?:o.optString("name")).takeIf{it.isNotBlank()&&it.length<=120}}.take(24)
        val genres=movie.optJSONArray("genre")?.let{a->(0 until minOf(a.length(),8)).mapNotNull{readable(a.optString(it)).takeIf{n->n.isNotBlank()&&n.length<=120}}}.orEmpty()
        val minutes=runCatching{Duration.parse(movie.optString("duration")).toMinutes().toInt()}.getOrNull()?.takeIf{it in 1..3000}
        return film.copy(year=film.year?:year,overview=readable(movie.optString("description")).take(12000),details=FilmDetails(path,image,names("director"),names("actor"),genres,minutes,true),pendingRestore=false)
    }
}

class JustWatchCatalog(private val request:suspend (String)->String={JustWatchHttp.html(it)}):CatalogProvider {
    @Volatile private var blockedUntil=0L
    private data class Cached(val at:Long,val films:List<Film>)
    private val cache=object:LinkedHashMap<String,Cached>(8,.75f,true){override fun removeEldestEntry(eldest:MutableMap.MutableEntry<String,Cached>?)=size>8}
    override suspend fun search(query:String,year:Int?):SearchState {
        val text=query.trim()
        if(text.isBlank())return SearchState.Idle
        if(characters(text)>120)return SearchState.PageError
        return try {
            if(System.nanoTime()<blockedUntil)return SearchState.RateLimited
            val key=text.lowercase(java.util.Locale.ROOT)
            val cached=synchronized(cache){cache[key]}
            val films=if(cached!=null && System.nanoTime()-cached.at<300_000_000_000L)cached.films else JustWatchPages.search(request(JustWatchUrls.search(text)),text).also{
                synchronized(cache){cache[key]=Cached(System.nanoTime(),it)}
            }
            currentCoroutineContext().ensureActive()
            films.filter{year==null || it.year==year}.let{if(it.isEmpty())SearchState.Empty else SearchState.Content(it,SearchOrigin.ONLINE)}
        }catch(e:CancellationException){throw e}
        catch(e:CatalogHttpException){when(e.status){429->{blockedUntil=System.nanoTime()+60_000_000_000L;SearchState.RateLimited};401,403,503,301,302,307,308->SearchState.Unavailable;else->SearchState.PageError}}
        catch(e:SocketTimeoutException){SearchState.Unavailable}
        catch(e:SSLException){SearchState.Unavailable}
        catch(e:IOException){SearchState.Offline}
        catch(e:Exception){SearchState.PageError}
    }
    suspend fun details(film:Film):Film {
        require(film.source=="justwatch" && film.providerId?.matches(Regex("tm[1-9][0-9]{0,11}"))==true)
        if(film.details?.complete==true)return film
        val path=film.details?.sourcePath?:error("Missing movie page")
        return JustWatchPages.details(request(JustWatchUrls.page(path)),film)
    }
}

internal object JustWatchHttp {
    private val gate=Mutex()
    @Volatile private var blockedUntil=0L
    suspend fun html(url:String):String {
        require(URI(url).let{it.scheme=="https" && it.host=="www.justwatch.com" && it.userInfo==null && it.port==-1 && (it.path=="/us/search" || JustWatchUrls.safePath(it.path))})
        return String(bytes(url,5_000_000),Charsets.UTF_8)
    }
    suspend fun image(url:String):ByteArray {require(JustWatchUrls.safePoster(url));return bytes(url,4_000_000)}
    private suspend fun bytes(url:String,maxBytes:Int):ByteArray=withContext(Dispatchers.IO){gate.withLock{
        currentCoroutineContext().ensureActive()
        if(System.nanoTime()<blockedUntil)throw CatalogHttpException(429)
        val connection=URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout=10_000;connection.readTimeout=15_000;connection.instanceFollowRedirects=false
            connection.setRequestProperty("User-Agent","Clivune/1.0 (Android film journal; mailto:clivuneapp@gmail.com)")
            connection.setRequestProperty("Accept-Language","en-US,en;q=0.9")
            connection.setRequestProperty("Accept-Encoding","gzip")
            val status=connection.responseCode
            if(status==429){val seconds=connection.getHeaderField("Retry-After")?.toLongOrNull()?.coerceIn(60,300)?:60;blockedUntil=System.nanoTime()+seconds*1_000_000_000L}
            if(status!=200)throw CatalogHttpException(status)
            val input=if(connection.contentEncoding.equals("gzip",true))java.util.zip.GZIPInputStream(connection.inputStream)else connection.inputStream
            input.use{stream->
                val out=java.io.ByteArrayOutputStream();val buffer=ByteArray(8192)
                while(true){currentCoroutineContext().ensureActive();val n=stream.read(buffer);if(n<0)break;require(out.size()+n<=maxBytes);out.write(buffer,0,n)}
                currentCoroutineContext().ensureActive();out.toByteArray()
            }
        }finally{connection.disconnect()}
    }}
}
