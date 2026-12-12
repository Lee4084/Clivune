package com.example.clivune.core

import org.junit.Assert.*
import org.junit.Test

class WatchlistTest {
    private val film=Film(title="Quiet Orbit",year=2024,source="demo",providerId="fictional-1")
    @Test fun addingAndPlanningDoesNotCreateViewingEvents() {
        val list=Watchlist().add(film).setReminder(film.id,2000,1000)
        assertEquals(1,list.entries.size);assertEquals(2000L,list.entries.single().reminderAt)
        assertTrue(Journal().viewings.isEmpty())
    }
    @Test fun sourceIdentityDeduplicatesAndPreservesOriginalPlan() {
        val first=Watchlist().add(film).setReminder(film.id,2000,1000)
        val next=first.add(film.copy(id=uuid()))
        assertEquals(first,next)
        assertTrue(next.afterViewing(film.copy(id=uuid())).entries.isEmpty())
    }
    @Test fun cancellingReminderPreservesFilmAndResetsDelivery() {
        val list=Watchlist(listOf(WatchPlan(film,reminderAt=2000,notifiedAt=2001)))
        val cancelled=list.setReminder(film.id,null,1000).entries.single()
        assertNull(cancelled.reminderAt);assertNull(cancelled.notifiedAt)
    }
    @Test fun pastOrInvalidReminderIsRejected() {
        for(time in listOf(999L,1000L))try{Watchlist().add(film).setReminder(film.id,time,1000);fail()}catch(_:IllegalArgumentException){}
    }
    @Test fun staleOrRepeatedAlarmCannotBeDelivered() {
        val plan=WatchPlan(film,reminderAt=2000)
        assertFalse(plan.isDue(1000,2000));assertFalse(plan.isDue(3000,1999));assertTrue(plan.isDue(2000,2000))
        assertFalse(plan.copy(notifiedAt=2001).isDue(3000,2000))
    }
    @Test fun removingOrLoggingOnlyAffectsMatchingFilm() {
        val other=Film(title="Paper Harbor")
        val list=Watchlist().add(film).add(other)
        assertEquals(listOf(other),list.afterViewing(film).entries.map{it.film})
        assertEquals(listOf(other),list.remove(film.id).entries.map{it.film})
    }
    @Test fun refreshedPublicDetailsKeepIdentityFavoritePlansAndIndependentViewings() {
        val old=Film(title="Quiet Orbit",year=2024,source="justwatch",providerId="tm123",favorite=true)
        val fresh=old.copy(id=uuid(),favorite=false,overview="New public description",details=FilmDetails("/us/movie/quiet-orbit",complete=true))
        val list=Watchlist().add(old).setReminder(old.id,2000,1000).add(fresh)
        assertEquals(old.id,list.entries.single().film.id);assertEquals(2000L,list.entries.single().reminderAt)
        assertTrue(list.entries.single().film.favorite);assertEquals(fresh.overview,list.entries.single().film.overview)
        val first=Viewing(filmId=old.id,date=null)
        val journal=Journal().save(old,first).save(old.enrichedWith(fresh),Viewing(filmId=old.id,date=null))
        assertEquals(1,journal.films.size);assertEquals(2,journal.viewings.size);assertTrue(journal.viewings.all{it.date==null})
        assertEquals(fresh.overview,journal.films.single().overview);assertTrue(journal.films.single().favorite)
    }
}
