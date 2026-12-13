package edu.kmu.campustaxi

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "campus_taxi")
private val USER_NAME = stringPreferencesKey("user_name")
private val USER_EMAIL = stringPreferencesKey("user_email")

class PreferencesStore(private val context: Context) {
    val profile: Flow<Pair<String, String>> = context.dataStore.data.map { it[USER_NAME].orEmpty() to it[USER_EMAIL].orEmpty() }
    suspend fun saveProfile(name: String, email: String) = context.dataStore.edit {
        it[USER_NAME] = name
        it[USER_EMAIL] = email
    }
}

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey val id: String,
    val fromPlace: String,
    val toPlace: String,
    val date: String,
    val time: String,
    val status: String,
    val farewon: Int,
    val createdAt: Long
) {
    fun asTrip() = Trip(id, fromPlace, toPlace, date, time, status, farewon = farewon, createdAt = createdAt)
    companion object {
        fun from(trip: Trip) = TripEntity(trip.id, trip.from, trip.to, trip.date, trip.time, trip.status, trip.farewon, trip.createdAt)
    }
}

@Dao
interface TripDao {
    @Query("SELECT * FROM trips ORDER BY createdAt DESC") fun observeTrips(): Flow<List<TripEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(trip: TripEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertAll(trips: List<TripEntity>)
    @Query("DELETE FROM trips WHERE id = :id") suspend fun delete(id: String)
}

@Database(entities = [TripEntity::class], version = 1, exportSchema = false)
abstract class TaxiDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao
    companion object {
        @Volatile private var INSTANCE: TaxiDatabase? = null
        fun get(context: Context): TaxiDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, TaxiDatabase::class.java, "campus_taxi.db").build().also { INSTANCE = it }
        }
    }
}
