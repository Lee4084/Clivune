package com.example.clivune.core

import java.time.Instant
import java.util.UUID

fun Film.sameIdentity(other:Film):Boolean = id==other.id ||
    (providerId!=null && source==other.source && providerId==other.providerId) ||
    (source=="manual" && other.source=="manual" && title.trim().equals(other.title.trim(),true) && year==other.year)

data class WatchPlan(val film:Film, val addedAt:String=Instant.now().toString(), val reminderAt:Long?=null, val notifiedAt:Long?=null) {
    fun isDue(now:Long,scheduled:Long)=reminderAt==scheduled && scheduled<=now && notifiedAt==null
}
data class Watchlist(val entries:List<WatchPlan> = emptyList()) {
    fun find(film:Film)=entries.find{it.film.sameIdentity(film)}
    fun add(film:Film):Watchlist=if(find(film)!=null)copy(entries=entries.map{if(it.film.sameIdentity(film))it.copy(film=it.film.enrichedWith(film))else it})else copy(entries=entries+WatchPlan(film)).also{it.validate()}
    fun remove(id:String)=copy(entries=entries.filterNot{it.film.id==id})
    fun afterViewing(film:Film)=copy(entries=entries.filterNot{it.film.sameIdentity(film)})
    fun setReminder(id:String,time:Long?,now:Long=System.currentTimeMillis()):Watchlist {
        require(time==null || time>now)
        require(entries.any{it.film.id==id})
        return copy(entries=entries.map{if(it.film.id==id)it.copy(reminderAt=time,notifiedAt=null)else it})
    }
    fun validate() {
        require(entries.size<=10000)
        val seen=mutableListOf<Film>()
        entries.forEach{plan->
            val film=plan.film
            require(seen.none{it.sameIdentity(film)});seen.add(film)
            require(UUID.fromString(film.id).toString()==film.id)
            require(film.title.isNotBlank() && characters(film.title)<=if(film.source=="manual")120 else 500)
            require(film.source in listOf("manual","demo","tmdb","wikidata","amj51","justwatch"))
            require((film.source=="manual" && film.providerId==null) || (film.source!="manual" && !film.providerId.isNullOrBlank() && characters(film.providerId)<=128))
            require(film.source!="wikidata" || film.providerId?.matches(Regex("Q[1-9][0-9]*"))==true)
            require(film.source!="amj51" || film.providerId?.matches(Regex("[1-9][0-9]*"))==true)
            require(film.source!="justwatch" || film.providerId?.matches(Regex("tm[1-9][0-9]{0,11}"))==true)
            require(film.originalTitle==null || characters(film.originalTitle)<=500)
            require(film.year==null || film.year in 1..9999)
            require(film.source!="manual" || film.year==null || film.year in 1888..java.time.LocalDate.now().year+5)
            Instant.parse(plan.addedAt);Instant.parse(film.createdAt);Instant.parse(film.updatedAt)
            require(plan.reminderAt==null || plan.reminderAt in 1..253402300799000L)
            require(plan.notifiedAt==null || plan.reminderAt!=null && plan.notifiedAt>=plan.reminderAt)
        }
    }
}
