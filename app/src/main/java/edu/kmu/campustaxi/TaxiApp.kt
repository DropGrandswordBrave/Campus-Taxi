package edu.kmu.campustaxi

import android.app.Application
import androidx.room.Room
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

class TaxiApp : Application() {
    var configError: String? = null
    lateinit var auth: FirebaseAuth
    lateinit var cloud: Cloud
    lateinit var db: TaxiDatabase

    override fun onCreate() {
        super.onCreate()
        db = Room.databaseBuilder(this, TaxiDatabase::class.java, "campus-taxi.db").build()

        if (listOf(BuildConfig.API_KEY, BuildConfig.APP_ID, BuildConfig.PROJECT_ID, BuildConfig.DATABASE_URL)
                .any { it.isBlank() || it.contains("replace-with", ignoreCase = true) }) {
            configError = "Complete firebase.properties, then sync and rebuild."
            return
        }

        try {
            val firebaseApp = FirebaseApp.initializeApp(
                this,
                FirebaseOptions.Builder()
                    .setApiKey(BuildConfig.API_KEY)
                    .setApplicationId(BuildConfig.APP_ID)
                    .setProjectId(BuildConfig.PROJECT_ID)
                    .setDatabaseUrl(BuildConfig.DATABASE_URL)
                    .build()
            )
            auth = FirebaseAuth.getInstance(firebaseApp)
            cloud = Cloud(auth, FirebaseDatabase.getInstance(firebaseApp), BuildConfig.DATABASE_URL)
        } catch (_: Exception) {
            configError = "Firebase configuration is invalid. Check the four properties and rebuild."
        }
    }
}
