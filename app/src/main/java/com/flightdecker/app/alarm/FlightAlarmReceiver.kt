package com.flightdecker.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class FlightAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FLIGHT_ALERT) return
        val flightId = intent.getLongExtra(FlightAlarmScheduler.EXTRA_FLIGHT_ID, -1L)
        val type = FlightAlertType.fromCode(intent.getStringExtra(FlightAlarmScheduler.EXTRA_ALERT_TYPE))
        val title = intent.getStringExtra(FlightAlarmScheduler.EXTRA_TITLE) ?: "Flight Reminder"
        val body = intent.getStringExtra(FlightAlarmScheduler.EXTRA_BODY) ?: "Check your flight details in Flight & Stay Decker."

        FlightNotificationHelper.showFlightAlert(
            context = context,
            notificationId = FlightAlarmScheduler.requestCode(flightId, type),
            title = title,
            body = body,
            flightId = flightId
        )
        com.flightdecker.app.widget.FlightWidgetHelper.updateAll(context)
    }

    companion object {
        const val ACTION_FLIGHT_ALERT = "com.flightdecker.app.action.FLIGHT_ALERT"
    }
}
