package com.example.clivune.catalog

import com.example.clivune.core.Film
import com.example.clivune.data.BackupCodec
import org.json.JSONObject

/** Local screen state, distinct from the deliberately minimal exported backup format. */
object FilmSelectionState {
    fun encode(film:Film):String=com.example.clivune.data.FilmMetadataCodec.encode(film)
    fun decode(json:String):Film=com.example.clivune.data.FilmMetadataCodec.decode(json)
}
