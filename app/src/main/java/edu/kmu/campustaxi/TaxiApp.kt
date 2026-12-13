package edu.kmu.campustaxi

import android.app.Application

class TaxiApp : Application() {
    lateinit var cloud: CloudServices
        private set
    lateinit var database: TaxiDatabase
        private set
    lateinit var preferences: PreferencesStore
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        cloud = CloudServices.create()
        database = TaxiDatabase.get(this)
        preferences = PreferencesStore(this)
    }

    companion object {
        lateinit var instance: TaxiApp
            private set
    }
}
