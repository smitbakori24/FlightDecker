package com.flightdecker.app.util

import com.flightdecker.app.data.Airport
import com.flightdecker.app.data.AirportDirectory
import com.flightdecker.app.data.Flight
import com.flightdecker.app.data.FlightStatus
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class TripType(val label: String) {
    ONE_WAY("One-way"),
    CONNECTING("Connecting"),
    ROUND_TRIP("Round trip"),
    MULTI_CITY("Multi-city")
}

data class ParsedFlightSegment(
    val flight: Flight,
    val legIndex: Int,
    val roleLabel: String,
    val layoverMinutesBefore: Long? = null,
    val layoverAirportCode: String? = null,
    val detectedFields: List<String> = emptyList(),
    val warnings: List<String> = emptyList()
)

data class ParsedItineraryResult(
    val segments: List<ParsedFlightSegment>,
    val tripType: TripType,
    val sourceLabel: String
)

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
        "NUMBER", "STATUS", "FLIGHT", "TICKET", "BOOKED", "BOOKING", "ACTIVE",
        "BOARD", "SELECT", "INDIAN", "AIRLIN", "PLEASE", "DETAIL", "DETAILS",
        "REPORT", "RETURN", "ORIGIN", "DEPART", "ARRIVE", "CHANGE", "CONFIRM",
        "TRAVEL", "WINDOW", "NORMAL", "ISSUED", "AMOUNT", "TOTALS", "SUMMARY",
        "RECEIPT", "ITINERARY", "SECTOR", "OPTION", "OUTBOND", "INBOUND", "ONWARD"
    )

    private data class ParsedDate(val year: Int, val monthZero: Int, val day: Int)
    private data class ParsedClock(val hour24: Int, val minute: Int)
    private data class FlightAnchor(val flightNumber: String, val startIndex: Int, val endIndex: Int)

    /** Single-flight convenience wrapper (backwards compatible). */
    fun parse(
        rawText: String,
        sourceLabel: String = "Ticket PDF",
        nowMillis: Long = System.currentTimeMillis()
    ): ParsedTicketResult? {
        val itinerary = parseAll(rawText, sourceLabel, nowMillis) ?: return null
        val first = itinerary.segments.firstOrNull() ?: return null
        return ParsedTicketResult(
            flight = first.flight,
            detectedFields = first.detectedFields,
            warnings = first.warnings,
            sourceLabel = sourceLabel
        )
    }

    /** Multi-leg, connecting, and round-trip ticket parser. */
    fun parseAll(
        rawText: String,
        sourceLabel: String = "Ticket PDF",
        nowMillis: Long = System.currentTimeMillis()
    ): ParsedItineraryResult? {
        val text = rawText.replace('\u00A0', ' ').trim()
        if (text.length < 12) return null

        val sharedPnr = extractPnr(text)
        val anchors = findFlightAnchors(text)

        val rawSegments = if (anchors.size >= 2) {
            parseAnchoredSegments(text, anchors, sharedPnr, sourceLabel, nowMillis)
        } else {
            emptyList()
        }

        val parsedSingle = if (rawSegments.isEmpty()) {
            parseChunk(
                chunkText = text,
                forcedFlightNumber = anchors.firstOrNull()?.flightNumber,
                fallbackPnr = sharedPnr,
                fallbackDepDate = null,
                sourceLabel = sourceLabel,
                nowMillis = nowMillis
            )?.let { listOf(it) } ?: emptyList()
        } else {
            rawSegments
        }

        if (parsedSingle.isEmpty()) return null

        // Deduplicate identical (flightNumber, origin, dest, departureDate) segments
        val unique = mutableListOf<ParsedTicketResult>()
        val seenKeys = mutableSetOf<String>()
        for (item in parsedSingle) {
            val f = item.flight
            val key = "${f.flightNumber}|${f.originCode}|${f.destCode}|${f.departureIsoDate()}"
            if (seenKeys.add(key)) {
                unique.add(item)
            }
        }

        val sorted = unique.sortedBy { it.flight.departureTimeMillis }
        if (sorted.isEmpty()) return null

        val (tripType, labelledSegments) = classifyAndLabelSegments(sorted)
        return ParsedItineraryResult(
            segments = labelledSegments,
            tripType = tripType,
            sourceLabel = sourceLabel
        )
    }

    private fun parseAnchoredSegments(
        fullText: String,
        anchors: List<FlightAnchor>,
        sharedPnr: String,
        sourceLabel: String,
        nowMillis: Long
    ): List<ParsedTicketResult> {
        val results = mutableListOf<ParsedTicketResult>()
        var lastKnownDate: ParsedDate? = null

        for (i in anchors.indices) {
            val anchor = anchors[i]
            val prevEnd = if (i == 0) 0 else anchors[i - 1].endIndex
            val nextStart = if (i + 1 < anchors.size) anchors[i + 1].startIndex else fullText.length

            // Start slightly before the anchor to catch section labels/dates on the same line,
            // without bleeding into the previous leg's body.
            val chunkStart = findChunkStart(fullText, prevEnd, anchor.startIndex)
            val chunkEnd = nextStart.coerceAtLeast(anchor.endIndex)
            val chunkText = fullText.substring(chunkStart, chunkEnd)

            // Also inspect a tiny window just before the anchor for "Return / Outbound / Leg" cues or date
            val parsed = parseChunk(
                chunkText = chunkText,
                forcedFlightNumber = anchor.flightNumber,
                fallbackPnr = sharedPnr,
                fallbackDepDate = lastKnownDate,
                sourceLabel = sourceLabel,
                nowMillis = nowMillis
            ) ?: continue

            val depDateCal = Calendar.getInstance(TimeZone.getTimeZone(parsed.flight.originTimeZone)).apply {
                timeInMillis = parsed.flight.departureTimeMillis
            }
            lastKnownDate = ParsedDate(
                depDateCal.get(Calendar.YEAR),
                depDateCal.get(Calendar.MONTH),
                depDateCal.get(Calendar.DAY_OF_MONTH)
            )
            results.add(parsed)
        }
        return results
    }

    private fun findChunkStart(text: String, prevAnchorEnd: Int, anchorStart: Int): Int {
        // Walk back to the start of the current line (up to 40 chars) so e.g. "IndiGo 6E-2041" stays intact
        val lineStart = text.lastIndexOf('\n', (anchorStart - 1).coerceAtLeast(0))
        val candidate = if (lineStart >= prevAnchorEnd) lineStart + 1 else prevAnchorEnd
        return candidate.coerceIn(prevAnchorEnd, anchorStart)
    }

    private fun findFlightAnchors(text: String): List<FlightAnchor> {
        val upper = text.uppercase(Locale.US)
        val candidateRegex = Regex("""\b([A-Z0-9]{2})[\s\-]?(\d{2,4})\b""")
        val raw = mutableListOf<FlightAnchor>()

        for (match in candidateRegex.findAll(upper)) {
            val code = match.groupValues[1]
            val num = match.groupValues[2]
            if (code !in AirportDirectory.airlines) continue

            // Guard against matching 4-digit years like "2026" or durations/prices
            val formatted = "$code $num"
            val before = upper.substring((match.range.first - 1).coerceAtLeast(0), match.range.first)
            if (before == "/" || before == ":") continue

            raw.add(FlightAnchor(formatted, match.range.first, match.range.last + 1))
        }

        // Collapse immediate duplicate mentions of the exact same flight number (e.g., "AI 919 ... Operating: AI 919")
        val filtered = mutableListOf<FlightAnchor>()
        for (anchor in raw) {
            val last = filtered.lastOrNull()
            if (last != null && last.flightNumber == anchor.flightNumber && (anchor.startIndex - last.endIndex) < 80) {
                continue
            }
            filtered.add(anchor)
        }
        return filtered
    }

    private fun classifyAndLabelSegments(
        sorted: List<ParsedTicketResult>
    ): Pair<TripType, List<ParsedFlightSegment>> {
        if (sorted.size == 1) {
            val s = sorted[0]
            return TripType.ONE_WAY to listOf(
                ParsedFlightSegment(
                    flight = s.flight,
                    legIndex = 1,
                    roleLabel = "One-way",
                    detectedFields = s.detectedFields,
                    warnings = s.warnings
                )
            )
        }

        val layovers = arrayOfNulls<Long>(sorted.size)
        val layoverAirports = arrayOfNulls<String>(sorted.size)
        var hasConnection = false

        for (i in 1 until sorted.size) {
            val prev = sorted[i - 1].flight
            val curr = sorted[i].flight
            val gapMinutes = (curr.effectiveDepartureMillis - prev.effectiveArrivalMillis) / 60_000L
            if (prev.destCode == curr.originCode && gapMinutes in 15L..(24L * 60L)) {
                layovers[i] = gapMinutes
                layoverAirports[i] = curr.originCode
                hasConnection = true
            }
        }

        val first = sorted.first().flight
        val last = sorted.last().flight
        val isRoundTripLoop = first.originCode == last.destCode &&
            (sorted.size == 2 && !hasConnection || sorted.size >= 3 && hasSplitBetweenOutboundAndReturn(layovers))

        val tripType = when {
            isRoundTripLoop -> TripType.ROUND_TRIP
            hasConnection -> TripType.CONNECTING
            else -> TripType.MULTI_CITY
        }

        // Split index for round-trip (first index with no layover after index 0)
        val returnStartIndex = if (tripType == TripType.ROUND_TRIP) {
            (1 until sorted.size).firstOrNull { layovers[it] == null } ?: (sorted.size / 2)
        } else {
            Int.MAX_VALUE
        }

        val segments = sorted.mapIndexed { idx, item ->
            val role = when (tripType) {
                TripType.ROUND_TRIP -> if (idx < returnStartIndex) {
                    val outboundCount = returnStartIndex
                    if (outboundCount == 1) "Outbound" else "Outbound ${idx + 1}/$outboundCount"
                } else {
                    val returnCount = sorted.size - returnStartIndex
                    val rIdx = idx - returnStartIndex + 1
                    if (returnCount == 1) "Return" else "Return $rIdx/$returnCount"
                }
                TripType.CONNECTING -> "Leg ${idx + 1} of ${sorted.size}"
                else -> "Flight ${idx + 1}"
            }

            val layoverMin = layovers[idx]
            val layoverApt = layoverAirports[idx]
            val enrichedNotes = buildString {
                append(item.flight.notes)
                if (tripType == TripType.ROUND_TRIP) {
                    append(" • $role")
                }
                if (layoverMin != null && layoverApt != null) {
                    append(" • ${FlightTimeUtils.formatDurationMinutes(layoverMin)} layover at $layoverApt")
                }
            }

            ParsedFlightSegment(
                flight = item.flight.copy(notes = enrichedNotes),
                legIndex = idx + 1,
                roleLabel = role,
                layoverMinutesBefore = layoverMin,
                layoverAirportCode = layoverApt,
                detectedFields = item.detectedFields,
                warnings = item.warnings
            )
        }

        return tripType to segments
    }

    private fun hasSplitBetweenOutboundAndReturn(layovers: Array<Long?>): Boolean =
        (1 until layovers.size).any { layovers[it] == null }

    private fun parseChunk(
        chunkText: String,
        forcedFlightNumber: String?,
        fallbackPnr: String,
        fallbackDepDate: ParsedDate?,
        sourceLabel: String,
        nowMillis: Long
    ): ParsedTicketResult? {
        val detected = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        val flightNumber = forcedFlightNumber ?: extractFlightNumber(chunkText)
        val resolvedAirline = flightNumber?.let { AirportDirectory.resolveAirlineName(it) }.orEmpty()
        val finalFlightNumber = if (flightNumber != null) {
            detected.add("Flight $flightNumber")
            flightNumber
        } else {
            warnings.add("Flight number not found — please verify")
            "XX 000"
        }
        val finalAirline = resolvedAirline.ifBlank {
            detectAirlineByName(chunkText) ?: "Airline"
        }

        val (origin, dest) = extractRoute(chunkText)
        if (origin != null && dest != null) {
            detected.add("Route ${origin.code} → ${dest.code}")
        } else {
            warnings.add("Could not confidently detect both airports — please check")
        }

        // Reject unrelated chunks that don't contain both airports or a valid flight number
        if (flightNumber == null && (origin == null || dest == null)) {
            return null
        }

        val finalOrigin = origin ?: AirportDirectory.findByCode("BOM")!!
        val finalDest = dest ?: AirportDirectory.findByCode("DEL")!!

        val dates = extractDates(chunkText, nowMillis)
        val depDate = dates.firstOrNull() ?: fallbackDepDate ?: currentDateInZone(finalOrigin.timeZoneId, nowMillis)
        val arrDate = dates.getOrNull(1) ?: depDate
        if (dates.isNotEmpty()) {
            detected.add("Date")
        } else if (fallbackDepDate != null) {
            detected.add("Date (from itinerary)")
        } else {
            warnings.add("Flight date not found — defaulted to today")
        }

        val times = extractTimes(chunkText)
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
        var guard = 0
        while (arrMillis <= depMillis && guard < 2) {
            arrMillis += 24L * 3_600_000L
            guard++
        }

        val terminals = extractTerminals(chunkText)
        val depTerm = terminals.getOrNull(0).orEmpty()
        val arrTerm = terminals.getOrNull(1).orEmpty()
        if (depTerm.isNotBlank() || arrTerm.isNotBlank()) detected.add("Terminal")

        val gates = extractGates(chunkText)
        val depGate = gates.getOrNull(0).orEmpty()
        val arrGate = gates.getOrNull(1).orEmpty()
        if (depGate.isNotBlank() || arrGate.isNotBlank()) detected.add("Gate")

        val seat = extractSeat(chunkText)
        if (seat.isNotBlank()) detected.add("Seat $seat")

        val pnr = extractPnr(chunkText).ifBlank { fallbackPnr }
        if (pnr.isNotBlank()) detected.add("PNR $pnr")

        val belt = extractBaggage(chunkText)
        if (belt.isNotBlank()) detected.add("Belt $belt")

        // In multi-leg PDFs, skip stray flight-number mentions with neither route nor times
        if (origin == null && dest == null && times.isEmpty()) {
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

        for (match in candidateRegex.findAll(upper)) {
            val code = match.groupValues[1]
            val num = match.groupValues[2]
            if (code in AirportDirectory.airlines) {
                return "$code $num"
            }
        }
        val labelledRegex = Regex("""FLIGHT(?:\s+NO\.?|\s+NUMBER)?[ \t:#\-]+([A-Z]{2})[\s\-]?(\d{2,4})\b""")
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

        val routeRegex = Regex("""\b([A-Z]{3})\s*(?:->|→|–|—|-|TO)\s*([A-Z]{3})\b""")
        for (m in routeRegex.findAll(upper)) {
            val a = AirportDirectory.findByCode(m.groupValues[1])
            val b = AirportDirectory.findByCode(m.groupValues[2])
            if (a != null && b != null && a.code != b.code) {
                return a to b
            }
        }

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

            val after = text.substring(m.range.last + 1, (m.range.last + 6).coerceAtMost(text.length)).lowercase(Locale.US)
            if (after.startsWith(" hr") || after.startsWith("hr")) continue

            results.add(ParsedClock(hour, minute))
        }
        return results.take(2)
    }

    private fun extractTerminals(text: String): List<String> {
        val results = mutableListOf<String>()
        val termRegex = Regex("""\b(?:TERMINAL|TERM)[ \t:#\-]*([A-Z0-9]{1,2})\b|\bT([1-5][A-D]?)\b""", RegexOption.IGNORE_CASE)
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
        val gateRegex = Regex("""\bGATE[ \t:#\-]*([A-Z]?\d{1,3}[A-Z]?)\b""", RegexOption.IGNORE_CASE)
        for (m in gateRegex.findAll(text)) {
            results.add(m.groupValues[1].uppercase(Locale.US))
        }
        return results.take(2)
    }

    private fun extractSeat(text: String): String {
        val regex = Regex("""\bSEAT(?:\s+NO\.?)?[ \t:#\-]*(\d{1,2}[A-K])\b""", RegexOption.IGNORE_CASE)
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
        val regex = Regex("""\b(?:BELT|CAROUSEL)[ \t:#\-]*([A-Z0-9]{1,4})\b""", RegexOption.IGNORE_CASE)
        return regex.find(text)?.groupValues?.get(1)?.uppercase(Locale.US).orEmpty()
    }

    private fun inferYear(monthZero: Int, day: Int, currentYear: Int, nowMillis: Long): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(currentYear, monthZero, day)
        }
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
