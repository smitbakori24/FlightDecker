package com.flightdecker.app.network

import com.flightdecker.app.data.AirportDirectory
import com.flightdecker.app.data.Flight
import com.flightdecker.app.data.FlightApiProvider
import com.flightdecker.app.data.FlightStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

sealed class FlightLookupResult {
    data class Success(val flight: Flight, val isPreview: Boolean = false) : FlightLookupResult()
    data class MissingApiKey(val provider: FlightApiProvider) : FlightLookupResult()
    data class NotFound(val query: String) : FlightLookupResult()
    data class Error(val message: String) : FlightLookupResult()
}

object FlightStatusClient {

    suspend fun lookupFlight(
        flightNumberRaw: String,
        provider: FlightApiProvider,
        apiKey: String,
        targetIsoDate: String? = null
    ): FlightLookupResult = withContext(Dispatchers.IO) {
        val cleaned = flightNumberRaw.trim().uppercase().replace(" ", "")
        if (cleaned.length < 3) {
            return@withContext FlightLookupResult.Error("Enter a valid flight number like 6E 2041 or AI 919.")
        }
        val key = apiKey.trim()
        if (key.isEmpty()) {
            return@withContext FlightLookupResult.MissingApiKey(provider)
        }

        val encodedFlight = URLEncoder.encode(cleaned, "UTF-8")
        val encodedKey = URLEncoder.encode(key, "UTF-8")
        val dateParam = targetIsoDate?.takeIf { it.isNotBlank() }?.let {
            "&flight_date=${URLEncoder.encode(it, "UTF-8")}"
        }.orEmpty()
        val urlString = when (provider) {
            FlightApiProvider.AIRLABS ->
                "https://airlabs.co/api/v9/flight?api_key=$encodedKey&flight_iata=$encodedFlight"
            FlightApiProvider.AVIATIONSTACK ->
                "http://api.aviationstack.com/v1/flights?access_key=$encodedKey&flight_iata=$encodedFlight&limit=1$dateParam"
        }

        var connection: HttpURLConnection? = null
        try {
            connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 12_000
                setRequestProperty("Accept", "application/json")
            }

            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

            if (code !in 200..299) {
                return@withContext FlightLookupResult.Error("API returned HTTP $code. Check your API key in Settings.")
            }

            val parsed = when (provider) {
                FlightApiProvider.AIRLABS -> parseAirLabsJson(body, cleaned)
                FlightApiProvider.AVIATIONSTACK -> parseAviationstackJson(body, cleaned)
            }
            if (parsed is FlightLookupResult.Success && !targetIsoDate.isNullOrBlank()) {
                if (!parsed.flight.isOnDate(targetIsoDate)) {
                    return@withContext FlightLookupResult.NotFound(
                        "${AirportDirectory.formatFlightNumber(cleaned)} on ${com.flightdecker.app.util.FlightTimeUtils.formatIsoDateShort(targetIsoDate)}"
                    )
                }
            }
            parsed ?: FlightLookupResult.NotFound(
                if (!targetIsoDate.isNullOrBlank()) {
                    "${AirportDirectory.formatFlightNumber(cleaned)} on ${com.flightdecker.app.util.FlightTimeUtils.formatIsoDateShort(targetIsoDate)}"
                } else {
                    AirportDirectory.formatFlightNumber(cleaned)
                }
            )
        } catch (e: Exception) {
            FlightLookupResult.Error(e.message ?: "Network error while fetching live flight status.")
        } finally {
            connection?.disconnect()
        }
    }

    fun parseAirLabsJson(jsonBody: String, fallbackFlightNumber: String): FlightLookupResult? {
        val root = JSONObject(jsonBody)
        if (root.has("error")) {
            val errObj = root.optJSONObject("error")
            val msg = errObj?.optString("message")?.ifBlank { null }
                ?: root.optString("error").ifBlank { "AirLabs API error." }
            return FlightLookupResult.Error(msg)
        }
        val resp = root.optJSONObject("response") ?: return null
        if (resp.length() == 0) return null

        val iata = resp.optString("flight_iata").ifBlank { fallbackFlightNumber }
        val formattedNumber = AirportDirectory.formatFlightNumber(iata)
        val airlineName = resp.optString("airline_name").ifBlank {
            AirportDirectory.resolveAirlineName(formattedNumber).ifBlank { "Airline" }
        }

        val depIata = resp.optString("dep_iata").uppercase()
        val arrIata = resp.optString("arr_iata").uppercase()
        if (depIata.isBlank() || arrIata.isBlank()) return null

        val depAirport = AirportDirectory.findByCode(depIata)
        val arrAirport = AirportDirectory.findByCode(arrIata)
        val depTz = depAirport?.timeZoneId ?: "UTC"
        val arrTz = arrAirport?.timeZoneId ?: "UTC"

        val now = System.currentTimeMillis()
        val depMillis = resp.optLong("dep_time_ts", 0L).takeIf { it > 0L }?.times(1000L)
            ?: parseIsoTime(resp.optString("dep_time_utc"), "UTC")
            ?: parseIsoTime(resp.optString("dep_time"), depTz)
            ?: (now + 2 * 3_600_000L)

        val arrMillis = resp.optLong("arr_time_ts", 0L).takeIf { it > 0L }?.times(1000L)
            ?: parseIsoTime(resp.optString("arr_time_utc"), "UTC")
            ?: parseIsoTime(resp.optString("arr_time"), arrTz)
            ?: (depMillis + resp.optLong("duration", 120L).coerceAtLeast(30L) * 60_000L)

        val status = mapStatus(resp.optString("status"))
        val depDelay = resp.optInt("dep_delayed", 0).coerceAtLeast(0)
        val arrDelay = resp.optInt("arr_delayed", depDelay).coerceAtLeast(0)

        return FlightLookupResult.Success(
            Flight(
                flightNumber = formattedNumber,
                airlineName = airlineName,
                originCode = depIata,
                originCity = resp.optString("dep_city").ifBlank { depAirport?.city ?: depIata },
                originTimeZone = depTz,
                departureTimeMillis = depMillis,
                departureDelayMinutes = depDelay,
                destCode = arrIata,
                destCity = resp.optString("arr_city").ifBlank { arrAirport?.city ?: arrIata },
                destTimeZone = arrTz,
                arrivalTimeMillis = arrMillis,
                arrivalDelayMinutes = arrDelay,
                terminalDep = resp.optString("dep_terminal").nullIfBlank() ?: "",
                gateDep = resp.optString("dep_gate").nullIfBlank() ?: "",
                terminalArr = resp.optString("arr_terminal").nullIfBlank() ?: "",
                gateArr = resp.optString("arr_gate").nullIfBlank() ?: "",
                baggageBelt = resp.optString("arr_baggage").nullIfBlank() ?: "",
                status = if (depDelay >= 15 && status == FlightStatus.SCHEDULED) FlightStatus.DELAYED else status
            )
        )
    }

    fun parseAviationstackJson(jsonBody: String, fallbackFlightNumber: String): FlightLookupResult? {
        val root = JSONObject(jsonBody)
        if (root.has("error")) {
            val errObj = root.optJSONObject("error")
            val msg = errObj?.optString("message")?.ifBlank { null } ?: "Aviationstack API error."
            return FlightLookupResult.Error(msg)
        }
        val data = root.optJSONArray("data") ?: return null
        if (data.length() == 0) return null
        val item = data.optJSONObject(0) ?: return null

        val flightObj = item.optJSONObject("flight")
        val airlineObj = item.optJSONObject("airline")
        val depObj = item.optJSONObject("departure") ?: return null
        val arrObj = item.optJSONObject("arrival") ?: return null

        val rawIata = flightObj?.optString("iata").orEmpty().ifBlank { fallbackFlightNumber }
        val formattedNumber = AirportDirectory.formatFlightNumber(rawIata)
        val airlineName = airlineObj?.optString("name").orEmpty().ifBlank {
            AirportDirectory.resolveAirlineName(formattedNumber).ifBlank { "Airline" }
        }

        val depIata = depObj.optString("iata").uppercase()
        val arrIata = arrObj.optString("iata").uppercase()
        if (depIata.isBlank() || arrIata.isBlank()) return null

        val depAirport = AirportDirectory.findByCode(depIata)
        val arrAirport = AirportDirectory.findByCode(arrIata)
        val depTz = depObj.optString("timezone").nullIfBlank() ?: depAirport?.timeZoneId ?: "UTC"
        val arrTz = arrObj.optString("timezone").nullIfBlank() ?: arrAirport?.timeZoneId ?: "UTC"

        val now = System.currentTimeMillis()
        val depMillis = parseIsoTime(depObj.optString("scheduled"), depTz) ?: (now + 2 * 3_600_000L)
        val arrMillis = parseIsoTime(arrObj.optString("scheduled"), arrTz) ?: (depMillis + 2 * 3_600_000L)

        val depDelay = depObj.optInt("delay", 0).coerceAtLeast(0)
        val arrDelay = arrObj.optInt("delay", depDelay).coerceAtLeast(0)
        val status = mapStatus(item.optString("flight_status"))

        return FlightLookupResult.Success(
            Flight(
                flightNumber = formattedNumber,
                airlineName = airlineName,
                originCode = depIata,
                originCity = depAirport?.city ?: depObj.optString("airport").nullIfBlank() ?: depIata,
                originTimeZone = depTz,
                departureTimeMillis = depMillis,
                departureDelayMinutes = depDelay,
                destCode = arrIata,
                destCity = arrAirport?.city ?: arrObj.optString("airport").nullIfBlank() ?: arrIata,
                destTimeZone = arrTz,
                arrivalTimeMillis = arrMillis,
                arrivalDelayMinutes = arrDelay,
                terminalDep = depObj.optString("terminal").nullIfBlank() ?: "",
                gateDep = depObj.optString("gate").nullIfBlank() ?: "",
                terminalArr = arrObj.optString("terminal").nullIfBlank() ?: "",
                gateArr = arrObj.optString("gate").nullIfBlank() ?: "",
                baggageBelt = arrObj.optString("baggage").nullIfBlank() ?: "",
                status = if (depDelay >= 15 && status == FlightStatus.SCHEDULED) FlightStatus.DELAYED else status
            )
        )
    }

    fun buildPreviewFlight(query: String, targetIsoDate: String? = null): Flight? {
        val cleaned = AirportDirectory.formatFlightNumber(query)
        val now = System.currentTimeMillis()
        val h = 3_600_000L
        val m = 60_000L
        val base = when (cleaned.replace(" ", "")) {
            "AI919" -> Flight(
                flightNumber = "AI 919",
                airlineName = "Air India",
                originCode = "BOM", originCity = "Mumbai", originTimeZone = "Asia/Kolkata",
                departureTimeMillis = com.flightdecker.app.util.FlightTimeUtils.combineDateAndTimeInZone(2026, 11, 30, 15, 50, "Asia/Kolkata"),
                destCode = "DXB", destCity = "Dubai", destTimeZone = "Asia/Dubai",
                arrivalTimeMillis = com.flightdecker.app.util.FlightTimeUtils.combineDateAndTimeInZone(2026, 11, 30, 17, 55, "Asia/Dubai"),
                terminalDep = "2", gateDep = "", terminalArr = "1", gateArr = "",
                status = FlightStatus.SCHEDULED
            )
            "6E2041" -> Flight(
                flightNumber = "6E 2041",
                airlineName = "IndiGo",
                originCode = "AMD", originCity = "Ahmedabad", originTimeZone = "Asia/Kolkata",
                departureTimeMillis = now + 5 * h,
                destCode = "DEL", destCity = "New Delhi", destTimeZone = "Asia/Kolkata",
                arrivalTimeMillis = now + 6 * h + 40 * m,
                terminalDep = "T1", gateDep = "6", terminalArr = "T2", gateArr = "24B",
                baggageBelt = "Belt 4", status = FlightStatus.ON_TIME
            )
            "AI101" -> Flight(
                flightNumber = "AI 101",
                airlineName = "Air India",
                originCode = "DEL", originCity = "New Delhi", originTimeZone = "Asia/Kolkata",
                departureTimeMillis = now + 10 * h,
                destCode = "LHR", destCity = "London", destTimeZone = "Europe/London",
                arrivalTimeMillis = now + 19 * h + 30 * m,
                terminalDep = "T3", gateDep = "12A", terminalArr = "T2",
                baggageBelt = "Belt 9", status = FlightStatus.SCHEDULED
            )
            "EK541" -> Flight(
                flightNumber = "EK 541",
                airlineName = "Emirates",
                originCode = "BOM", originCity = "Mumbai", originTimeZone = "Asia/Kolkata",
                departureTimeMillis = now + 7 * h, departureDelayMinutes = 20,
                destCode = "DXB", destCity = "Dubai", destTimeZone = "Asia/Dubai",
                arrivalTimeMillis = now + 10 * h + 15 * m, arrivalDelayMinutes = 20,
                terminalDep = "T2", gateDep = "44", terminalArr = "T3", gateArr = "B18",
                baggageBelt = "Belt 7", status = FlightStatus.DELAYED
            )
            "SQ423" -> Flight(
                flightNumber = "SQ 423",
                airlineName = "Singapore Airlines",
                originCode = "BOM", originCity = "Mumbai", originTimeZone = "Asia/Kolkata",
                departureTimeMillis = now + 14 * h,
                destCode = "SIN", destCity = "Singapore", destTimeZone = "Asia/Singapore",
                arrivalTimeMillis = now + 19 * h + 35 * m,
                terminalDep = "T2", gateDep = "62", terminalArr = "T3", gateArr = "A11",
                baggageBelt = "Belt 32", status = FlightStatus.ON_TIME
            )
            else -> null
        } ?: return null

        if (targetIsoDate.isNullOrBlank()) return base
        val parts = targetIsoDate.split("-")
        if (parts.size != 3) return base
        val y = parts[0].toIntOrNull() ?: return base
        val mo = (parts[1].toIntOrNull() ?: return base) - 1
        val d = parts[2].toIntOrNull() ?: return base

        val oldCal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone(base.originTimeZone)).apply {
            timeInMillis = base.departureTimeMillis
        }
        val duration = base.arrivalTimeMillis - base.departureTimeMillis
        val newDep = com.flightdecker.app.util.FlightTimeUtils.combineDateAndTimeInZone(
            y, mo, d,
            oldCal.get(java.util.Calendar.HOUR_OF_DAY),
            oldCal.get(java.util.Calendar.MINUTE),
            base.originTimeZone
        )
        return base.copy(
            departureTimeMillis = newDep,
            arrivalTimeMillis = newDep + duration
        )
    }

    private fun mapStatus(raw: String?): FlightStatus = when (raw?.trim()?.lowercase()) {
        "active", "en-route", "in_flight", "airborne" -> FlightStatus.IN_FLIGHT
        "landed", "arrived" -> FlightStatus.LANDED
        "cancelled", "canceled" -> FlightStatus.CANCELLED
        "delayed" -> FlightStatus.DELAYED
        "boarding" -> FlightStatus.BOARDING
        "scheduled" -> FlightStatus.SCHEDULED
        else -> FlightStatus.ON_TIME
    }

    private fun parseIsoTime(raw: String?, defaultZoneId: String): Long? {
        if (raw.isNullOrBlank() || raw == "null") return null
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm"
        )
        for (pattern in patterns) {
            try {
                val fmt = SimpleDateFormat(pattern, Locale.US).apply {
                    isLenient = false
                    timeZone = if (pattern.contains("'Z'")) {
                        TimeZone.getTimeZone("UTC")
                    } else {
                        TimeZone.getTimeZone(defaultZoneId)
                    }
                }
                val parsed = fmt.parse(raw.trim())
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return null
    }

    private fun String?.nullIfBlank(): String? =
        this?.trim()?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
}
