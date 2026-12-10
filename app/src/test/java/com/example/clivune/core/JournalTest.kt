package com.example.clivune.core

import org.junit.Assert.*
import org.junit.Test
import java.time.YearMonth

class JournalTest {
    private val sample = DemoData.journal()
    @Test fun oneCardPerFilmAndUnknownLast() {
        val wall = sample.wall()
        assertEquals(5, wall.size)
        assertEquals(7, wall.sumOf { it.events.size })
        assertEquals(listOf("Quiet Orbit", "Orchard Lights", "The Blue Hour Train", "Paper Harbor", "The Last Lantern"), wall.map { it.film.title })
        assertEquals(4, wall.first().latest.rating)
    }
    @Test fun monthlyRatingUsesLatestEventThenCountsAllEvents() {
        val november = YearMonth.of(2026, 11)
        assertTrue(sample.wall(Filter(month = november, rating = 5)).isEmpty())
        val four = sample.wall(Filter(month = november, rating = 4))
        assertEquals(3, four.size)
        assertEquals(4, four.sumOf { it.events.size })
        assertEquals(2, sample.wall(Filter(month = november, favorites = true)).sumOf { it.events.size })
    }
    @Test fun recapExcludesUnknownAndUsesExactMoods() {
        val recap = sample.recap(YearMonth.of(2026, 11))
        assertEquals(4, recap.films)
        assertEquals(5, recap.events.size)
        assertEquals(listOf("Quiet Orbit", "Orchard Lights", "Paper Harbor"), recap.top.map { it.film.title })
        assertEquals(mapOf("Relaxed" to 2, "Moved" to 1, "Thoughtful" to 1), recap.moods)
        assertTrue(sample.recap(YearMonth.of(2026, 12)).events.isEmpty())
    }
    @Test fun saveIsIdempotentAndLastDeletionRemovesFilm() {
        val entry = sample.viewings.last()
        assertEquals(7, sample.save(sample.films.last(), entry).viewings.size)
        val deleted = sample.deleteViewing(entry.id)
        assertEquals(4, deleted.films.size)
        assertEquals(6, deleted.viewings.size)
    }
    @Test fun matchingPreservesEventIdsAndFavorite() {
        val old = sample.films.first()
        val target = sample.films[1]
        val matched = sample.match(old.id, target)
        assertEquals(sample.viewings.map { it.id }.toSet(), matched.viewings.map { it.id }.toSet())
        assertEquals(4, matched.viewings.count { it.filmId == target.id })
        assertTrue(matched.films.first { it.id == target.id }.favorite)
    }
    @Test fun futureDatesAndInvalidRatingsAreRejected() {
        assertThrows(IllegalArgumentException::class.java) { sample.save(sample.films.first(), sample.viewings.first().copy(date = java.time.LocalDate.now().plusDays(1).toString())) }
        assertThrows(IllegalArgumentException::class.java) { sample.save(sample.films.first(), sample.viewings.first().copy(rating = 0)) }
    }

    @Test fun limitRejectsNewButAllowsEdit() {
        val film=sample.films.first()
        val events=(1..10000).map { Viewing(filmId=film.id,date=null) }
        val full=Journal(listOf(film),events)
        assertEquals(10000,full.save(film,events.first().copy(rating=5)).viewings.size)
        assertThrows(IllegalArgumentException::class.java){full.save(film,Viewing(filmId=film.id,date=null))}
    }
    @Test fun unknownRatingIsNotBorrowedAndNullMoodIsNotMixed() {
        val film=sample.films.first()
        val updated=sample.save(film,Viewing(filmId=film.id,date="2026-12-01",rating=null))
        assertNull(updated.wall().first().latest.rating)
        assertFalse(updated.recap(YearMonth.of(2026,12)).moods.containsKey("Mixed"))
    }
    @Test fun dateEditUpdatesBothMonthCounts() {
        val e=sample.viewings[1]
        val updated=sample.save(sample.films.first(),e.copy(date="2026-10-31"))
        assertEquals(4,updated.recap(YearMonth.of(2026,11)).events.size)
        assertEquals(2,updated.recap(YearMonth.of(2026,10)).events.size)
    }

    @Test fun staleDraftAsNewKeepsFieldsAndRequiresReselectionWhenFilmIsGone() {
        val entry=sample.viewings[1]
        val draft=Draft(sample.films.first(),entry,true,entry.updatedAt,true)
        val missing=draft.asNew(null)
        assertFalse(missing.editing)
        assertTrue(missing.needsReselection)
        assertNotEquals(entry.id,missing.entry.id)
        assertEquals(entry.note,missing.entry.note)
        val current=sample.films[1]
        val rebound=draft.asNew(current)
        assertEquals(current.id,rebound.entry.filmId)
        assertFalse(rebound.needsReselection)
        assertNull(rebound.baseUpdatedAt)
    }

    @Test fun providerYearIsKeptWhileManualYearIsValidated() {
        val candidate=Film(title="Fictional provider year",year=5000,source="demo",providerId="fictional-year-test")
        val saved=Journal().save(candidate,Viewing(filmId=candidate.id,date=null))
        assertEquals(5000,saved.films.first().year)
        val manual=Film(title="Manual year",year=5000)
        assertThrows(IllegalArgumentException::class.java){Journal().save(manual,Viewing(filmId=manual.id,date=null))}
    }
}
