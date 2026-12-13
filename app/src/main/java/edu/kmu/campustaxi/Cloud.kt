package edu.kmu.campustaxi

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import retrofit2.http.Query

interface BookingApi {
    @PUT("bookingRequests/{uid}/{id}.json")
    suspend fun create(
        @Path("uid") uid: String,
        @Path("id") id: String,
        @Query("auth") token: String,
        @Body body: Request
    ): Request

    @GET("bookingRequests/{uid}/{id}.json")
    suspend fun read(
        @Path("uid") uid: String,
        @Path("id") id: String,
        @Query("auth") token: String
    ): Request?
}

class Cloud(private val auth: FirebaseAuth, private val database: FirebaseDatabase, url: String) {
    private val api = Retrofit.Builder()
        .baseUrl(url.trimEnd('/') + "/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(BookingApi::class.java)

    private suspend fun token(uid: String): String {
        val user = requireNotNull(auth.currentUser) { "Sign in again" }
        check(user.uid == uid) { "Account changed" }
        return requireNotNull(user.getIdToken(false).await().token)
    }

    suspend fun submit(uid: String, id: String, request: Request) {
        val idToken = token(uid)
        // Retries read this stable ID first; they never allocate a replacement ID.
        val existing = api.read(uid, id, idToken)
        if (existing != null) {
            check(existing == request) { "Request ID conflicts with stored data" }
            return
        }
        api.create(uid, id, idToken, request)
    }

    fun observe(uid: String, id: String): Flow<Trip?> = callbackFlow {
        val reference = database.getReference("trips").child(uid).child(id)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                try {
                    val trip = snapshot.getValue(Trip::class.java)
                    if (trip != null) {
                        require(trip.status in statuses)
                        require(trip.fareWon in 0..1_000_000)
                    }
                    trySend(trip)
                } catch (error: Exception) {
                    close(error)
                }
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        reference.addValueEventListener(listener)
        awaitClose { reference.removeEventListener(listener) }
    }

    suspend fun cancel(uid: String, id: String) {
        token(uid)
        val reference = database.getReference("cancellationRequests").child(uid).child(id)
        val existing = reference.get().await()
        if (existing.exists()) {
            check(existing.child("reason").getValue(String::class.java) == "Passenger requested cancellation") {
                "Cancellation ID conflicts with stored data"
            }
        } else {
            reference.setValue(mapOf("reason" to "Passenger requested cancellation")).await()
        }
    }
}
