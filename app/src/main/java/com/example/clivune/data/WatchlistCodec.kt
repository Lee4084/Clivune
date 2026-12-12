package com.example.clivune.data

import com.example.clivune.core.*
import org.json.JSONObject

object WatchlistCodec {
    val keys=setOf("id","source","providerId","title","originalTitle","releaseYear","favorite","createdAt","updatedAt","addedAt","reminderAt","notifiedAt")
    fun json(plan:WatchPlan,metadata:Boolean=true):String=JSONObject(if(metadata)FilmMetadataCodec.encode(plan.film)else BackupCodec.filmJson(plan.film)).apply{
        put("addedAt",plan.addedAt);put("reminderAt",plan.reminderAt?:JSONObject.NULL);put("notifiedAt",plan.notifiedAt?:JSONObject.NULL)
        if(metadata){put("overview",plan.film.overview);put("art",plan.film.art)}
    }.toString()
    fun parse(json:String):WatchPlan {
        val j=JSONObject(json)
        val film=FilmMetadataCodec.decode(json)
        return WatchPlan(film,j.getString("addedAt"),if(j.isNull("reminderAt"))null else j.getLong("reminderAt"),if(j.isNull("notifiedAt"))null else j.getLong("notifiedAt"))
    }
}
