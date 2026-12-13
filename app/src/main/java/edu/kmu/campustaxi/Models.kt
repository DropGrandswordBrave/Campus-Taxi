package edu.kmu.campustaxi

import com.google.firebase.database.PropertyName
import java.util.Locale

data class Place(val id: String, val name: String, val detail: String = "")

object Catalog {
    val places = listOf(
        Place("main-gate", "Main Gate", "Keimyung University"),
        Place("east-gate", "East Gate", "Daegu"),
        Place("campus-center", "Campus Center", "Seongseo Campus"),
        Place("library", "Edward Library", "Seongseo Campus"),
        Place("dormitory", "Dormitory", "Keimyung University"),
        Place("station", "Keimyung University Station", "Daegu Metro Line 2"),
        Place("dongsan", "Dongsan Hospital", "Daegu")
    )
}

data class Trip(
    var id: String = "",
    var from: String = "",
    var to: String = "",
    var date: String = "",
    var time: String = "",
    var status: String = "REQUESTED",
    var distanceKm: Double = 0.0,
    var durationMin: Int = 0,
    @get:PropertyName("farewon") @set:PropertyName("farewon") var farewon: Int = 0,
    var driverName: String = "",
    var createdAt: Long = System.currentTimeMillis()
)

data class BookingRequest(
    var id: String = "",
    var uid: String = "",
    var from: String = "",
    var to: String = "",
    var date: String = "",
    var time: String = "",
    var passengers: Int = 1,
    var note: String = "",
    var status: String = "PENDING",
    var farewon: Int = 0,
    var createdAt: Long = System.currentTimeMillis()
)

data class Ride(
    var id: String = "",
    var driverName: String = "",
    var from: String = "",
    var to: String = "",
    var departureTime: String = "",
    var seats: Int = 0,
    var farewon: Int = 0
)

object Domain {
    fun fareWon(distanceKm: Double, durationMin: Int, night: Boolean = false): Int {
        if (!distanceKm.isFinite() || distanceKm <= 0.0) return 0
        val base = 1200 + (distanceKm * 1000).toInt() + (durationMin.coerceAtLeast(0) * 100)
        val rounded = ((base + 99) / 100) * 100
        return if (night) (rounded * 1.2).toInt().let { ((it + 99) / 100) * 100 } else rounded
    }

    fun canBook(from: String, to: String, date: String, time: String): Boolean =
        from.isNotBlank() && to.isNotBlank() && !from.equals(to, ignoreCase = true) && date.isNotBlank() && time.isNotBlank()

    fun matchesPlace(place: Place, query: String): Boolean =
        query.isBlank() || place.name.contains(query.trim(), ignoreCase = true) || place.detail.contains(query.trim(), ignoreCase = true)

    fun normalizeStatus(status: String): String = status.trim().uppercase(Locale.ROOT).ifBlank { "REQUESTED" }

    fun formatDistance(distanceKm: Double): String = "%.1f km".format(Locale.ROOT, distanceKm.coerceAtLeast(0.0))

    fun cancellationAllowed(status: String): Boolean = normalizeStatus(status) in setOf("REQUESTED", "PENDING", "ACCEPTED")
}
