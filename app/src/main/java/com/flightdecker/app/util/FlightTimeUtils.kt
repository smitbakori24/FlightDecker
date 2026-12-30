package com.flightdecker.app.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object FlightTimeUtils {
    fun formatClock(timeMillis: Long, timeZoneId: String): String {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone(timeZoneId)
        }
        return fmt.format(Date(timeMillis))
    }

    fun formatClock12h(timeMillis: Long, timeZoneId: String): String {
        val fmt = SimpleDateFormat("h:mm a", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone(timeZoneId)
        }
        return fmt.format(Date(timeMillis))
    }

    fun formatDateShort(timeMillis: Long, timeZoneId: String): String {
        val fmt = SimpleDateFormat("EEE, d MMM", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone(timeZoneId)
        }
        return fmt.format(Date(timeMillis))
    }

    fun formatDateFull(timeMillis: Long, timeZoneId: String): String {
        val fmt = SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone(timeZoneId)
        }
        return fmt.format(Date(timeMillis))
    }

    fun formatZoneAbbr(timeMillis: Long, timeZoneId: String): String {
        val tz = TimeZone.getTimeZone(timeZoneId)
        val inDaylight = tz.inDaylightTime(Date(timeMillis))
        val abbr = tz.getDisplayName(inDaylight, TimeZone.SHORT, Locale.ENGLISH)
        return abbr ?: timeZoneId.substringAfterLast("/")
    }

    fun isDifferentFromDeviceZone(timeMillis: Long, timeZoneId: String): Boolean {
        val airportOffset = TimeZone.getTimeZone(timeZoneId).getOffset(timeMillis)
        val deviceOffset = TimeZone.getDefault().getOffset(timeMillis)
        return airportOffset != deviceOffset
    }

    fun formatDurationMinutes(minutes: Long): String {
        val safe = minutes.coerceAtLeast(0L)
        val h = safe / 60L
        val m = safe % 60L
        return when {
            h == 0L -> "${m}m"
            m == 0L -> "${h}h"
            else -> "${h}h ${m}m"
        }
    }

    fun formatDurationShort(diffMillis: Long): String {
        val totalMins = (abs(diffMillis) / 60_000L).coerceAtLeast(1L)
        return when {
            totalMins < 60L -> "${totalMins}m"
            totalMins < 24L * 60L -> {
                val h = totalMins / 60L
                val m = totalMins % 60L
                if (m == 0L) "${h}h" else "${h}h ${m}m"
            }
            else -> {
                val d = totalMins / (24L * 60L)
                val h = (totalMins % (24L * 60L)) / 60L
                if (h == 0L) "${d}d" else "${d}d ${h}h"
            }
        }
    }

    fun formatAgo(timeMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diff = nowMillis - timeMillis
        if (diff < 60_000L) return "just now"
        return "${formatDurationShort(diff)} ago"
    }

    fun calendarDayDifference(
        startMillis: Long,
        startZoneId: String,
        endMillis: Long,
        endZoneId: String
    ): Int {
        val startCal = Calendar.getInstance(TimeZone.getTimeZone(startZoneId)).apply {
            timeInMillis = startMillis
        }
        val endCal = Calendar.getInstance(TimeZone.getTimeZone(endZoneId)).apply {
            timeInMillis = endMillis
        }
        val startDay = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                startCal.get(Calendar.YEAR),
                startCal.get(Calendar.MONTH),
                startCal.get(Calendar.DAY_OF_MONTH)
            )
        }.timeInMillis
        val endDay = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                endCal.get(Calendar.YEAR),
                endCal.get(Calendar.MONTH),
                endCal.get(Calendar.DAY_OF_MONTH)
            )
        }.timeInMillis
        return ((endDay - startDay) / (24L * 3_600_000L)).toInt()
    }

    fun combineDateAndTimeInZone(
        year: Int,
        monthZeroBased: Int,
        dayOfMonth: Int,
        hourOfDay: Int,
        minute: Int,
        timeZoneId: String
    ): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(timeZoneId)).apply {
            clear()
            set(year, monthZeroBased, dayOfMonth, hourOfDay, minute, 0)
        }
        return cal.timeInMillis
    }

    fun toIsoDateKey(timeMillis: Long, timeZoneId: String = TimeZone.getDefault().id): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone(timeZoneId)
        }
        return fmt.format(Date(timeMillis))
    }

    fun todayIsoDateKey(
        nowMillis: Long = System.currentTimeMillis(),
        timeZoneId: String = TimeZone.getDefault().id
    ): String = toIsoDateKey(nowMillis, timeZoneId)

    fun isSameCalendarDate(
        timeMillis: Long,
        timeZoneId: String,
        targetIsoDate: String
    ): Boolean = toIsoDateKey(timeMillis, timeZoneId) == targetIsoDate

    fun addDaysToIsoDate(isoDate: String, days: Int): String {
        val cal = parseIsoDateToCalendar(isoDate) ?: return isoDate
        cal.add(Calendar.DAY_OF_MONTH, days)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(cal.time)
    }

    fun formatIsoDateShort(isoDate: String): String {
        val cal = parseIsoDateToCalendar(isoDate) ?: return isoDate
        return SimpleDateFormat("EEE, d MMM", Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(cal.time)
    }

    fun isoDateToUtcMillis(isoDate: String): Long {
        val cal = parseIsoDateToCalendar(isoDate) ?: return System.currentTimeMillis()
        return cal.timeInMillis
    }

    fun utcMillisToIsoDate(utcMillis: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date(utcMillis))

    fun daysBetweenIsoDates(startIso: String, endIso: String): Int {
        val start = parseIsoDateToCalendar(startIso)?.timeInMillis ?: return 0
        val end = parseIsoDateToCalendar(endIso)?.timeInMillis ?: return 0
        return ((end - start) / (24L * 3_600_000L)).toInt()
    }

    private fun parseIsoDateToCalendar(isoDate: String): Calendar? {
        val parts = isoDate.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = (parts[1].toIntOrNull() ?: return null) - 1
        val d = parts[2].toIntOrNull() ?: return null
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(y, m, d)
        }
    }
}
