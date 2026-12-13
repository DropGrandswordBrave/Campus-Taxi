package edu.kmu.campustaxi

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class DomainTest {
    @Test
    fun kilometreBoundary() {
        assertEquals(4700L, fare(4000, 1000))
        assertEquals(5400L, fare(4000, 1001))
        assertEquals(6800L, fare(4000, 3200))
    }

    @Test
    fun demoFare() {
        assertEquals(5400L, fare(4000, 1250))
        assertEquals(7400L, fare(6000, 1250))
    }

    @Test
    fun invalidDistances() {
        for (metres in listOf(-1, 0, 100001)) {
            try {
                fare(4000, metres)
                fail("Accepted $metres")
            } catch (_: IllegalArgumentException) {
                // Expected validation.
            }
        }
    }

    @Test
    fun terminalStatesNeverAdvance() {
        for (from in terminalStatuses) {
            for (to in statuses) assertFalse(canMove(from, to))
        }
    }

    @Test
    fun cancellationWindow() {
        assertTrue(canCancel("SEARCHING"))
        assertTrue(canCancel("ARRIVING"))
        assertFalse(canCancel("IN_PROGRESS"))
        assertFalse(canCancel("COMPLETED"))
    }

    @Test
    fun demoRoutes() = runBlocking {
        val routes = Routes()
        val campus = Catalog.places[0]
        val station = Catalog.places[1]
        assertNull(routes.preview(campus, campus))
        val preview = requireNotNull(routes.preview(campus, station))
        assertEquals(1250, preview.metres)
        assertEquals(listOf(campus, station), preview.points)
        assertNull(routes.preview(campus, Place("unknown", "Unknown", 35.0, 128.0)))
    }
}
