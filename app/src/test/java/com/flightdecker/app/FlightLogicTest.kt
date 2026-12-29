package com.flightdecker.app

import com.flightdecker.app.data.AirportDirectory
import com.flightdecker.app.data.Flight
import com.flightdecker.app.data.FlightStatus
import com.flightdecker.app.network.FlightLookupResult
import com.flightdecker.app.network.FlightStatusClient
import com.flightdecker.app.util.FlightTimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FlightLogicTest {

    @Test
    fun airlineAndFlightFormatting_resolvesIndiGoAndAirIndia() {
        assertEquals("6E 2041", AirportDirectory.formatFlightNumber("6e2041"))
        assertEquals("IndiGo", AirportDirectory.resolveAirlineName("6e 2041"))
        assertEquals("Air India", AirportDirectory.resolveAirlineName("AI101"))
        assertEquals("Emirates", AirportDirectory.resolveAirlineName("EK 541"))
    }

    @Test
    fun airportSearch_findsIndianAndGlobalHubs() {
        val amd = AirportDirectory.findByCode("amd")
        assertNotNull(amd)
        assertEquals("Ahmedabad", amd!!.city)
        assertEquals("Asia/Kolkata", amd.timeZoneId)

        val dxbResults = AirportDirectory.search("dubai")
        assertTrue(dxbResults.any { it.code == "DXB" })
    }

    @Test
    fun flightDurationAndProgress_computeAccurately() {
        val dep = FlightTimeUtils.combineDateAndTimeInZone(2026, 11, 29, 22, 0, "Asia/Kolkata")
        val arr = dep + 10 * 3_600_000L // 10 hours later
        val flight = Flight(
            flightNumber = "AI 101",
            airlineName = "Air India",
            originCode = "DEL",
            originCity = "New Delhi",
            originTimeZone = "Asia/Kolkata",
            departureTimeMillis = dep,
            destCode = "LHR",
            destCity = "London",
            destTimeZone = "Europe/London",
            arrivalTimeMillis = arr,
            status = FlightStatus.ON_TIME
        )
        assertEquals(600L, flight.durationMinutes)
        assertEquals(1, flight.dayOffset) // arrives next calendar day in London
        assertEquals(0f, flight.progress(dep - 3_600_000L), 0.001f)
        assertEquals(0.5f, flight.progress(dep + 5 * 3_600_000L), 0.001f)
        assertEquals(1f, flight.progress(arr + 10_000L), 0.001f)
        assertEquals(FlightStatus.IN_FLIGHT, flight.effectiveStatus(dep + 2 * 3_600_000L))
    }

    @Test
    fun parseAirLabsJson_extractsRouteGateAndDelay() {
        val sampleJson = """
            {
              "response": {
                "flight_iata": "6E2041",
                "airline_name": "IndiGo",
                "dep_iata": "AMD",
                "arr_iata": "DEL",
                "dep_time_ts": 1798580000,
                "arr_time_ts": 1798586000,
                "dep_terminal": "1",
                "dep_gate": "6A",
                "arr_terminal": "2",
                "arr_baggage": "Belt 4",
                "dep_delayed": 20,
                "status": "scheduled"
              }
            }
        """.trimIndent()
        val parsed = FlightStatusClient.parseAirLabsJson(sampleJson, "6E2041")
        assertTrue(parsed is FlightLookupResult.Success)
        val flight = (parsed as FlightLookupResult.Success).flight
        assertEquals("6E 2041", flight.flightNumber)
        assertEquals("AMD", flight.originCode)
        assertEquals("DEL", flight.destCode)
        assertEquals("6A", flight.gateDep)
        assertEquals("Belt 4", flight.baggageBelt)
        assertEquals(20, flight.departureDelayMinutes)
        assertEquals(FlightStatus.DELAYED, flight.status)
    }

    @Test
    fun parseAviationstackJson_extractsFlightAndSchedule() {
        val sampleJson = """
            {
              "data": [
                {
                  "flight_status": "active",
                  "airline": { "name": "Emirates" },
                  "flight": { "iata": "EK541" },
                  "departure": {
                    "iata": "BOM",
                    "timezone": "Asia/Kolkata",
                    "terminal": "2",
                    "gate": "44",
                    "delay": 15,
                    "scheduled": "2026-12-30T16:15:00+05:30"
                  },
                  "arrival": {
                    "iata": "DXB",
                    "timezone": "Asia/Dubai",
                    "terminal": "3",
                    "baggage": "7",
                    "scheduled": "2026-12-30T18:10:00+04:00"
                  }
                }
              ]
            }
        """.trimIndent()
        val parsed = FlightStatusClient.parseAviationstackJson(sampleJson, "EK541")
        assertTrue(parsed is FlightLookupResult.Success)
        val flight = (parsed as FlightLookupResult.Success).flight
        assertEquals("EK 541", flight.flightNumber)
        assertEquals("Emirates", flight.airlineName)
        assertEquals("BOM", flight.originCode)
        assertEquals("DXB", flight.destCode)
        assertEquals(FlightStatus.IN_FLIGHT, flight.status)
        assertEquals("44", flight.gateDep)
        assertEquals("7", flight.baggageBelt)
    }
}
