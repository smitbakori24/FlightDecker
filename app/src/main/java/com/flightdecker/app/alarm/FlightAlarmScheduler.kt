package com.flightdecker.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.flightdecker.app.data.Flight
import com.flightdecker.app.data.FlightDatabase
import com.flightdecker.app.data.FlightStatus
import com.flightdecker.app.ui.MainActivity

enum class FlightAlertType(val code: String, val offsetMinutes: Long, val label: String) {
    CHECK_IN_24H("checkin_24h", 24 * 60L, "Web Check-in"),
    LEAVE_3H("leave_3h", 3 * 60L, "Leave for Airport"),
    BOARDING_45M("boarding_45m", 45L, "Boarding Soon"),
    TEST("test", 0L, "Test Flight Alert");

    companion object {
        fun fromCode(code: String?): FlightAlertType =
            entries.firstOrNull { it.code == code } ?: LEAVE_3H
    }
}

object FlightAlarmScheduler {
    const val EXTRA_FLIGHT_ID = "extra_flight_id"
    const val EXTRA_ALERT_TYPE = "extra_alert_type"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() ?: false
    }

    fun scheduleForFlight(context: Context, flight: Flight) {
        cancelForFlight(context, flight.id)
        if (flight.status == FlightStatus.CANCELLED || flight.status == FlightStatus.LANDED) return

        val dep = flight.effectiveDepartureMillis
        val now = System.currentTimeMillis()
        val route = "${flight.originCode} → ${flight.destCode}"
        val termGate = listOfNotNull(
            flight.terminalDep.takeIf { it.isNotBlank() },
            flight.gateDep.takeIf { it.isNotBlank() }?.let { "Gate $it" }
        ).joinToString(" • ")

        if (flight.remindCheckIn24h) {
            val trigger = dep - FlightAlertType.CHECK_IN_24H.offsetMinutes * 60_000L
            if (trigger > now + 5_000L) {
                scheduleSingle(
                    context = context,
                    flightId = flight.id,
                    type = FlightAlertType.CHECK_IN_24H,
                    triggerAt = trigger,
                    title = "Check-in open: ${flight.flightNumber}",
                    body = "$route • ${flight.airlineName}" +
                        (if (flight.pnr.isNotBlank()) " • PNR ${flight.pnr}" else "")
                )
            }
        }

        if (flight.remindLeave3h) {
            val trigger = dep - FlightAlertType.LEAVE_3H.offsetMinutes * 60_000L
            if (trigger > now + 5_000L) {
                scheduleSingle(
                    context = context,
                    flightId = flight.id,
                    type = FlightAlertType.LEAVE_3H,
                    triggerAt = trigger,
                    title = "Leave for airport: ${flight.flightNumber}",
                    body = buildString {
                        append("$route departs in 3 hours")
                        if (termGate.isNotBlank()) append(" • $termGate")
                    }
                )
            }
        }

        if (flight.remindBoarding45m) {
            val trigger = dep - FlightAlertType.BOARDING_45M.offsetMinutes * 60_000L
            if (trigger > now + 5_000L) {
                scheduleSingle(
                    context = context,
                    flightId = flight.id,
                    type = FlightAlertType.BOARDING_45M,
                    triggerAt = trigger,
                    title = "Boarding soon: ${flight.flightNumber}",
                    body = buildString {
                        append(route)
                        if (termGate.isNotBlank()) append(" • $termGate")
                        if (flight.seat.isNotBlank()) append(" • Seat ${flight.seat}")
                    }
                )
            }
        }
    }

    fun scheduleTestAlert(context: Context, delaySeconds: Int = 5) {
        scheduleSingle(
            context = context,
            flightId = 999_999L,
            type = FlightAlertType.TEST,
            triggerAt = System.currentTimeMillis() + delaySeconds * 1_000L,
            title = "Boarding soon: 6E 2041 (Test)",
            body = "AMD → DEL • Terminal T1 • Gate 6 • Seat 14F"
        )
    }

    fun cancelForFlight(context: Context, flightId: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        listOf(
            FlightAlertType.CHECK_IN_24H,
            FlightAlertType.LEAVE_3H,
            FlightAlertType.BOARDING_45M
        ).forEach { type ->
            val pi = buildPendingIntent(context, flightId, type, "", "", create = false)
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }
    }

    fun rescheduleAll(context: Context) {
        val flights = FlightDatabase.getInstance(context).getAll()
        flights.forEach { scheduleForFlight(context, it) }
    }

    private fun scheduleSingle(
        context: Context,
        flightId: Long,
        type: FlightAlertType,
        triggerAt: Long,
        title: String,
        body: String
    ) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = buildPendingIntent(context, flightId, type, title, body, create = true) ?: return

        try {
            if (canScheduleExactAlarms(context)) {
                val showIntent = PendingIntent.getActivity(
                    context,
                    requestCode(flightId, type) + 50_000,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showIntent), pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    private fun buildPendingIntent(
        context: Context,
        flightId: Long,
        type: FlightAlertType,
        title: String,
        body: String,
        create: Boolean
    ): PendingIntent? {
        val intent = Intent(context, FlightAlarmReceiver::class.java).apply {
            action = FlightAlarmReceiver.ACTION_FLIGHT_ALERT
            data = Uri.parse("flightdecker://alert/$flightId/${type.code}")
            putExtra(EXTRA_FLIGHT_ID, flightId)
            putExtra(EXTRA_ALERT_TYPE, type.code)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
        }
        val flags = (if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE) or
            PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(
            context,
            requestCode(flightId, type),
            intent,
            flags
        )
    }

    fun requestCode(flightId: Long, type: FlightAlertType): Int =
        (flightId.toInt() * 10) + type.ordinal
}
