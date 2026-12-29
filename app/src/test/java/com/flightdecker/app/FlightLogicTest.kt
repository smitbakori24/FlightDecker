package com.flightdecker.app

import com.flightdecker.app.data.AirportDirectory
import com.flightdecker.app.data.Flight
import com.flightdecker.app.data.FlightStatus
import com.flightdecker.app.network.FlightLookupResult
import com.flightdecker.app.network.FlightStatusClient
import com.flightdecker.app.util.FlightTimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

    @Test
    fun ai919WidgetShareText_formatsExactTimesAndTerminals() {
        val ai919 = FlightStatusClient.buildPreviewFlight("AI 919")
        assertNotNull(ai919)
        assertEquals(215L, ai919!!.durationMinutes) // 3h 35m (15:50 IST -> 17:55 GST)
        assertEquals("3h 35m", FlightTimeUtils.formatDurationMinutes(ai919.durationMinutes))

        val shared = com.flightdecker.app.widget.FlightWidgetHelper.formatShareText(ai919, use24h = false)
        assertTrue(shared.contains("Air India AI 919"))
        assertTrue(shared.contains("BOM"))
        assertTrue(shared.contains("DXB"))
        assertTrue(shared.contains("Term 2"))
        assertTrue(shared.contains("Term 1"))
        assertTrue(shared.contains("3:50 PM"))
        assertTrue(shared.contains("5:55 PM"))
    }

    @Test
    fun ticketParser_parsesAirIndiaAi919PdfText() {
        val sampleTicket = """
            Air India E-Ticket Receipt
            PNR: A9K4TZ
            Flight: AI 919
            Route: BOM -> DXB
            Date: 30 Dec 2026
            Departure: 3:50 PM  Terminal 2  Gate 44
            Arrival: 5:55 PM  Terminal 1
            Seat: 18A
        """.trimIndent()
        val parsed = com.flightdecker.app.util.FlightTicketParser.parse(sampleTicket, "Ticket PDF")
        assertNotNull(parsed)
        val flight = parsed!!.flight
        assertEquals("AI 919", flight.flightNumber)
        assertEquals("Air India", flight.airlineName)
        assertEquals("BOM", flight.originCode)
        assertEquals("DXB", flight.destCode)
        assertEquals("2", flight.terminalDep)
        assertEquals("1", flight.terminalArr)
        assertEquals("44", flight.gateDep)
        assertEquals("18A", flight.seat)
        assertEquals("A9K4TZ", flight.pnr)
        assertEquals(215L, flight.durationMinutes) // 3h 35m exact across IST -> GST!
    }

    @Test
    fun ticketParser_parsesIndiGoMakeMyTripAndHandlesOvernight() {
        val sampleTicket = """
            MakeMyTrip Flight Confirmation
            Booking ID: MMT82XQ
            IndiGo 6E-2041
            Ahmedabad (AMD) to New Delhi (DEL)
            31 Dec 2026
            23:30  T1
            01:10  T2  Seat 12F
        """.trimIndent()
        val parsed = com.flightdecker.app.util.FlightTicketParser.parse(sampleTicket, "Ticket PDF")
        assertNotNull(parsed)
        val flight = parsed!!.flight
        assertEquals("6E 2041", flight.flightNumber)
        assertEquals("IndiGo", flight.airlineName)
        assertEquals("AMD", flight.originCode)
        assertEquals("DEL", flight.destCode)
        assertEquals(100L, flight.durationMinutes) // 1h 40m overnight!
        assertEquals(1, flight.dayOffset)
        assertEquals("12F", flight.seat)
        assertEquals("MMT82XQ", flight.pnr)
    }

    @Test
    fun ticketParser_rejectsUnrelatedNonFlightPdf() {
        val unrelated = "Monthly electricity bill for apartment 402. Total amount due Rs 2,450 by 15 Jan 2027."
        val parsed = com.flightdecker.app.util.FlightTicketParser.parse(unrelated, "Ticket PDF")
        assertNull(parsed)
    }

    @Test
    fun dateFiltering_matchesOnlySelectedDateAndShiftsPreview() {
        val ai919Dec30 = FlightStatusClient.buildPreviewFlight("AI 919", targetIsoDate = "2026-12-30")
        assertNotNull(ai919Dec30)
        assertTrue(ai919Dec30!!.isOnDate("2026-12-30"))
        org.junit.Assert.assertFalse(ai919Dec30.isOnDate("2026-12-29"))
        org.junit.Assert.assertFalse(ai919Dec30.isOnDate("2026-12-31"))
        assertEquals("2026-12-30", ai919Dec30.departureIsoDate())

        val ai919Dec31 = FlightStatusClient.buildPreviewFlight("AI 919", targetIsoDate = "2026-12-31")
        assertNotNull(ai919Dec31)
        assertTrue(ai919Dec31!!.isOnDate("2026-12-31"))
        org.junit.Assert.assertFalse(ai919Dec31.isOnDate("2026-12-30"))
        assertEquals(215L, ai919Dec31.durationMinutes) // 3h 35m preserved across dates!

        assertEquals("2026-12-31", FlightTimeUtils.addDaysToIsoDate("2026-12-30", 1))
        assertEquals("2026-12-29", FlightTimeUtils.addDaysToIsoDate("2026-12-30", -1))
    }
}
