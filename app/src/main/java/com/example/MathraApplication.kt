package com.example

import android.app.Application
import com.example.data.local.MathraDatabase
import com.example.data.preferences.ActiveTripRepository
import com.example.data.preferences.SettingsRepository
import com.example.data.repository.TripRepository
import com.example.meter.MeterEngine

class MathraApplication : Application() {

    lateinit var database: MathraDatabase
        private set

    lateinit var tripRepository: TripRepository
        private set

    lateinit var settingsRepository: SettingsRepository
        private set

    lateinit var activeTripRepository: ActiveTripRepository
        private set

    lateinit var meterEngine: MeterEngine
        private set

    override fun onCreate() {
        super.onCreate()
        database = MathraDatabase.getInstance(this)
        tripRepository = TripRepository(database.tripDao())
        settingsRepository = SettingsRepository(this)
        activeTripRepository = ActiveTripRepository(this)
        meterEngine = MeterEngine(
            context = this,
            settingsRepository = settingsRepository,
            tripRepository = tripRepository,
            activeTripRepository = activeTripRepository
        )
    }
}
