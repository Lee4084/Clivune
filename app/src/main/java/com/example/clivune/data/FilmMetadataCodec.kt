package com.example.clivune.data

import com.example.clivune.catalog.JustWatchUrls
import com.example.clivune.core.*
import org.json.*

/** Public display metadata stored locally, separately from the deliberately minimal exported format. */
object FilmMetadataCodec {
    fun encode(film:Film):String=JSONObject(BackupCodec.filmJson(film)).apply{
        put("overview",film.overview);put("art",film.art);put("pendingRestore",film.pendingRestore)
        film.details?.let{d->put("details",JSONObject().put("sourcePath",d.sourcePath).put("posterUrl",d.posterUrl?:JSONObject.NULL)
            .put("directors",JSONArray(d.directors)).put("cast",JSONArray(d.cast)).put("genres",JSONArray(d.genres))
            .put("runtimeMinutes",d.runtimeMinutes?:JSONObject.NULL).put("complete",d.complete))}
    }.toString()
    fun decode(text:String):Film {
        val json=JSONObject(text)
        val film=BackupCodec.parseFilm(text)
        val d=json.optJSONObject("details")
        fun names(key:String):List<String>{val a=d?.optJSONArray(key)?:return emptyList();return (0 until minOf(a.length(),24)).mapNotNull{a.optString(it).takeIf{n->n.isNotBlank()&&n.length<=120}}}
        val details=if(film.source=="justwatch" && d!=null && JustWatchUrls.safePath(d.optString("sourcePath")))FilmDetails(
            d.getString("sourcePath"),d.optString("posterUrl").takeIf{JustWatchUrls.safePoster(it)},names("directors"),names("cast"),names("genres"),
            d.optInt("runtimeMinutes").takeIf{it in 1..3000},d.optBoolean("complete"))else null
        return film.copy(overview=json.optString("overview").take(12000),art=json.optInt("art"),pendingRestore=json.optBoolean("pendingRestore"),details=details)
    }
}
