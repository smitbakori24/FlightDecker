package com.flightdecker.app.data

import com.flightdecker.app.util.FlightTimeUtils
import java.util.Locale

data class HotelStay(
    val id: Long = 0L,
    val hotelName: String,
    val city: String = "",
    val starRating: Int = 0,
    val address: String = "",
    val bookingNumber: String = "",
    val status: String = "Confirmed",
    val checkInDateIso: String, // yyyy-MM-dd
    val checkInTime: String = "14:00", // HH:mm
    val checkOutDateIso: String, // yyyy-MM-dd
    val checkOutTime: String = "12:00", // HH:mm
    val nights: Int = 0,
    val guests: Int = 0,
    val rooms: Int = 1,
    val roomType: String = "",
    val guestName: String = "",
    val bookedBy: String = "",
    val hotelEmail: String = "",
    val hotelPhone: String = "",
    val cancellationPolicy: String = "",
    val totalAmount: String = "",
    val localAmount: String = "",
    val amountDueText: String = "",
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
) {
    val computedNights: Int
        get() {
            if (nights > 0) return nights
            val diff = FlightTimeUtils.daysBetweenIsoDates(checkInDateIso, checkOutDateIso)
            return if (diff > 0) diff else 1
        }

    val isConfirmed: Boolean
        get() = status.contains("confirm", ignoreCase = true) ||
            status.contains("guaranteed", ignoreCase = true)

    fun overlapsDate(targetIsoDate: String): Boolean {
        if (checkInDateIso.isBlank() || checkOutDateIso.isBlank()) return false
        return targetIsoDate in checkInDateIso..checkOutDateIso
    }

    fun isUpcomingOrActive(todayIsoDate: String = FlightTimeUtils.todayIsoDateKey()): Boolean =
        checkOutDateIso >= todayIsoDate

    fun shortStaySummary(): String {
        val parts = mutableListOf<String>()
        val n = computedNights
        parts.add("$n ${if (n == 1) "night" else "nights"}")
        if (guests > 0) parts.add("$guests ${if (guests == 1) "guest" else "guests"}")
        if (rooms > 0) parts.add("$rooms ${if (rooms == 1) "room" else "rooms"}")
        return parts.joinToString(" · ")
    }

    fun formatShareText(): String = buildString {
        append(hotelName)
        if (city.isNotBlank()) append(" ($city)")
        append(" — ${status.uppercase(Locale.US)}\n")
        append("Check-in: ${FlightTimeUtils.formatIsoDateShort(checkInDateIso)}")
        if (checkInTime.isNotBlank()) append(" from $checkInTime")
        append("\nCheck-out: ${FlightTimeUtils.formatIsoDateShort(checkOutDateIso)}")
        if (checkOutTime.isNotBlank()) append(" by $checkOutTime")
        append("\nStay: ${shortStaySummary()}")
        if (roomType.isNotBlank()) append("\nRoom: $roomType")
        if (address.isNotBlank()) append("\nAddress: $address")
        if (bookingNumber.isNotBlank()) append("\nBooking #: $bookingNumber")
        if (hotelEmail.isNotBlank()) append("\nEmail: $hotelEmail")
        if (hotelPhone.isNotBlank()) append("\nPhone: $hotelPhone")
        append("\n(Saved offline • Flight & Stay Decker)")
    }
}
