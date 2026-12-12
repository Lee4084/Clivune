package com.example.clivune.catalog

import com.example.clivune.core.Film
import com.example.clivune.core.characters
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.UUID

class CatalogHttpException(val status: Int): IOException()

/** CC0 structured metadata only. Never fetches posters, Wikipedia prose, or playback URLs. */
class WikidataCatalog(
    private val request: suspend (Map<String,String>) -> String = { WikidataHttp.get(it) }
): CatalogProvider {
    @Volatile private var blockedUntil=0L
    private data class Cached(val at: Long, val films: List<Film>)
    private val cache=object: LinkedHashMap<String,Cached>(16,0.75f,true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String,Cached>?)=size>16
    }
    override suspend fun search(query: String, year: Int?): SearchState {
        val text=query.trim()
        if(text.isBlank())return SearchState.Idle
        if(characters(text)>120)return SearchState.PageError
        return try {
            val key=text.lowercase(java.util.Locale.ROOT)
            val cached=synchronized(cache){cache[key]}
            val films=if(cached!=null && System.nanoTime()-cached.at<300_000_000_000L)cached.films else {
                if(System.nanoTime()<blockedUntil)return SearchState.RateLimited
                val ids=linkedSetOf<String>()
                // Chinese and English aliases are searched separately; metadata remains bilingual.
                val languages=if(text.any{it in '\u3400'..'\u9fff'})listOf("zh","en")else listOf("en")
                for(language in languages){
                    currentCoroutineContext().ensureActive()
                    val result=json(mapOf("action" to "wbsearchentities","search" to text,"language" to language,"uselang" to language,"type" to "item","limit" to "20"))
                    val hits=result.getJSONArray("search")
                    for(i in 0 until hits.length())hits.getJSONObject(i).getString("id").takeIf{it.matches(Regex("Q[1-9][0-9]*"))}?.let{ids.add(it)}
                }
                if(ids.isEmpty())emptyList()else {
                    val records=entities(ids,"labels|descriptions|claims")
                    val classes=mutableMapOf<String,Set<String>>()
                    val direct=records.values.flatMap{entityIds(it,"P31")}.toSet()
                    var pending=direct-setOf("Q11424")
                    // Bound graph traversal and payload sizes, including for malformed upstream data.
                    repeat(5){
                        if(pending.isNotEmpty()){
                            val batch=pending.take(50).toSet()
                            val parents=entities(batch,"claims")
                            batch.forEach{id->classes[id]=parents[id]?.let{entityIds(it,"P279")}?:emptySet()}
                            pending=classes.values.flatten().toSet()-classes.keys-"Q11424"
                        }
                    }
                    fun isFilm(id:String):Boolean {
                        val seen=mutableSetOf<String>()
                        val queue=java.util.ArrayDeque<String>();queue.add(id)
                        while(queue.isNotEmpty()){
                            val next=queue.removeFirst()
                            if(next=="Q11424")return true
                            if(seen.add(next))classes[next].orEmpty().forEach{queue.add(it)}
                        }
                        return false
                    }
                    ids.mapNotNull{id->records[id]?.takeIf{entityIds(it,"P31").any{type->isFilm(type)}}?.let{toFilm(id,it)}}
                }.also{ synchronized(cache){cache[key]=Cached(System.nanoTime(),it)} }
            }
            currentCoroutineContext().ensureActive()
            films.filter{year==null || it.year==year}.let{if(it.isEmpty())SearchState.Empty else SearchState.Content(it,SearchOrigin.ONLINE)}
        }catch(e:CancellationException){throw e}
        catch(e:CatalogHttpException){when(e.status){429->{blockedUntil=System.nanoTime()+30_000_000_000L;SearchState.RateLimited};403,401,503->SearchState.Unavailable;else->SearchState.PageError}}
        // A reachable network can still fail to connect to this particular service.
        catch(e:java.net.SocketTimeoutException){SearchState.Unavailable}
        catch(e:javax.net.ssl.SSLException){SearchState.Unavailable}
        catch(e:IOException){SearchState.Offline}
        catch(e:Exception){SearchState.PageError}
    }
    private suspend fun json(params:Map<String,String>):JSONObject {
        val result=JSONObject(request(params+mapOf("format" to "json","maxlag" to "5")))
        if(result.has("error")){
            if(result.getJSONObject("error").optString("code") in setOf("maxlag","ratelimited"))throw CatalogHttpException(429)
            throw IllegalStateException("Invalid catalog response")
        }
        return result
    }
    private suspend fun entities(ids:Set<String>,props:String):Map<String,JSONObject> {
        val result=json(mapOf("action" to "wbgetentities","ids" to ids.joinToString("|"),"props" to props,"languages" to "en|mul|zh|zh-hans|zh-hant")).getJSONObject("entities")
        return ids.mapNotNull{id->result.optJSONObject(id)?.takeUnless{it.has("missing") }?.let{id to it}}.toMap()
    }
    private fun values(entity:JSONObject,property:String):List<Any> {
        val statements=entity.optJSONObject("claims")?.optJSONArray(property)?:return emptyList()
        return (0 until statements.length()).mapNotNull{i->statements.optJSONObject(i)?.takeUnless{it.optString("rank")=="deprecated"}?.optJSONObject("mainsnak")?.optJSONObject("datavalue")?.opt("value")}
    }
    private fun entityIds(e:JSONObject,p:String)=values(e,p).mapNotNull{(it as? JSONObject)?.optString("id")?.takeIf{id->id.matches(Regex("Q[1-9][0-9]*"))}}.toSet()
    private fun localized(e:JSONObject,prop:String,langs:List<String>)=langs.firstNotNullOfOrNull{e.optJSONObject(prop)?.optJSONObject(it)?.optString("value")?.takeIf{v->v.isNotBlank()}}?.take(500)
    private fun toFilm(id:String,e:JSONObject):Film? {
        val english=localized(e,"labels",listOf("en","mul"))
        val chinese=localized(e,"labels",listOf("zh-hans","zh","zh-hant"))
        val title=english?:return null
        val en=localized(e,"descriptions",listOf("en"))
        val year=values(e,"P577").mapNotNull{(it as? JSONObject)?.optString("time")?.let{time->Regex("^\\+([0-9]{4})-").find(time)?.groupValues?.get(1)?.toIntOrNull()}}.minOrNull()
        return Film(id=UUID.nameUUIDFromBytes("wikidata:$id".toByteArray(Charsets.UTF_8)).toString(),title=title,year=year,source="wikidata",providerId=id,originalTitle=chinese?.takeIf{it!=title},overview=en.orEmpty())
    }
}

internal object WikidataHttp {
    suspend fun get(params:Map<String,String>):String=withContext(Dispatchers.IO){
        val query=params.entries.joinToString("&"){(k,v)->"${URLEncoder.encode(k,"UTF-8")}=${URLEncoder.encode(v,"UTF-8")}"}
        val connection=URL("https://www.wikidata.org/w/api.php?$query").openConnection() as HttpURLConnection
        try {
            connection.connectTimeout=12_000;connection.readTimeout=15_000
            connection.instanceFollowRedirects=false
            connection.setRequestProperty("User-Agent","Clivune/1.0 (Android movie journal; mailto:clivuneapp@gmail.com)")
            connection.setRequestProperty("Accept","application/json")
            val status=connection.responseCode
            if(status!=200)throw CatalogHttpException(status)
            val bytes=connection.inputStream.use{input->
                val output=java.io.ByteArrayOutputStream()
                val buffer=ByteArray(8192)
                while(true){
                    currentCoroutineContext().ensureActive()
                    val count=input.read(buffer)
                    if(count<0)break
                    require(output.size()+count<=2_000_000)
                    output.write(buffer,0,count)
                }
                output.toByteArray()
            }
            require(bytes.size<=2_000_000)
            currentCoroutineContext().ensureActive()
            String(bytes,Charsets.UTF_8)
        }finally{connection.disconnect()}
    }
}
