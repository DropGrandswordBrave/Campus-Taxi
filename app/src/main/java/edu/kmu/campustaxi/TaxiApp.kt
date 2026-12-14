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

        val required = listOf(
            BuildConfig.API_KEY,
            BuildConfig.APP_ID,
            BuildConfig.PROJECT_ID,
            BuildConfig.DATABASE_URL
        )
        if (required.any { it.isBlank() || it.contains("replace-with", ignoreCase = true) || it.startsWith("your_", ignoreCase = true) }) {
            configError = "Firebase is not configured. Set API_KEY (or FIREBASE_API_KEY), APP_ID, PROJECT_ID, and DATABASE_URL in the root firebase.properties, then sync and rebuild."
            return
        }

        try {
            val options = FirebaseOptions.Builder()
                .setApiKey(BuildConfig.API_KEY)
                .setApplicationId(BuildConfig.APP_ID)
                .setProjectId(BuildConfig.PROJECT_ID)
                .setDatabaseUrl(BuildConfig.DATABASE_URL)
                .build()
            val existingDefault = FirebaseApp.getApps(this)
                .firstOrNull { it.name == FirebaseApp.DEFAULT_APP_NAME }
            val firebaseApp = existingDefault ?: FirebaseApp.initializeApp(this, options)

            check(
                firebaseApp.options.apiKey == BuildConfig.API_KEY &&
                    firebaseApp.options.applicationId == BuildConfig.APP_ID &&
                    firebaseApp.options.projectId == BuildConfig.PROJECT_ID
            ) {
                "The initialized Firebase app does not match firebase.properties"
            }

            auth = FirebaseAuth.getInstance(firebaseApp)
            val database = FirebaseDatabase.getInstance(firebaseApp, BuildConfig.DATABASE_URL)
            cloud = Cloud(auth, database, BuildConfig.DATABASE_URL)
        } catch (_: Exception) {
            configError = "Firebase initialization failed. Check API_KEY, APP_ID, PROJECT_ID, and DATABASE_URL; if google-services.json is used, make sure it identifies the same Firebase app."
        }
    }
}
