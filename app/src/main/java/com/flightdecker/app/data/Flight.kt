package com.flightdecker.app.data

import com.flightdecker.app.util.FlightTimeUtils

enum class FlightStatus(val code: String, val label: String) {
    SCHEDULED("scheduled", "Scheduled"),
    ON_TIME("on_time", "On Time"),
    BOARDING("boarding", "Boarding"),
    DELAYED("delayed", "Delayed"),
    IN_FLIGHT("in_flight", "In Flight"),
    LANDED("landed", "Landed"),
    CANCELLED("cancelled", "Cancelled");

    companion object {
        fun fromCode(code: String?): FlightStatus =
            entries.firstOrNull { it.code == code } ?: SCHEDULED
    }
}

data class Flight(
    val id: Long = 0L,
    val flightNumber: String,
    val airlineName: String,
    val originCode: String,
    val originCity: String,
    val originTimeZone: String,
    val departureTimeMillis: Long,
    val departureDelayMinutes: Int = 0,
    val destCode: String,
    val destCity: String,
    val destTimeZone: String,
    val arrivalTimeMillis: Long,
    val arrivalDelayMinutes: Int = 0,
    val terminalDep: String = "",
    val gateDep: String = "",
    val terminalArr: String = "",
    val gateArr: String = "",
    val baggageBelt: String = "",
    val seat: String = "",
    val pnr: String = "",
    val agencyRef: String = "",
    val ticketNumber: String = "",
    val passengerName: String = "",
    val baggageAllowance: String = "",
    val cabinClass: String = "",
    val bookingStatus: String = "",
    val notes: String = "",
    val status: FlightStatus = FlightStatus.ON_TIME,
    val remindCheckIn24h: Boolean = true,
    val remindLeave3h: Boolean = true,
    val remindBoarding45m: Boolean = true,
    val isSample: Boolean = false,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val effectiveDepartureMillis: Long
        get() = departureTimeMillis + departureDelayMinutes * 60_000L

    val effectiveArrivalMillis: Long
        get() = arrivalTimeMillis + arrivalDelayMinutes * 60_000L

    val durationMinutes: Long
        get() = ((effectiveArrivalMillis - effectiveDepartureMillis) / 60_000L).coerceAtLeast(1L)

    val dayOffset: Int
        get() = FlightTimeUtils.calendarDayDifference(
            startMillis = effectiveDepartureMillis,
            startZoneId = originTimeZone,
            endMillis = effectiveArrivalMillis,
            endZoneId = destTimeZone
        )

    fun effectiveStatus(nowMillis: Long = System.currentTimeMillis()): FlightStatus {
        if (status == FlightStatus.CANCELLED) return FlightStatus.CANCELLED
        val dep = effectiveDepartureMillis
        val arr = effectiveArrivalMillis
        return when {
            status == FlightStatus.LANDED || nowMillis >= arr -> FlightStatus.LANDED
            nowMillis in dep until arr -> FlightStatus.IN_FLIGHT
            departureDelayMinutes >= 15 && nowMillis < dep -> FlightStatus.DELAYED
            nowMillis in (dep - 45 * 60_000L) until dep -> FlightStatus.BOARDING
            status == FlightStatus.DELAYED -> FlightStatus.DELAYED
            else -> status
        }
    }

    fun progress(nowMillis: Long = System.currentTimeMillis()): Float {
        val dep = effectiveDepartureMillis
        val arr = effectiveArrivalMillis
        if (arr <= dep) return 0f
        return when {
            nowMillis <= dep -> 0f
            nowMillis >= arr -> 1f
            else -> ((nowMillis - dep).toFloat() / (arr - dep).toFloat()).coerceIn(0f, 1f)
        }
    }

    fun isUpcoming(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val eff = effectiveStatus(nowMillis)
        return eff != FlightStatus.LANDED && nowMillis < effectiveArrivalMillis + 30 * 60_000L
    }

    fun isOnDate(targetIsoDate: String): Boolean {
        val depMatches = FlightTimeUtils.isSameCalendarDate(effectiveDepartureMillis, originTimeZone, targetIsoDate)
        val arrMatches = FlightTimeUtils.isSameCalendarDate(effectiveArrivalMillis, destTimeZone, targetIsoDate)
        return depMatches || arrMatches
    }

    fun departureIsoDate(): String =
        FlightTimeUtils.toIsoDateKey(effectiveDepartureMillis, originTimeZone)

    fun countdownHeadline(nowMillis: Long = System.currentTimeMillis()): String {
        val eff = effectiveStatus(nowMillis)
        val dep = effectiveDepartureMillis
        val arr = effectiveArrivalMillis
        return when (eff) {
            FlightStatus.CANCELLED -> "Flight cancelled"
            FlightStatus.LANDED -> "Landed ${FlightTimeUtils.formatAgo(arr, nowMillis)}"
            FlightStatus.IN_FLIGHT -> "In flight • ${FlightTimeUtils.formatDurationShort(arr - nowMillis)} left"
            FlightStatus.BOARDING -> "Boarding • Departs in ${FlightTimeUtils.formatDurationShort(dep - nowMillis)}"
            FlightStatus.DELAYED -> "Delayed +${departureDelayMinutes}m • Departs in ${FlightTimeUtils.formatDurationShort(dep - nowMillis)}"
            else -> "Departs in ${FlightTimeUtils.formatDurationShort(dep - nowMillis)}"
        }
    }

    companion object {
        fun sampleFlights(nowMillis: Long = System.currentTimeMillis()): List<Flight> {
            val hour = 3_600_000L
            val min = 60_000L
            return listOf(
                Flight(
                    flightNumber = "AI 919",
                    airlineName = "Air India",
                    originCode = "BOM",
                    originCity = "Mumbai",
                    originTimeZone = "Asia/Kolkata",
                    departureTimeMillis = com.flightdecker.app.util.FlightTimeUtils.combineDateAndTimeInZone(2026, 11, 30, 15, 50, "Asia/Kolkata"),
                    destCode = "DXB",
                    destCity = "Dubai",
                    destTimeZone = "Asia/Dubai",
                    arrivalTimeMillis = com.flightdecker.app.util.FlightTimeUtils.combineDateAndTimeInZone(2026, 11, 30, 17, 55, "Asia/Dubai"),
                    terminalDep = "2",
                    gateDep = "",
                    terminalArr = "1",
                    gateArr = "",
                    status = FlightStatus.SCHEDULED,
                    notes = "Sample flight (AI 919) — tap Refresh or Edit anytime",
                    isSample = true
                ),
                Flight(
                    flightNumber = "6E 2041",
                    airlineName = "IndiGo",
                    originCode = "AMD",
                    originCity = "Ahmedabad",
                    originTimeZone = "Asia/Kolkata",
                    departureTimeMillis = nowMillis + 4 * hour + 25 * min,
                    destCode = "DEL",
                    destCity = "New Delhi",
                    destTimeZone = "Asia/Kolkata",
                    arrivalTimeMillis = nowMillis + 6 * hour + 5 * min,
                    terminalDep = "T1",
                    gateDep = "6",
                    terminalArr = "T2",
                    gateArr = "24B",
                    baggageBelt = "Belt 4",
                    seat = "14F",
                    pnr = "K7M2QP",
                    notes = "Sample flight — tap Edit or Delete anytime",
                    status = FlightStatus.ON_TIME,
                    isSample = true
                ),
                Flight(
                    flightNumber = "EK 541",
                    airlineName = "Emirates",
                    originCode = "BOM",
                    originCity = "Mumbai",
                    originTimeZone = "Asia/Kolkata",
                    departureTimeMillis = nowMillis + 29 * hour,
                    departureDelayMinutes = 25,
                    destCode = "DXB",
                    destCity = "Dubai",
                    destTimeZone = "Asia/Dubai",
                    arrivalTimeMillis = nowMillis + 32 * hour + 20 * min,
                    arrivalDelayMinutes = 25,
                    terminalDep = "T2",
                    gateDep = "44",
                    terminalArr = "T3",
                    gateArr = "B18",
                    baggageBelt = "Belt 7",
                    seat = "22A",
                    pnr = "EMX94R",
                    notes = "Carry passport & e-visa printout (sample)",
                    status = FlightStatus.DELAYED,
                    isSample = true
                ),
                Flight(
                    flightNumber = "AI 101",
                    airlineName = "Air India",
                    originCode = "DEL",
                    originCity = "New Delhi",
                    originTimeZone = "Asia/Kolkata",
                    departureTimeMillis = nowMillis - 40 * min,
                    destCode = "LHR",
                    destCity = "London",
                    destTimeZone = "Europe/London",
                    arrivalTimeMillis = nowMillis + 8 * hour + 55 * min,
                    terminalDep = "T3",
                    gateDep = "12A",
                    terminalArr = "T2",
                    baggageBelt = "Belt 9",
                    seat = "31K",
                    pnr = "AIZ42K",
                    notes = "Live progress demo — in flight right now",
                    status = FlightStatus.IN_FLIGHT,
                    isSample = true
                )
            )
        }
    }
}
