package edu.kmu.campustaxi

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainTest {
    @Test fun fareIsRoundedToHundreds() {
        val trip = Trip(from = "Main Gate", to = "Edward Library", farewon = Domain.fareWon(2.5, 12))
        assertEquals(4900, trip.farewon)
    }

    @Test fun invalidDistanceHasNoFare() {
        assertEquals(0, Domain.fareWon(-1.0, 10))
        assertEquals(0, Domain.fareWon(Double.NaN, 10))
    }

    @Test fun nightFareIncludesSurcharge() {
        assertEquals(5900, Domain.fareWon(2.5, 12, night = true))
    }

    @Test fun bookingNeedsDistinctLocationsAndSchedule() {
        assertTrue(Domain.canBook("Main Gate", "Library", "2026-12-13", "10:30"))
        assertFalse(Domain.canBook("Main Gate", "main gate", "2026-12-13", "10:30"))
        assertFalse(Domain.canBook("Main Gate", "Library", "", "10:30"))
    }

    @Test fun placeSearchMatchesNameAndDetailIgnoringCase() {
        val place = Place("library", "Edward Library", "Seongseo Campus")
        assertTrue(Domain.matchesPlace(place, "edward"))
        assertTrue(Domain.matchesPlace(place, "CAMPUS"))
        assertFalse(Domain.matchesPlace(place, "airport"))
    }

    @Test fun cancellationDependsOnTripStatus() {
        assertTrue(Domain.cancellationAllowed("pending"))
        assertTrue(Domain.cancellationAllowed("ACCEPTED"))
        assertFalse(Domain.cancellationAllowed("completed"))
    }
}
