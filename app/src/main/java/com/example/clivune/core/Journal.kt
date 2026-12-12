package com.example.clivune.core

import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

fun uuid(): String = UUID.randomUUID().toString()
fun characters(s: String) = s.codePointCount(0, s.length)
data class FilmDetails(val sourcePath:String,val posterUrl:String?=null,val directors:List<String> = emptyList(),val cast:List<String> = emptyList(),val genres:List<String> = emptyList(),val runtimeMinutes:Int?=null,val complete:Boolean=false)
data class Film(val id: String = uuid(), val title: String, val year: Int? = null, val source: String = "manual", val providerId: String? = null, val favorite: Boolean = false, val createdAt: String = java.time.Instant.now().toString(), val updatedAt: String = createdAt, val pendingRestore: Boolean = false, val overview: String = "", val art: Int = 0, val originalTitle: String? = null,val details:FilmDetails?=null)
fun Film.enrichedWith(other:Film):Film = if(source=="justwatch" && source==other.source && providerId!=null && providerId==other.providerId && other.details?.complete==true)
    copy(overview=other.overview,details=other.details,pendingRestore=false)else this
data class Viewing(val id: String = uuid(), val filmId: String, val date: String? = LocalDate.now().toString(), val rating: Int? = null, val setting: String? = null, val mood: String? = null, val companions: String = "", val thought: String = "", val note: String = "", val createdAt: String = java.time.Instant.now().toString(), val updatedAt: String = createdAt)
data class Draft(val film: Film, val entry: Viewing, val editing: Boolean = false, val baseUpdatedAt: String? = null, val existingFilm: Boolean = false, val needsReselection: Boolean = false)
// A stale edit becomes a distinct event. A missing film cannot be silently resurrected.
fun Draft.asNew(currentFilm: Film?): Draft {
    val now=java.time.Instant.now().toString()
    return copy(film=currentFilm?:film,entry=entry.copy(id=uuid(),filmId=currentFilm?.id?:entry.filmId,createdAt=now,updatedAt=now),editing=false,baseUpdatedAt=null,existingFilm=currentFilm!=null,needsReselection=currentFilm==null)
}
data class Preferences(val appearance: String = "System", val reduceMotion: Boolean = false, val wallMode: String = "Carousel", val onboarding: Boolean = false, val lastBackup: String? = null)
data class Filter(val month: YearMonth? = null, val year: Int? = null, val rating: Int? = null, val unrated: Boolean = false, val favorites: Boolean = false, val query: String = "") : java.io.Serializable
data class FilmCard(val film: Film, val events: List<Viewing>) { val latest get() = events.first() }
data class Recap(val month: YearMonth, val events: List<Viewing>, val top: List<FilmCard>, val moods: Map<String, Int>) { val films get() = events.map { it.filmId }.distinct().size }
val eventOrder = compareByDescending<Viewing> { it.date ?: "" }.thenByDescending { it.createdAt }.thenByDescending { it.id }
val settings = listOf("Home", "Cinema", "Other")
val moods = listOf("Relaxed", "Moved", "Excited", "Thoughtful", "Mixed")

data class Journal(val films: List<Film> = emptyList(), val viewings: List<Viewing> = emptyList()) {
    fun wall(filter: Filter = Filter()): List<FilmCard> = viewings.filter { event ->
        (filter.month == null || event.date?.startsWith(filter.month.toString()) == true) &&
        (filter.year == null || event.date?.startsWith(filter.year.toString() + "-") == true)
    }.groupBy { it.filmId }.mapNotNull { (id, entries) -> films.find { it.id == id }?.let { FilmCard(it, entries.sortedWith(eventOrder)) } }
        .filter { (!filter.favorites || it.film.favorite) && (it.film.title.contains(filter.query, true) || it.film.originalTitle?.contains(filter.query,true)==true) &&
            (filter.rating == null || it.latest.rating == filter.rating) && (!filter.unrated || it.latest.rating == null) }
        .sortedWith { a, b -> eventOrder.compare(a.latest, b.latest) }
    fun recap(month: YearMonth): Recap {
        val entries = viewings.filter { it.date?.startsWith(month.toString()) == true }.sortedWith(eventOrder)
        val top = wall(Filter(month = month)).filter { it.latest.rating != null }.sortedWith(
            compareByDescending<FilmCard> { it.latest.rating }.thenByDescending { it.latest.date }.thenBy { it.film.title.lowercase() }.thenBy { it.film.id }).take(3)
        return Recap(month, entries, top, entries.mapNotNull { it.mood }.groupingBy { it }.eachCount())
    }
    fun save(film: Film, entry: Viewing): Journal {
        require(entry.filmId == film.id)
        require(entry.date == null || LocalDate.parse(entry.date) <= LocalDate.now())
        require(entry.rating == null || entry.rating in 1..5)
        require(characters(entry.thought) <= 120 && characters(entry.companions) <= 80 && characters(entry.note) <= 2000)
        require(entry.setting == null || entry.setting in settings)
        require(entry.mood == null || entry.mood in moods)
        require(viewings.any { it.id == entry.id } || viewings.size < 10000) { "B36" }
        val result = copy(films = if (films.any { it.id == film.id }) films.map{if(it.id==film.id)it.enrichedWith(film)else it} else films + film,
            viewings = viewings.filterNot { it.id == entry.id } + entry)
        result.validate()
        return result
    }
    fun deleteViewing(id: String): Journal {
        val events = viewings.filterNot { it.id == id }
        return Journal(films.filter { f -> events.any { it.filmId == f.id } }, events)
    }
    fun deleteFilm(id: String) = Journal(films.filterNot { it.id == id }, viewings.filterNot { it.filmId == id })
    fun match(oldId: String, candidate: Film): Journal {
        val old = films.first { it.id == oldId }
        val target = films.find { it.id == candidate.id } ?: candidate
        val merged = target.copy(favorite = old.favorite || target.favorite)
        return Journal(films.filterNot { it.id == oldId || it.id == target.id } + merged, viewings.map { if (it.filmId == oldId) it.copy(filmId = target.id, updatedAt = java.time.Instant.now().toString()) else it }).also { it.validate() }
    }
    fun validate() {
        require(viewings.size <= 10000) { "B14" }
        require(films.map { it.id }.distinct().size == films.size && viewings.map { it.id }.distinct().size == viewings.size)
        val filmIds=films.map{it.id}.toSet()
        val referencedFilms=viewings.map{it.filmId}.toSet()
        val identities = films.filter { it.providerId != null }.map { it.source to it.providerId }
        require(identities.distinct().size == identities.size)
        films.forEach { f ->
            require(UUID.fromString(f.id).toString()==f.id); java.time.Instant.parse(f.createdAt); java.time.Instant.parse(f.updatedAt)
            require(f.originalTitle == null || characters(f.originalTitle) <= 500)
            require(f.source in listOf("manual", "demo", "tmdb", "wikidata", "amj51", "justwatch"))
            require(f.title.isNotBlank() && characters(f.title) <= if(f.source == "manual") 120 else 500)
            require(f.source == "manual" && f.providerId == null || f.source != "manual" && !f.providerId.isNullOrBlank() && characters(f.providerId) <= 128)
            require(f.source != "amj51" || f.providerId?.matches(Regex("[1-9][0-9]*"))==true)
            require(f.source != "wikidata" || f.providerId?.matches(Regex("Q[1-9][0-9]*"))==true)
            require(f.source != "justwatch" || f.providerId?.matches(Regex("tm[1-9][0-9]{0,11}"))==true)
            require(f.source != "manual" || f.year == null || f.year in 1888..LocalDate.now().year + 5)
            require(f.id in referencedFilms)
        }
        viewings.forEach { v ->
            require(UUID.fromString(v.id).toString()==v.id); java.time.Instant.parse(v.createdAt); java.time.Instant.parse(v.updatedAt)
            require(v.filmId in filmIds)
            require(v.date == null || LocalDate.parse(v.date) <= LocalDate.now())
            require(v.rating == null || v.rating in 1..5)
            require(v.setting == null || v.setting in settings); require(v.mood == null || v.mood in moods)
            require(characters(v.thought) <= 120 && characters(v.note) <= 2000 && characters(v.companions) <= 80)
        }
    }
}

object DemoData {
    private fun id(n: Int) = UUID.nameUUIDFromBytes("clivune-fictional-$n".toByteArray()).toString()
    val films = listOf(
        Film(id(1), "Quiet Orbit", 2024, "demo", "fictional-1", true, overview = "A radio operator hears a familiar voice beyond the station.", art = 1),
        Film(id(2), "Paper Harbor", 2023, "demo", "fictional-2", overview = "Two neighbors rebuild a paper boat after a storm.", art = 2),
        Film(id(3), "The Blue Hour Train", 2025, "demo", "fictional-3", overview = "A late train connects three strangers before sunrise.", art = 3),
        Film(id(4), "Orchard Lights", 2022, "demo", "fictional-4", overview = "A family returns to an orchard for one last summer.", art = 4),
        Film(id(5), "The Last Lantern", 2021))
    val alternate = Film(id(6), "Quiet Orbit", 1998, "demo", "fictional-6", art = 1)
    fun journal(): Journal {
        fun event(n: Int, film: Int, date: String?, rating: Int?, setting: String? = null, mood: String? = null, companions: String = "", thought: String = "", note: String = "") = Viewing(id(100+n), films[film-1].id, date, rating, setting, mood, companions, thought, note, "2026-12-01T00:00:0${n}Z", "2026-12-01T00:00:0${n}Z")
        return Journal(films, listOf(
            event(1,1,"2026-10-10",4,"Home","Thoughtful",thought="A quiet story that stayed with me."),
            event(2,1,"2026-11-03",5,"Cinema","Moved","Sam","The ending felt different this time.","We talked about the final scene on the way home."),
            event(3,2,"2026-11-08",4,"Home","Relaxed",thought="Small moments, beautifully told."),
            event(4,3,"2026-11-15",null,"Cinema"),
            event(5,4,"2026-11-21",4,"Home","Relaxed","Family","A warm film for a quiet evening."),
            event(6,1,"2026-11-28",4,"Home","Thoughtful",thought="I noticed the sound design this time."),
            event(7,5,null,3,thought="I remember the feeling, not the date.")))
    }
}
