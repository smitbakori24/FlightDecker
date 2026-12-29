package com.flightdecker.app.data

import android.content.Context
import android.content.SharedPreferences

enum class FlightApiProvider(val code: String, val label: String, val website: String) {
    AIRLABS("airlabs", "AirLabs (HTTPS free tier)", "airlabs.co"),
    AVIATIONSTACK("aviationstack", "Aviationstack (free tier)", "aviationstack.com");

    companion object {
        fun fromCode(code: String?): FlightApiProvider =
            entries.firstOrNull { it.code == code } ?: AIRLABS
    }
}

class FlightPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var apiProvider: FlightApiProvider
        get() = FlightApiProvider.fromCode(prefs.getString(KEY_API_PROVIDER, FlightApiProvider.AIRLABS.code))
        set(value) = prefs.edit().putString(KEY_API_PROVIDER, value.code).apply()

    var apiKey: String
        get() = prefs.getString(KEY_API_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_API_KEY, value.trim()).apply()

    var use24HourClock: Boolean
        get() = prefs.getBoolean(KEY_USE_24H, true)
        set(value) = prefs.edit().putBoolean(KEY_USE_24H, value).apply()

    var alarmSoundEnabled: Boolean
        get() = prefs.getBoolean(KEY_ALARM_SOUND, true)
        set(value) = prefs.edit().putBoolean(KEY_ALARM_SOUND, value).apply()

    var seededInitialSamples: Boolean
        get() = prefs.getBoolean(KEY_SEEDED_SAMPLES, false)
        set(value) = prefs.edit().putBoolean(KEY_SEEDED_SAMPLES, value).apply()

    var widgetTodayOnly: Boolean
        get() = prefs.getBoolean(KEY_WIDGET_TODAY_ONLY, true)
        set(value) = prefs.edit().putBoolean(KEY_WIDGET_TODAY_ONLY, value).apply()

    var widgetSelectedDate: String
        get() = prefs.getString(KEY_WIDGET_SELECTED_DATE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_WIDGET_SELECTED_DATE, value.trim()).apply()

    companion object {
        private const val PREFS_NAME = "flight_decker_prefs"
        private const val KEY_API_PROVIDER = "api_provider"
        private const val KEY_API_KEY = "api_key"
        private const val KEY_USE_24H = "use_24h"
        private const val KEY_ALARM_SOUND = "alarm_sound"
        private const val KEY_SEEDED_SAMPLES = "seeded_samples"
        private const val KEY_WIDGET_TODAY_ONLY = "widget_today_only"
        private const val KEY_WIDGET_SELECTED_DATE = "widget_selected_date"
    }
}
