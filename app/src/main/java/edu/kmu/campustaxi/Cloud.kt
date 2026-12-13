package edu.kmu.campustaxi

import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.tasks.await

class CloudServices private constructor(val app: FirebaseApp?) {
    val auth: FirebaseAuth? get() = app?.let { FirebaseAuth.getInstance(it) }
    val database: FirebaseDatabase? get() = app?.let { FirebaseDatabase.getInstance(it) }
    val configError: String? = if (app == null) "Add your Firebase values to firebase.properties to enable sign in and cloud sync." else null

    fun userPath(path: String): DatabaseReference? {
        val uid = auth?.currentUser?.uid ?: return null
        return database?.reference?.child(path)?.child(uid)
    }

    suspend fun submitBooking(request: BookingRequest): Result<String> = runCatching {
        val root = database?.reference ?: error(configError ?: "Firebase is unavailable")
        val uid = auth?.currentUser?.uid ?: error("Please sign in first")
        val key = root.child("bookingRequests").child(uid).push().key ?: error("Could not create a booking")
        request.id = key
        request.uid = uid
        root.child("bookingRequests").child(uid).child(key).setValue(request).await()
        key
    }

    suspend fun requestCancellation(trip: Trip): Result<Unit> = runCatching {
        val uid = auth?.currentUser?.uid ?: error("Please sign in first")
        val root = database?.reference ?: error(configError ?: "Firebase is unavailable")
        val key = root.child("cancellationRequests").child(uid).push().key ?: error("Could not create cancellation request")
        root.child("cancellationRequests").child(uid).child(key).setValue(mapOf("tripId" to trip.id, "status" to "PENDING", "createdAt" to System.currentTimeMillis())).await()
    }

    suspend fun loadTrips(): List<Trip> {
        val uid = auth?.currentUser?.uid ?: return emptyList()
        val snapshot = database?.reference?.child("trips")?.child(uid)?.get()?.await() ?: return emptyList()
        return snapshot.children.mapNotNull { child ->
            child.getValue(Trip::class.java)?.also { trip -> if (trip.id.isBlank()) trip.id = child.key.orEmpty() }
        }
    }

    suspend fun loadPlaces(): List<Place> {
        val snapshot = database?.reference?.child("Catalog")?.child("places")?.get()?.await() ?: return Catalog.places
        val cloudPlaces = snapshot.children.mapNotNull { child ->
            child.getValue(Place::class.java)?.let { if (it.id.isBlank()) it.copy(id = child.key.orEmpty()) else it }
        }
        return cloudPlaces.ifEmpty { Catalog.places }
    }

    suspend fun loadRides(): List<Ride> {
        val snapshot = database?.reference?.child("rides")?.get()?.await() ?: return emptyList()
        return snapshot.children.mapNotNull { child -> child.getValue(Ride::class.java)?.also { if (it.id.isBlank()) it.id = child.key.orEmpty() } }
    }

    companion object {
        fun create(): CloudServices {
            val required = listOf(BuildConfig.API_KEY, BuildConfig.APP_ID, BuildConfig.PROJECT_ID, BuildConfig.DATABASE_URL)
            if (required.any(String::isBlank)) return CloudServices(null)
            return try {
                val existing = FirebaseApp.getApps(TaxiApp.instance).firstOrNull()
                val firebaseApp = existing ?: FirebaseApp.initializeApp(TaxiApp.instance, FirebaseOptions.Builder()
                    .setApiKey(BuildConfig.API_KEY)
                    .setApplicationId(BuildConfig.APP_ID)
                    .setProjectId(BuildConfig.PROJECT_ID)
                    .setDatabaseUrl(BuildConfig.DATABASE_URL.ifBlank { null })
                    .build())
                CloudServices(firebaseApp)
            } catch (_: Exception) {
                CloudServices(null)
            }
        }
    }
}
