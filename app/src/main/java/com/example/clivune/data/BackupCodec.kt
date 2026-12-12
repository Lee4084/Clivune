package com.example.clivune.data

import android.util.JsonReader
import android.util.JsonToken
import android.util.JsonWriter
import com.example.clivune.core.*
import java.io.*
import java.time.Instant

// Both local commits and SAF transfers use this versioned format and validator.
object BackupCodec {
    const val MAX_BYTES = 256L * 1024 * 1024
    data class Backup(val journal: Journal, val preferences: Preferences, val exportedAt: String, val watchlist:Watchlist=Watchlist())
    class BackupException(val key: String): IOException(key)
    fun filmJson(f: Film): String = org.json.JSONObject().apply {
        put("id", f.id); put("title", f.title); put("releaseYear", f.year ?: org.json.JSONObject.NULL)
        put("originalTitle",f.originalTitle ?: org.json.JSONObject.NULL); put("source",f.source); put("providerId",f.providerId ?: org.json.JSONObject.NULL); put("favorite",f.favorite)
        put("createdAt",f.createdAt);put("updatedAt",f.updatedAt)
    }.toString()
    fun parseFilm(s: String, restored: Boolean = false): Film {
        val j = org.json.JSONObject(s)
        fun optional(k: String) = if(j.isNull(k)) null else j.getString(k)
        return Film(j.getString("id"),j.getString("title"), if(j.isNull("releaseYear")) null else j.getInt("releaseYear"), j.getString("source"),optional("providerId"),j.getBoolean("favorite"),j.getString("createdAt"),j.getString("updatedAt"),restored && j.getString("source") != "manual",originalTitle=optional("originalTitle"))
    }
    fun viewingJson(v: Viewing): String = org.json.JSONObject().apply {
        put("id",v.id);put("filmId",v.filmId);put("watchedDate",v.date ?: org.json.JSONObject.NULL);put("rating",v.rating ?: org.json.JSONObject.NULL)
        put("setting",v.setting ?: org.json.JSONObject.NULL);put("mood",v.mood ?: org.json.JSONObject.NULL);put("companions",v.companions);put("oneLine",v.thought);put("privateNote",v.note);put("createdAt",v.createdAt);put("updatedAt",v.updatedAt)
    }.toString()
    fun parseViewing(s: String): Viewing {
        val j = org.json.JSONObject(s)
        fun opt(k: String) = if(j.isNull(k)) null else j.getString(k)
        return Viewing(j.getString("id"),j.getString("filmId"),opt("watchedDate"),if(j.isNull("rating")) null else j.getInt("rating"),opt("setting"),opt("mood"),j.getString("companions"),j.getString("oneLine"),j.getString("privateNote"),j.getString("createdAt"),j.getString("updatedAt"))
    }
    fun draftJson(d: Draft) = org.json.JSONObject().apply { put("film",FilmMetadataCodec.encode(d.film));put("entry",viewingJson(d.entry));put("editing",d.editing);put("base",d.baseUpdatedAt ?: org.json.JSONObject.NULL);put("existing",d.existingFilm);put("needsReselection",d.needsReselection) }.toString()
    fun parseDraft(s: String): Draft = org.json.JSONObject(s).let { Draft(FilmMetadataCodec.decode(it.getString("film")),parseViewing(it.getString("entry")),it.getBoolean("editing"),if(it.isNull("base"))null else it.getString("base"),it.getBoolean("existing"),it.optBoolean("needsReselection")) }
    fun write(out: OutputStream, journal: Journal, prefs: Preferences, watchlist:Watchlist=Watchlist()) {
        journal.validate()
        watchlist.validate()
        var bytes = 0L
        val bounded = object: FilterOutputStream(out) {
            override fun write(b: Int) { if(++bytes > MAX_BYTES) throw BackupException("b37"); this.out.write(b) }
            override fun write(b: ByteArray, off: Int, len: Int) { bytes+=len; if(bytes>MAX_BYTES) throw BackupException("b37"); this.out.write(b,off,len) }
        }
        JsonWriter(OutputStreamWriter(bounded, Charsets.UTF_8)).use { w ->
            w.beginObject().name("schemaVersion").value(2).name("exportedAt").value(Instant.now().toString())
            w.name("films").beginArray();journal.films.forEach { jsonObject(w, org.json.JSONObject(filmJson(it))) };w.endArray()
            w.name("viewings").beginArray();journal.viewings.forEach { jsonObject(w,org.json.JSONObject(viewingJson(it))) };w.endArray()
            w.name("watchlist").beginArray();watchlist.entries.forEach{jsonObject(w,org.json.JSONObject(WatchlistCodec.json(it,false)))};w.endArray()
            w.name("preferences").beginObject().name("appearance").value(prefs.appearance).name("reduceMotion").value(prefs.reduceMotion).name("wallView").value(prefs.wallMode).endObject().endObject()
        }
    }
    private fun jsonObject(w: JsonWriter, o: org.json.JSONObject) {
        w.beginObject();o.keys().forEach { k -> w.name(k);when(val v=o.get(k)){org.json.JSONObject.NULL -> w.nullValue();is Boolean -> w.value(v);is Number -> w.value(v);else -> w.value(v.toString())} };w.endObject()
    }
    private fun readObject(r: JsonReader, allowed: Set<String>): org.json.JSONObject {
        val result = org.json.JSONObject(); val seen = mutableSetOf<String>()
        r.beginObject()
        while(r.hasNext()) {
            val k=r.nextName(); require(k in allowed && seen.add(k))
            val v: Any = when(r.peek()) {
                JsonToken.NULL -> { r.nextNull();org.json.JSONObject.NULL }
                JsonToken.BOOLEAN -> r.nextBoolean()
                JsonToken.NUMBER -> { val s=r.nextString(); require(s.matches(Regex("-?\\d+")));s.toLong() }
                JsonToken.STRING -> r.nextString()
                else -> throw BackupException("b12")
            }
            when(k) {
                "favorite","reduceMotion" -> require(v is Boolean)
                "releaseYear","rating" -> require(v is Long && v in Int.MIN_VALUE..Int.MAX_VALUE || v == org.json.JSONObject.NULL)
                "reminderAt","notifiedAt" -> require(v is Long || v == org.json.JSONObject.NULL)
                "providerId","originalTitle","watchedDate","setting","mood" -> require(v is String || v == org.json.JSONObject.NULL)
                else -> require(v is String)
            }
            result.put(k,v)
        };r.endObject();require(seen == allowed);return result
    }
    fun read(input: InputStream): Backup {
        try {
            var bytes = 0L
            val bounded = object: FilterInputStream(input) {
                override fun read(): Int { val v=super.read();if(v>=0 && ++bytes>MAX_BYTES)throw BackupException("b14");return v }
                override fun read(b: ByteArray, off: Int, len: Int): Int { val n=this.`in`.read(b,off,len);if(n>0){bytes+=n;if(bytes>MAX_BYTES)throw BackupException("b14")};return n }
            }
            val films=mutableListOf<Film>();val events=mutableListOf<Viewing>();val plans=mutableListOf<WatchPlan>();var version=0;var prefs=Preferences();var at="";val seen=mutableSetOf<String>()
            JsonReader(InputStreamReader(bounded,Charsets.UTF_8)).use { r ->
                r.beginObject();while(r.hasNext()){
                    val key=r.nextName();require(seen.add(key))
                    when(key){
                        "schemaVersion" -> {version=r.nextInt();if(version !in 1..2)throw BackupException("b13")}
                        "exportedAt" -> {at=r.nextString();Instant.parse(at)}
                        "films" -> { r.beginArray();while(r.hasNext()){if(films.size>=10000)throw BackupException("b14");films+=parseFilm(readObject(r,setOf("id","source","providerId","title","originalTitle","releaseYear","favorite","createdAt","updatedAt")).toString(),true)};r.endArray() }
                        "viewings" -> {r.beginArray();while(r.hasNext()){if(events.size>=10000)throw BackupException("b14");events+=parseViewing(readObject(r,setOf("id","filmId","watchedDate","rating","setting","mood","companions","oneLine","privateNote","createdAt","updatedAt")).toString())};r.endArray()}
                        "watchlist" -> {r.beginArray();while(r.hasNext()){if(plans.size>=10000)throw BackupException("b14");plans+=WatchlistCodec.parse(readObject(r,WatchlistCodec.keys).toString())};r.endArray()}
                        "preferences" -> {val p=readObject(r,setOf("appearance","reduceMotion","wallView"));prefs=Preferences(p.getString("appearance"),p.getBoolean("reduceMotion"),p.getString("wallView"),true);require(prefs.appearance in listOf("System","Light","Dark") && prefs.wallMode in listOf("Carousel","Grid","List"))}
                        else -> throw BackupException("b12")
                    }
                };r.endObject();require(r.peek()==JsonToken.END_DOCUMENT)
            }
            require(seen==setOf("schemaVersion","exportedAt","films","viewings","preferences")+(if(version==2)setOf("watchlist")else emptySet()))
            // Restoring plans must never silently enable notifications on a different device.
            val watchlist=Watchlist(plans).also{it.validate()}
            return Backup(Journal(films,events).also{it.validate()},prefs,at,watchlist)
        } catch(e: BackupException){throw e} catch(e: Exception){throw BackupException("b12")}
    }
}
