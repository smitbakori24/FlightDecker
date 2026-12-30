package com.flightdecker.app.util

import com.flightdecker.app.data.HotelStay
import java.util.Calendar
import java.util.Locale

data class ParsedHotelResult(
    val hotel: HotelStay,
    val detectedFields: List<String>,
    val warnings: List<String>,
    val sourceLabel: String
)

object HotelVoucherParser {

    private val monthMap = mapOf(
        "jan" to 1, "january" to 1,
        "feb" to 2, "february" to 2,
        "mar" to 3, "march" to 3,
        "apr" to 4, "april" to 4,
        "may" to 5,
        "jun" to 6, "june" to 6,
        "jul" to 7, "july" to 7,
        "aug" to 8, "august" to 8,
        "sep" to 9, "sept" to 9, "september" to 9,
        "oct" to 10, "october" to 10,
        "nov" to 11, "november" to 11,
        "dec" to 12, "december" to 12
    )

    private val bookingBlacklist = setOf(
        "NUMBER", "STATUS", "DETAILS", "DETAIL", "CONFIRMED", "BOOKING",
        "VOUCHER", "RECEIPT", "RESERVATION", "GUARANTEED", "HOTEL", "NIGHTS"
    )

    private val noiseHotelLines = setOf(
        "hotel", "details of your booking", "price of the stay",
        "reservation confirmed and guaranteed", "your stay at",
        "find the details of your", "download the", "app store", "google play"
    )

    /** Heuristic check to tell a hotel voucher apart from a flight ticket or unrelated PDF. */
    fun looksLikeHotelVoucher(rawText: String): Boolean {
        val lower = rawText.lowercase(Locale.US)
        var score = 0
        if (lower.contains("check-in") || lower.contains("check in")) score += 2
        if (lower.contains("check-out") || lower.contains("check out")) score += 2
        if (Regex("""\b\d+\s+nights?\b""").containsMatchIn(lower)) score += 2
        if (lower.contains("hotel") || lower.contains("resort") || lower.contains("inn ") || lower.contains("suites")) score += 1
        if (lower.contains("bedroom") || lower.contains("single bed") || lower.contains("double bed") || lower.contains("king bed") || lower.contains("queen bed") || lower.contains("room type") || lower.contains("standard room")) score += 2
        if (lower.contains("your stay at") || lower.contains("amount due at hotel") || lower.contains("price of the stay")) score += 2
        if (lower.contains("reservation made for") || lower.contains("guest name")) score += 1
        if (lower.contains("cancellation charge") || lower.contains("free cancellation") || lower.contains("cancellation policy")) score += 1
        return score >= 4
    }

    fun parse(
        rawText: String,
        sourceLabel: String = "Hotel PDF",
        nowMillis: Long = System.currentTimeMillis()
    ): ParsedHotelResult? {
        val normalized = rawText
            .replace('\u00A0', ' ')
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            // Fix glued OCR labels like "FromSaturday," -> "From Saturday," and "ToThursday," -> "To Thursday,"
            .replace(Regex("""\b(From|To)(Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sunday)\b"""), "$1 $2")
            .trim()

        if (normalized.length < 20) return null
        if (!looksLikeHotelVoucher(normalized)) return null

        val detected = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        val bookingNumber = extractBookingNumber(normalized)
        if (bookingNumber.isNotBlank()) detected.add("Booking # $bookingNumber")

        val dates = extractStayDates(normalized, nowMillis)
        val checkInIso = dates.firstOrNull()
        val checkOutIso = dates.getOrNull(1)

        if (checkInIso != null && checkOutIso != null) {
            detected.add("Check-in & Check-out")
        } else if (checkInIso != null) {
            warnings.add("Check-out date not found — please verify")
        } else {
            warnings.add("Stay dates not found — please verify")
        }

        val checkInTime = extractClockAfterLabel(
            normalized,
            listOf("CHECK-IN FROM", "CHECK IN FROM", "CHECK-IN TIME", "CHECK-IN", "CHECK IN")
        ).ifBlank { "14:00" }
        val checkOutTime = extractClockAfterLabel(
            normalized,
            listOf("CHECK-OUT BY", "CHECK OUT BY", "CHECK-OUT UNTIL", "CHECK-OUT TIME", "CHECK-OUT", "CHECK OUT")
        ).ifBlank { "12:00" }
        if (Regex("""check[\s\-]?in""", RegexOption.IGNORE_CASE).containsMatchIn(normalized) &&
            Regex("""\b\d{1,2}:\d{2}\b""").containsMatchIn(normalized)
        ) {
            detected.add("Times $checkInTime / $checkOutTime")
        }

        val (nightsParsed, guestsParsed, roomsParsed) = extractStayCounts(normalized)
        val finalCheckIn = checkInIso ?: FlightTimeUtils.todayIsoDateKey(nowMillis)
        val finalCheckOut = checkOutIso ?: FlightTimeUtils.addDaysToIsoDate(finalCheckIn, (nightsParsed.takeIf { it > 0 } ?: 1))
        val finalNights = nightsParsed.takeIf { it > 0 }
            ?: FlightTimeUtils.daysBetweenIsoDates(finalCheckIn, finalCheckOut).coerceAtLeast(1)
        if (nightsParsed > 0 || guestsParsed > 0) {
            detected.add("$finalNights night${if (finalNights == 1) "" else "s"}")
        }

        val (hotelName, starRating) = extractHotelNameAndStars(normalized)
        if (hotelName.isNotBlank()) {
            detected.add("Hotel name")
        } else {
            warnings.add("Hotel name not clearly detected — please edit")
        }

        val city = extractCity(normalized, hotelName)
        if (city.isNotBlank()) detected.add(city)

        val address = extractAddress(normalized, city)
        if (address.isNotBlank()) detected.add("Address")

        val email = extractEmail(normalized)
        val phone = extractPhone(normalized)
        if (email.isNotBlank() || phone.isNotBlank()) detected.add("Contact info")

        val roomType = extractRoomType(normalized)
        if (roomType.isNotBlank()) detected.add("Room type")

        val guestName = extractFieldValue(
            normalized,
            listOf("Reservation made for", "Guest name", "Primary guest", "Booked for guest")
        ).ifBlank {
            extractFieldValue(normalized, listOf("Contact"))
        }
        val bookedBy = extractFieldValue(
            normalized,
            listOf("Reservation made by", "Booked by", "Company")
        )

        val cancellation = extractCancellationPolicy(normalized)
        if (cancellation.isNotBlank()) detected.add("Cancellation policy")

        val (totalAmount, localAmount, amountDue) = extractPrices(normalized)
        if (totalAmount.isNotBlank() || amountDue.isNotBlank()) detected.add("Price summary")

        val status = when {
            normalized.contains("cancelled", ignoreCase = true) -> "Cancelled"
            normalized.contains("confirmed", ignoreCase = true) || normalized.contains("guaranteed", ignoreCase = true) -> "Confirmed"
            normalized.contains("pending", ignoreCase = true) -> "Pending"
            else -> "Confirmed"
        }

        if (hotelName.isBlank() && bookingNumber.isBlank() && checkInIso == null) {
            return null
        }

        val stay = HotelStay(
            hotelName = hotelName.ifBlank { "Hotel Stay" },
            city = city,
            starRating = starRating,
            address = address,
            bookingNumber = bookingNumber,
            status = status,
            checkInDateIso = finalCheckIn,
            checkInTime = checkInTime,
            checkOutDateIso = finalCheckOut,
            checkOutTime = checkOutTime,
            nights = finalNights,
            guests = guestsParsed,
            rooms = roomsParsed.coerceAtLeast(1),
            roomType = roomType,
            guestName = guestName,
            bookedBy = bookedBy,
            hotelEmail = email,
            hotelPhone = phone,
            cancellationPolicy = cancellation,
            totalAmount = totalAmount,
            localAmount = localAmount,
            amountDueText = amountDue,
            notes = "Imported from $sourceLabel"
        )

        return ParsedHotelResult(
            hotel = stay,
            detectedFields = detected,
            warnings = warnings,
            sourceLabel = sourceLabel
        )
    }

    private fun extractBookingNumber(text: String): String {
        val patterns = listOf(
            """\bBOOKING\s+(?:NUMBER|NO\.?|ID|REF(?:ERENCE)?|CODE)[ \t:#\-]+([A-Z0-9\-]{5,14})\b""",
            """\bCONFIRMATION\s+(?:NUMBER|NO\.?|CODE|ID)[ \t:#\-]+([A-Z0-9\-]{5,14})\b""",
            """\bRESERVATION\s+(?:NUMBER|NO\.?|CODE|ID)[ \t:#\-]+([A-Z0-9\-]{5,14})\b"""
        )
        for (pat in patterns) {
            for (m in Regex(pat, RegexOption.IGNORE_CASE).findAll(text)) {
                val candidate = m.groupValues[1].uppercase(Locale.US).trim('-')
                if (candidate !in bookingBlacklist && candidate.length >= 5) {
                    return candidate
                }
            }
        }
        return ""
    }

    private fun extractStayDates(text: String, nowMillis: Long): List<String> {
        val results = mutableListOf<String>()
        val currentYear = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.YEAR)

        // Prioritize explicit "From <date>" and "To <date>" lines first
        val fromToRegex = Regex(
            """\b(?:From|To|Check[\s\-]?in|Check[\s\-]?out)\s+(?:(?:Mon|Tue|Wed|Thu|Fri|Sat|Sun)[a-z]*,?\s+)?(\d{1,2})\s+(Jan(?:uary)?|Feb(?:ruary)?|Mar(?:ch)?|Apr(?:il)?|May|Jun(?:e)?|Jul(?:y)?|Aug(?:ust)?|Sep(?:t|tember)?|Oct(?:ober)?|Nov(?:ember)?|Dec(?:ember)?)(?:[\s,]+(\d{4}|\d{2}))?\b""",
            RegexOption.IGNORE_CASE
        )
        for (m in fromToRegex.findAll(text)) {
            val iso = buildIsoDate(m.groupValues[1], m.groupValues[2], m.groupValues[3], currentYear) ?: continue
            if (iso !in results) results.add(iso)
        }
        if (results.size >= 2) return results.take(2)

        // General "23 January 2027" / "23 Jan 27"
        val dmyText = Regex(
            """\b(\d{1,2})\s+(Jan(?:uary)?|Feb(?:ruary)?|Mar(?:ch)?|Apr(?:il)?|May|Jun(?:e)?|Jul(?:y)?|Aug(?:ust)?|Sep(?:t|tember)?|Oct(?:ober)?|Nov(?:ember)?|Dec(?:ember)?)(?:[\s,]+(\d{4}|\d{2}))?\b""",
            RegexOption.IGNORE_CASE
        )
        for (m in dmyText.findAll(text)) {
            val iso = buildIsoDate(m.groupValues[1], m.groupValues[2], m.groupValues[3], currentYear) ?: continue
            if (iso !in results) results.add(iso)
        }
        if (results.size >= 2) return results.take(2)

        // General "January 23, 2027"
        val mdyText = Regex(
            """\b(Jan(?:uary)?|Feb(?:ruary)?|Mar(?:ch)?|Apr(?:il)?|May|Jun(?:e)?|Jul(?:y)?|Aug(?:ust)?|Sep(?:t|tember)?|Oct(?:ober)?|Nov(?:ember)?|Dec(?:ember)?)\s+(\d{1,2})(?:[\s,]+(\d{4}|\d{2}))?\b""",
            RegexOption.IGNORE_CASE
        )
        for (m in mdyText.findAll(text)) {
            val iso = buildIsoDate(m.groupValues[2], m.groupValues[1], m.groupValues[3], currentYear) ?: continue
            if (iso !in results) results.add(iso)
        }
        if (results.size >= 2) return results.take(2)

        // ISO yyyy-MM-dd
        for (m in Regex("""\b(20\d{2})-(\d{2})-(\d{2})\b""").findAll(text)) {
            val iso = m.value
            if (iso !in results) results.add(iso)
        }
        return results.take(2)
    }

    private fun buildIsoDate(dayStr: String, monthStr: String, yearStr: String, currentYear: Int): String? {
        val day = dayStr.toIntOrNull() ?: return null
        val month = monthMap[monthStr.lowercase(Locale.US)] ?: return null
        if (day !in 1..31) return null
        val year = when (yearStr.length) {
            4 -> yearStr.toIntOrNull() ?: currentYear
            2 -> 2000 + (yearStr.toIntOrNull() ?: (currentYear % 100))
            else -> currentYear
        }
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    private fun extractClockAfterLabel(text: String, labels: List<String>): String {
        for (label in labels) {
            val regex = Regex(
                """${Regex.escape(label)}[ \t:\-]*(\d{1,2}):(\d{2})(?:\s*([AaPp][Mm]))?""",
                RegexOption.IGNORE_CASE
            )
            val m = regex.find(text) ?: continue
            var hour = m.groupValues[1].toIntOrNull() ?: continue
            val min = m.groupValues[2].toIntOrNull() ?: continue
            val mer = m.groupValues[3].uppercase(Locale.US)
            if (min !in 0..59) continue
            if (mer.isNotEmpty()) {
                if (hour !in 1..12) continue
                hour = when {
                    mer == "AM" && hour == 12 -> 0
                    mer == "PM" && hour != 12 -> hour + 12
                    else -> hour
                }
            } else if (hour !in 0..23) {
                continue
            }
            return String.format(Locale.US, "%02d:%02d", hour, min)
        }
        return ""
    }

    private fun extractStayCounts(text: String): Triple<Int, Int, Int> {
        val nights = Regex("""\b(\d{1,2})\s*nights?\b""", RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val guests = Regex("""\b(\d{1,2})\s*(?:people|persons?|guests?|adults?)\b""", RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val rooms = Regex("""\b(\d{1,2})\s*(?:bedrooms?|rooms?)\b""", RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 1
        return Triple(nights, guests, rooms)
    }

    private fun extractHotelNameAndStars(text: String): Pair<String, Int> {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        var stars = 0

        // Accor-style "Hotel 3" or "3 stars" / "4-star"
        Regex("""\bHotel\s+([1-5])\b""", RegexOption.IGNORE_CASE).find(text)?.let {
            stars = it.groupValues[1].toIntOrNull() ?: 0
        }
        if (stars == 0) {
            Regex("""\b([1-5])[\s\-]*stars?\b""", RegexOption.IGNORE_CASE).find(text)?.let {
                stars = it.groupValues[1].toIntOrNull() ?: 0
            }
        }

        // Pattern 1: Line right before a standalone "Hotel" or "Hotel 3" line (very reliable for Accor/ibis)
        for (i in 1 until lines.size) {
            val line = lines[i]
            val prev = lines[i - 1]
            if (Regex("""^Hotel(?:\s+[1-5])?$""", RegexOption.IGNORE_CASE).matches(line)) {
                val lowerPrev = prev.lowercase(Locale.US)
                if (prev.length in 4..70 &&
                    !lowerPrev.startsWith("your stay at") &&
                    !lowerPrev.startsWith("amount due") &&
                    !lowerPrev.startsWith("from ") &&
                    !lowerPrev.startsWith("to ") &&
                    !noiseHotelLines.any { lowerPrev == it }
                ) {
                    return prev to stars
                }
            }
        }

        // Pattern 2: Line right after "Your stay at <CITY>"
        for (i in 0 until lines.size - 1) {
            if (lines[i].startsWith("Your stay at", ignoreCase = true)) {
                val next = lines[i + 1]
                if (next.length in 4..70 && !next.startsWith("CHECK-IN", ignoreCase = true)) {
                    return next to stars
                }
            }
        }

        // Pattern 3: Explicit "Hotel Name:" / "Property:"
        val labelled = extractFieldValue(text, listOf("Hotel name", "Property name", "Property", "Accommodation"))
        if (labelled.length in 4..70) return labelled to stars

        // Pattern 4: Any clean line containing hotel brand keywords
        val brandLine = lines.firstOrNull { line ->
            val l = line.lowercase(Locale.US)
            line.length in 5..65 &&
                !l.contains("@") &&
                !l.contains("amount due") &&
                !l.contains("reservation") &&
                !l.contains("cancellation") &&
                !l.startsWith("from ") &&
                !l.startsWith("to ") &&
                Regex("""\b(ibis|novotel|sofitel|pullman|mercur|hyatt|marriott|hilton|sheraton|radisson|taj|oberoi|itc|lemon tree|holiday inn|ramada|crowne plaza|hotel|resort|suites|inn)\b""", RegexOption.IGNORE_CASE)
                    .containsMatchIn(line)
        }
        return (brandLine.orEmpty()) to stars
    }

    private fun extractCity(text: String, hotelName: String): String {
        Regex("""Your[ \t]+stay[ \t]+at[ \t]+([A-Za-z][A-Za-z \t]{1,30})""", RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.get(1)?.trim()?.let { raw ->
                return toTitleCase(raw)
            }

        // Fallback: uppercase city before ", United Arab Emirates" / ", India" etc.
        Regex(""",[ \t]*([A-Za-z \t]{3,25}),[ \t]*(United Arab Emirates|UAE|India|Singapore|Thailand|United Kingdom|UK|France|Italy|USA)\b""", RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.get(1)?.trim()?.let { raw ->
                if (!raw.contains("box", ignoreCase = true)) return toTitleCase(raw)
            }

        val knownCities = listOf("Dubai", "Abu Dhabi", "Mumbai", "New Delhi", "Delhi", "Ahmedabad", "Bengaluru", "Goa", "Jaipur", "London", "Singapore", "Bangkok", "Paris", "Tokyo", "Doha")
        return knownCities.firstOrNull { hotelName.contains(it, ignoreCase = true) || text.contains(it, ignoreCase = true) }.orEmpty()
    }

    private fun extractAddress(text: String, city: String): String {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val streetRegex = Regex("""\b(Road|Rd|Street|St|Avenue|Ave|Boulevard|Blvd|P\.?O\.?\s*Box|PO Box|Deira|Marina|Sector|Block|Plot|Highway|Lane|Square)\b""", RegexOption.IGNORE_CASE)
        val idx = lines.indexOfFirst { line ->
            line.length in 10..110 &&
                !line.contains("http", ignoreCase = true) &&
                !line.contains("@") &&
                !line.contains("cancellation", ignoreCase = true) &&
                !line.contains("reservation", ignoreCase = true) &&
                (streetRegex.containsMatchIn(line) || (city.isNotBlank() && line.contains(",") && line.contains(city, ignoreCase = true)))
        }
        if (idx < 0) return ""
        val sb = StringBuilder(lines[idx])
        // Append next line if the address wraps (e.g. "..., United" + "Arab Emirates")
        if (idx + 1 < lines.size) {
            val next = lines[idx + 1]
            val looksLikeContinuation = next.length in 3..45 &&
                !next.contains("@") &&
                !next.contains("check-in", ignoreCase = true) &&
                !next.contains("price", ignoreCase = true) &&
                !next.contains("total", ignoreCase = true) &&
                !next.contains("standard", ignoreCase = true) &&
                !next.contains("room", ignoreCase = true) &&
                (next.contains("Emirates", ignoreCase = true) ||
                    next.contains("India", ignoreCase = true) ||
                    next.contains("Singapore", ignoreCase = true) ||
                    next.contains("Kingdom", ignoreCase = true) ||
                    next.contains("Thailand", ignoreCase = true) ||
                    lines[idx].endsWith("United", ignoreCase = true) ||
                    lines[idx].endsWith(","))
            if (looksLikeContinuation) {
                sb.append(" ").append(next)
            }
        }
        return sb.toString().replace(Regex("""\s+"""), " ").trim()
    }

    private fun extractEmail(text: String): String =
        Regex("""[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}""")
            .find(text)?.value.orEmpty()

    private fun extractPhone(text: String): String {
        val m = Regex("""(?:tel|phone|call|mobile)[ \t:#\-]*(\+?\d[\d\s\-]{7,18}\d)""", RegexOption.IGNORE_CASE)
            .find(text)
        return m?.groupValues?.get(1)?.trim().orEmpty()
    }

    private fun extractRoomType(text: String): String {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val labelled = extractFieldValue(text, listOf("Room type", "Room category"))
        if (labelled.length in 4..80) return labelled

        return lines.firstOrNull { line ->
            val l = line.lowercase(Locale.US)
            line.length in 6..75 &&
                !l.contains("price of") &&
                !l.contains("amount") &&
                !l.contains("booked for") &&
                !l.contains("nights") &&
                !l.contains("bedroom") &&
                !l.contains("cancellation") &&
                Regex("""\b(standard|deluxe|superior|executive|suite|family|twin|king|queen|double|single)\b.*\b(room|suite|bed|beds|villa|studio)\b""", RegexOption.IGNORE_CASE)
                    .containsMatchIn(line)
        }.orEmpty()
    }

    private fun extractFieldValue(text: String, labels: List<String>): String {
        for (label in labels) {
            val regex = Regex("""\b${Regex.escape(label)}[ \t]*:[ \t]*([^\r\n]+)""", RegexOption.IGNORE_CASE)
            val m = regex.find(text)
            if (m != null) {
                val value = m.groupValues[1].trim()
                if (value.isNotBlank() && !value.startsWith("5 nights", ignoreCase = true)) {
                    return value.take(80)
                }
            }
        }
        return ""
    }

    private fun extractCancellationPolicy(text: String): String {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val idx = lines.indexOfFirst {
            it.contains("cancellation charge", ignoreCase = true) ||
                it.contains("free cancellation", ignoreCase = true) ||
                it.contains("non-refundable", ignoreCase = true) ||
                it.contains("cancellation policy", ignoreCase = true)
        }
        if (idx < 0) return ""
        val parts = mutableListOf(lines[idx])
        if (idx + 1 < lines.size) {
            val next = lines[idx + 1]
            if (!next.contains("total amount", ignoreCase = true) &&
                !next.contains("amount due", ignoreCase = true) &&
                !next.contains("booked for", ignoreCase = true) &&
                next.length <= 90 &&
                !lines[idx].endsWith(".")
            ) {
                parts.add(next)
            }
        }
        return parts.joinToString(" ").replace(Regex("""\s+"""), " ").trim().take(200)
    }

    private fun extractPrices(text: String): Triple<String, String, String> {
        val moneyToken = """((?:₹|Rs\.?|INR|AED|USD|\$|EUR|€|GBP|£)\s?[\d,]+(?:\.\d{1,2})?)"""
        val total = Regex("""Total\s+amount[ \t:]*$moneyToken""", RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.get(1)?.trim().orEmpty()
        val local = Regex("""Approx\.?[ \t]*$moneyToken""", RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.get(1)?.trim()?.let { "Approx. $it" }.orEmpty()
        val due = Regex("""Amount\s+due\s+at\s+hotel[ \t:]*$moneyToken""", RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.get(1)?.trim().orEmpty()
        return Triple(total, local, due)
    }

    private fun toTitleCase(input: String): String =
        input.trim().lowercase(Locale.US).split(Regex("""\s+"""))
            .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase(Locale.US) } }
}
