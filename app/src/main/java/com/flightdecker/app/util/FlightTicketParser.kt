package com.flightdecker.app.util

import com.flightdecker.app.data.Airport
import com.flightdecker.app.data.AirportDirectory
import com.flightdecker.app.data.Flight
import com.flightdecker.app.data.FlightStatus
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class ParsedTicketResult(
    val flight: Flight,
    val detectedFields: List<String>,
    val warnings: List<String>,
    val sourceLabel: String
)

object FlightTicketParser {

    private val monthMap = mapOf(
        "jan" to 0, "january" to 0,
        "feb" to 1, "february" to 1,
        "mar" to 2, "march" to 2,
        "apr" to 3, "april" to 3,
        "may" to 4,
        "jun" to 5, "june" to 5,
        "jul" to 6, "july" to 6,
        "aug" to 7, "august" to 7,
        "sep" to 8, "sept" to 8, "september" to 8,
        "oct" to 9, "october" to 9,
        "nov" to 10, "november" to 10,
        "dec" to 11, "december" to 11
    )

    private val pnrBlacklist = setOf(
        "NUMBER", "STATUS", "FLIGHT", "TICKET", "BOOKED", "ACTIVE",
        "BOARD", "SELECT", "INDIAN", "AIRLIN", "PLEASE", "DETAIL",
        "REPORT", "RETURN", "ORIGIN", "DEPART", "ARRIVE", "CHANGE",
        "TRAVEL", "WINDOW", "NORMAL", "ISSUED", "AMOUNT", "TOTALS"
    )

    private data class ParsedDate(val year: Int, val monthZero: Int, val day: Int)
    private data class ParsedClock(val hour24: Int, val minute: Int)

    fun parse(
        rawText: String,
        sourceLabel: String = "Ticket PDF",
        nowMillis: Long = System.currentTimeMillis()
    ): ParsedTicketResult? {
        val text = rawText.replace('\u00A0', ' ').trim()
        if (text.length < 12) return null

        val detected = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        // 1. Flight number (prefer known airline prefixes from AirportDirectory)
        val flightNumber = extractFlightNumber(text)
        val resolvedAirline = flightNumber?.let { AirportDirectory.resolveAirlineName(it) }.orEmpty()
        val finalFlightNumber = if (flightNumber != null) {
            detected.add("Flight $flightNumber")
            flightNumber
        } else {
            warnings.add("Flight number not found — please verify")
            "XX 000"
        }
        val finalAirline = resolvedAirline.ifBlank {
            detectAirlineByName(text) ?: "Airline"
        }

        // 2. Origin & Destination airports
        val (origin, dest) = extractRoute(text)
        if (origin != null && dest != null) {
            detected.add("Route ${origin.code} → ${dest.code}")
        } else {
            warnings.add("Could not confidently detect both airports — please check")
        }
        val finalOrigin = origin ?: AirportDirectory.findByCode("BOM")!!
        val finalDest = dest ?: AirportDirectory.findByCode("DEL")!!

        // 3. Dates (up to 2 distinct dates: departure, arrival)
        val dates = extractDates(text, nowMillis)
        val depDate = dates.firstOrNull() ?: currentDateInZone(finalOrigin.timeZoneId, nowMillis)
        val arrDate = dates.getOrNull(1) ?: depDate
        if (dates.isNotEmpty()) {
            detected.add("Date")
        } else {
            warnings.add("Flight date not found — defaulted to today")
        }

        // 4. Times (departure & arrival)
        val times = extractTimes(text)
        val depClock = times.firstOrNull() ?: ParsedClock(10, 0)
        val arrClock = times.getOrNull(1) ?: ParsedClock((depClock.hour24 + 2) % 24, depClock.minute)
        if (times.size >= 2) {
            detected.add("Dep & Arr times")
        } else if (times.size == 1) {
            warnings.add("Only one time detected — please confirm arrival time")
        } else {
            warnings.add("Times not detected — please set departure & arrival times")
        }

        val depMillis = FlightTimeUtils.combineDateAndTimeInZone(
            depDate.year, depDate.monthZero, depDate.day,
            depClock.hour24, depClock.minute, finalOrigin.timeZoneId
        )
        var arrMillis = FlightTimeUtils.combineDateAndTimeInZone(
            arrDate.year, arrDate.monthZero, arrDate.day,
            arrClock.hour24, arrClock.minute, finalDest.timeZoneId
        )
        // Automatically bump overnight arrival to next day if arr <= dep
        var guard = 0
        while (arrMillis <= depMillis && guard < 2) {
            arrMillis += 24L * 3_600_000L
            guard++
        }

        // 5. Terminals & Gates
        val terminals = extractTerminals(text)
        val depTerm = terminals.getOrNull(0).orEmpty()
        val arrTerm = terminals.getOrNull(1).orEmpty()
        if (depTerm.isNotBlank() || arrTerm.isNotBlank()) detected.add("Terminal")

        val gates = extractGates(text)
        val depGate = gates.getOrNull(0).orEmpty()
        val arrGate = gates.getOrNull(1).orEmpty()
        if (depGate.isNotBlank() || arrGate.isNotBlank()) detected.add("Gate")

        // 6. Seat, PNR, Baggage
        val seat = extractSeat(text)
        if (seat.isNotBlank()) detected.add("Seat $seat")

        val pnr = extractPnr(text)
        if (pnr.isNotBlank()) detected.add("PNR $pnr")

        val belt = extractBaggage(text)
        if (belt.isNotBlank()) detected.add("Belt $belt")

        // Reject completely unrelated PDFs (no flight number AND no airport route)
        if (flightNumber == null && (origin == null || dest == null)) {
            return null
        }

        val flight = Flight(
            flightNumber = finalFlightNumber,
            airlineName = finalAirline,
            originCode = finalOrigin.code,
            originCity = finalOrigin.city,
            originTimeZone = finalOrigin.timeZoneId,
            departureTimeMillis = depMillis,
            destCode = finalDest.code,
            destCity = finalDest.city,
            destTimeZone = finalDest.timeZoneId,
            arrivalTimeMillis = arrMillis,
            terminalDep = depTerm,
            gateDep = depGate,
            terminalArr = arrTerm,
            gateArr = arrGate,
            baggageBelt = belt,
            seat = seat,
            pnr = pnr,
            status = FlightStatus.SCHEDULED,
            notes = "Imported from $sourceLabel"
        )

        return ParsedTicketResult(
            flight = flight,
            detectedFields = detected,
            warnings = warnings,
            sourceLabel = sourceLabel
        )
    }

    private fun extractFlightNumber(text: String): String? {
        val candidateRegex = Regex("""\b([A-Z0-9]{2})[\s\-]?(\d{2,4})\b""")
        val upper = text.uppercase(Locale.US)

        // Pass 1: known airline IATA prefix
        for (match in candidateRegex.findAll(upper)) {
            val code = match.groupValues[1]
            val num = match.groupValues[2]
            if (code in AirportDirectory.airlines) {
                return "$code $num"
            }
        }
        // Pass 2: explicit "Flight: XX 123" pattern
        val labelledRegex = Regex("""FLIGHT(?:\s+NO\.?|\s+NUMBER)?[:\s]+([A-Z]{2})[\s\-]?(\d{2,4})\b""")
        labelledRegex.find(upper)?.let { m ->
            return "${m.groupValues[1]} ${m.groupValues[2]}"
        }
        return null
    }

    private fun detectAirlineByName(text: String): String? {
        val lower = text.lowercase(Locale.US)
        return AirportDirectory.airlines.values.firstOrNull { lower.contains(it.lowercase(Locale.US)) }
    }

    private fun extractRoute(text: String): Pair<Airport?, Airport?> {
        val upper = text.uppercase(Locale.US)

        // Explicit arrow/dash/to pattern: BOM -> DXB, BOM - DXB, BOM TO DXB
        val routeRegex = Regex("""\b([A-Z]{3})\s*(?:->|→|–|—|-|TO)\s*([A-Z]{3})\b""")
        for (m in routeRegex.findAll(upper)) {
            val a = AirportDirectory.findByCode(m.groupValues[1])
            val b = AirportDirectory.findByCode(m.groupValues[2])
            if (a != null && b != null && a.code != b.code) {
                return a to b
            }
        }

        // Fallback: first two distinct known IATA codes in text (preferring parenthesized codes like "(BOM)")
        val parenMatches = Regex("""\(([A-Z]{3})\)""").findAll(upper)
            .mapNotNull { AirportDirectory.findByCode(it.groupValues[1]) }
            .distinctBy { it.code }
            .toList()
        if (parenMatches.size >= 2) {
            return parenMatches[0] to parenMatches[1]
        }

        val tokenMatches = Regex("""\b([A-Z]{3})\b""").findAll(upper)
            .mapNotNull { AirportDirectory.findByCode(it.groupValues[1]) }
            .distinctBy { it.code }
            .toList()
        if (tokenMatches.size >= 2) {
            return tokenMatches[0] to tokenMatches[1]
        }
        return tokenMatches.firstOrNull() to null
    }

    private fun extractDates(text: String, nowMillis: Long): List<ParsedDate> {
        val results = mutableListOf<ParsedDate>()
        val currentYear = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.YEAR)

        // Pattern 1: "30 Dec 2026" or "30 Dec"
        val dayMonthYear = Regex(
            """\b(\d{1,2})\s+(Jan(?:uary)?|Feb(?:ruary)?|Mar(?:ch)?|Apr(?:il)?|May|Jun(?:e)?|Jul(?:y)?|Aug(?:ust)?|Sep(?:t|tember)?|Oct(?:ober)?|Nov(?:ember)?|Dec(?:ember)?)(?:[\s,]+(\d{4}))?\b""",
            RegexOption.IGNORE_CASE
        )
        for (m in dayMonthYear.findAll(text)) {
            val day = m.groupValues[1].toIntOrNull() ?: continue
            val month = monthMap[m.groupValues[2].lowercase(Locale.US)] ?: continue
            val year = m.groupValues[3].toIntOrNull() ?: inferYear(month, day, currentYear, nowMillis)
            if (day in 1..31) {
                val candidate = ParsedDate(year, month, day)
                if (candidate !in results) results.add(candidate)
            }
        }

        // Pattern 2: "Dec 30, 2026" or "Dec 30"
        if (results.isEmpty()) {
            val monthDayYear = Regex(
                """\b(Jan(?:uary)?|Feb(?:ruary)?|Mar(?:ch)?|Apr(?:il)?|May|Jun(?:e)?|Jul(?:y)?|Aug(?:ust)?|Sep(?:t|tember)?|Oct(?:ober)?|Nov(?:ember)?|Dec(?:ember)?)\s+(\d{1,2})(?:[\s,]+(\d{4}))?\b""",
                RegexOption.IGNORE_CASE
            )
            for (m in monthDayYear.findAll(text)) {
                val month = monthMap[m.groupValues[1].lowercase(Locale.US)] ?: continue
                val day = m.groupValues[2].toIntOrNull() ?: continue
                val year = m.groupValues[3].toIntOrNull() ?: inferYear(month, day, currentYear, nowMillis)
                if (day in 1..31) {
                    val candidate = ParsedDate(year, month, day)
                    if (candidate !in results) results.add(candidate)
                }
            }
        }

        // Pattern 3: ISO "2026-12-30"
        if (results.isEmpty()) {
            val iso = Regex("""\b(20\d{2})-(\d{2})-(\d{2})\b""")
            for (m in iso.findAll(text)) {
                val y = m.groupValues[1].toInt()
                val mo = m.groupValues[2].toInt() - 1
                val d = m.groupValues[3].toInt()
                if (mo in 0..11 && d in 1..31) {
                    val candidate = ParsedDate(y, mo, d)
                    if (candidate !in results) results.add(candidate)
                }
            }
        }

        // Pattern 4: Numeric "30/12/2026" or "30-12-2026" (day/month/year)
        if (results.isEmpty()) {
            val dmy = Regex("""\b(\d{1,2})[/\-](\d{1,2})[/\-](20\d{2})\b""")
            for (m in dmy.findAll(text)) {
                val d = m.groupValues[1].toInt()
                val mo = m.groupValues[2].toInt() - 1
                val y = m.groupValues[3].toInt()
                if (mo in 0..11 && d in 1..31) {
                    val candidate = ParsedDate(y, mo, d)
                    if (candidate !in results) results.add(candidate)
                }
            }
        }

        return results.take(2)
    }

    private fun extractTimes(text: String): List<ParsedClock> {
        val results = mutableListOf<ParsedClock>()
        val timeRegex = Regex("""\b(\d{1,2}):(\d{2})(?:\s*([AaPp][Mm]))?\b""")
        for (m in timeRegex.findAll(text)) {
            var hour = m.groupValues[1].toIntOrNull() ?: continue
            val minute = m.groupValues[2].toIntOrNull() ?: continue
            val meridiem = m.groupValues[3].uppercase(Locale.US)
            if (minute !in 0..59) continue

            if (meridiem.isNotEmpty()) {
                if (hour !in 1..12) continue
                hour = when {
                    meridiem == "AM" && hour == 12 -> 0
                    meridiem == "PM" && hour != 12 -> hour + 12
                    else -> hour
                }
            } else {
                if (hour !in 0..23) continue
            }

            // Skip likely duration tokens like "03:35 hrs"
            val after = text.substring(m.range.last + 1, (m.range.last + 6).coerceAtMost(text.length)).lowercase(Locale.US)
            if (after.startsWith(" hr") || after.startsWith("hr")) continue

            results.add(ParsedClock(hour, minute))
        }
        return results.take(2)
    }

    private fun extractTerminals(text: String): List<String> {
        val results = mutableListOf<String>()
        val termRegex = Regex("""\b(?:TERMINAL|TERM)[:\s\-]*([A-Z0-9]{1,2})\b|\bT([1-5][A-D]?)\b""", RegexOption.IGNORE_CASE)
        for (m in termRegex.findAll(text)) {
            val raw = m.groupValues[1].ifBlank { m.groupValues[2] }.uppercase(Locale.US)
            if (raw.isNotBlank() && raw !in setOf("TO", "TH")) {
                results.add(raw)
            }
        }
        return results.take(2)
    }

    private fun extractGates(text: String): List<String> {
        val results = mutableListOf<String>()
        val gateRegex = Regex("""\bGATE[:\s#\-]*([A-Z]?\d{1,3}[A-Z]?)\b""", RegexOption.IGNORE_CASE)
        for (m in gateRegex.findAll(text)) {
            results.add(m.groupValues[1].uppercase(Locale.US))
        }
        return results.take(2)
    }

    private fun extractSeat(text: String): String {
        val regex = Regex("""\bSEAT(?:\s+NO\.?)?[:\s#\-]*(\d{1,2}[A-K])\b""", RegexOption.IGNORE_CASE)
        return regex.find(text)?.groupValues?.get(1)?.uppercase(Locale.US).orEmpty()
    }

    private fun extractPnr(text: String): String {
        val regex = Regex(
            """\b(?:PNR|BOOKING\s+(?:REF(?:ERENCE)?|ID|CODE)|CONFIRMATION(?:\s+NO\.?)?|RECORD\s+LOCATOR)[ \t:#\-]+([A-Z0-9]{5,8})\b""",
            RegexOption.IGNORE_CASE
        )
        for (m in regex.findAll(text)) {
            val candidate = m.groupValues[1].uppercase(Locale.US)
            if (candidate !in pnrBlacklist && candidate.any { it.isLetter() }) {
                return candidate
            }
        }
        return ""
    }

    private fun extractBaggage(text: String): String {
        val regex = Regex("""\b(?:BELT|CAROUSEL)[:\s#\-]*([A-Z0-9]{1,4})\b""", RegexOption.IGNORE_CASE)
        return regex.find(text)?.groupValues?.get(1)?.uppercase(Locale.US).orEmpty()
    }

    private fun inferYear(monthZero: Int, day: Int, currentYear: Int, nowMillis: Long): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(currentYear, monthZero, day)
        }
        // If the date is more than 120 days in the past, assume next year
        return if (cal.timeInMillis < nowMillis - 120L * 24 * 3_600_000L) {
            currentYear + 1
        } else {
            currentYear
        }
    }

    private fun currentDateInZone(zoneId: String, nowMillis: Long): ParsedDate {
        val cal = Calendar.getInstance(TimeZone.getTimeZone(zoneId)).apply { timeInMillis = nowMillis }
        return ParsedDate(
            year = cal.get(Calendar.YEAR),
            monthZero = cal.get(Calendar.MONTH),
            day = cal.get(Calendar.DAY_OF_MONTH)
        )
    }
}
