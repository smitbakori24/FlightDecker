package com.flightdecker.app

import android.app.Application
import com.flightdecker.app.alarm.FlightAlarmScheduler
import com.flightdecker.app.alarm.FlightNotificationHelper
import com.flightdecker.app.data.Flight
import com.flightdecker.app.data.FlightDatabase
import com.flightdecker.app.data.FlightPreferences
import com.flightdecker.app.data.HotelDatabase

class FlightDeckerApp : Application() {
    lateinit var database: FlightDatabase
        private set

    lateinit var hotelDatabase: HotelDatabase
        private set

    lateinit var preferences: FlightPreferences
        private set

    override fun onCreate() {
        super.onCreate()
        database = FlightDatabase.getInstance(this)
        hotelDatabase = HotelDatabase.getInstance(this)
        preferences = FlightPreferences(this)
        FlightNotificationHelper.ensureChannels(this)

        // Load sample flights once on first launch so the flight board looks alive immediately
        if (!preferences.seededInitialSamples && database.getAll().isEmpty()) {
            Flight.sampleFlights().forEach { sample ->
                val saved = database.insert(sample)
                FlightAlarmScheduler.scheduleForFlight(this, saved)
            }
            preferences.seededInitialSamples = true
        }
    }
}
