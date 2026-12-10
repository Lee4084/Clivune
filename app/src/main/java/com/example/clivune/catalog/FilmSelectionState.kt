package com.example.clivune.catalog

import com.example.clivune.core.Film
import com.example.clivune.data.BackupCodec
import org.json.JSONObject

/** Local screen state, distinct from the deliberately minimal exported backup format. */
object FilmSelectionState {
    fun encode(film:Film):String=JSONObject(BackupCodec.filmJson(film))
        .put("overview",film.overview).put("art",film.art).put("pendingRestore",film.pendingRestore).toString()
    fun decode(json:String):Film {
        val extras=JSONObject(json)
        return BackupCodec.parseFilm(json).copy(overview=extras.optString("overview"),art=extras.optInt("art"),pendingRestore=extras.optBoolean("pendingRestore"))
    }
}
