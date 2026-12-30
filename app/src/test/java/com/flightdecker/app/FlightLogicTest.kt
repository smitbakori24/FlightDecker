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

    @Test
    fun ticketParser_parsesConnectingFlightsWithExactLayover() {
        val connectingPdf = """
            MakeMyTrip Flight Ticket
            PNR: CX79PL
            IndiGo 6E 2041
            AMD -> DEL
            30 Dec 2026
            09:00 T1
            10:45 T2 Seat 12A

            Air India AI 995
            DEL -> DXB
            30 Dec 2026
            13:00 T3
            15:30 T1 Seat 22F
        """.trimIndent()

        val result = com.flightdecker.app.util.FlightTicketParser.parseAll(connectingPdf, "Ticket PDF")
        assertNotNull(result)
        assertEquals(com.flightdecker.app.util.TripType.CONNECTING, result!!.tripType)
        assertEquals(2, result.segments.size)

        val leg1 = result.segments[0]
        val leg2 = result.segments[1]
        assertEquals("6E 2041", leg1.flight.flightNumber)
        assertEquals("AMD", leg1.flight.originCode)
        assertEquals("DEL", leg1.flight.destCode)
        assertEquals("CX79PL", leg1.flight.pnr)

        assertEquals("AI 995", leg2.flight.flightNumber)
        assertEquals("DEL", leg2.flight.originCode)
        assertEquals("DXB", leg2.flight.destCode)
        assertEquals("CX79PL", leg2.flight.pnr) // inherited shared PNR
        assertEquals(135L, leg2.layoverMinutesBefore) // 2h 15m layover at DEL
        assertEquals("DEL", leg2.layoverAirportCode)
    }

    @Test
    fun ticketParser_parsesRoundTripWithOutboundAndReturn() {
        val roundTripPdf = """
            Air India Round Trip E-Ticket
            Booking Ref: RT54KM

            Outbound
            Air India AI 919
            BOM -> DXB
            30 Dec 2026
            15:50 Terminal 2
            17:55 Terminal 1

            Return
            Air India AI 920
            DXB -> BOM
            5 Jan 2027
            19:30 Terminal 1
            00:15 Terminal 2
        """.trimIndent()

        val result = com.flightdecker.app.util.FlightTicketParser.parseAll(roundTripPdf, "Ticket PDF")
        assertNotNull(result)
        assertEquals(com.flightdecker.app.util.TripType.ROUND_TRIP, result!!.tripType)
        assertEquals(2, result.segments.size)

        assertEquals("Outbound", result.segments[0].roleLabel)
        assertEquals("AI 919", result.segments[0].flight.flightNumber)
        assertEquals("BOM", result.segments[0].flight.originCode)
        assertEquals("DXB", result.segments[0].flight.destCode)
        assertEquals("RT54KM", result.segments[0].flight.pnr)

        assertEquals("Return", result.segments[1].roleLabel)
        assertEquals("AI 920", result.segments[1].flight.flightNumber)
        assertEquals("DXB", result.segments[1].flight.originCode)
        assertEquals("BOM", result.segments[1].flight.destCode)
        assertEquals("RT54KM", result.segments[1].flight.pnr)
        assertEquals(1, result.segments[1].flight.dayOffset) // overnight return!
    }

    @Test
    fun ticketParser_deduplicatesNearbyDuplicateFlightNumberMentions() {
        val singleWithOperatingCarrier = """
            Air India AI 919 (Operating Carrier: AI 919)
            BOM -> DXB
            30 Dec 2026
            15:50 Terminal 2
            17:55 Terminal 1
        """.trimIndent()

        val result = com.flightdecker.app.util.FlightTicketParser.parseAll(singleWithOperatingCarrier, "Ticket PDF")
        assertNotNull(result)
        assertEquals(com.flightdecker.app.util.TripType.ONE_WAY, result!!.tripType)
        assertEquals(1, result.segments.size)
    }

    @Test
    fun ticketParser_parsesFourLegConnectingRoundTrip() {
        val pdf = """
            Booking Ref: QWER12
            6E 101
            AMD -> DEL
            30 Dec 2026
            08:00 09:40

            AI 995
            DEL -> DXB
            30 Dec 2026
            12:00 14:30

            AI 996
            DXB -> DEL
            6 Jan 2027
            16:00 20:50

            6E 102
            DEL -> AMD
            6 Jan 2027
            23:00 00:40
        """.trimIndent()

        val result = com.flightdecker.app.util.FlightTicketParser.parseAll(pdf, "Ticket PDF")
        assertNotNull(result)
        assertEquals(com.flightdecker.app.util.TripType.ROUND_TRIP, result!!.tripType)
        assertEquals(4, result.segments.size)
        assertEquals("Outbound 1/2", result.segments[0].roleLabel)
        assertEquals("Outbound 2/2", result.segments[1].roleLabel)
        assertEquals(140L, result.segments[1].layoverMinutesBefore) // 2h 20m at DEL
        assertEquals("Return 1/2", result.segments[2].roleLabel)
        assertEquals("Return 2/2", result.segments[3].roleLabel)
        assertEquals(130L, result.segments[3].layoverMinutesBefore) // 2h 10m at DEL
    }

    @Test
    fun ticketParser_parsesAnonymizedSabreAirIndiaRoundTripReceipt() {
        val pdfText = """
            eTicket Receipt
            RESERVATION CODE ABC123
            ISSUE DATE 25 Nov 26
            ISSUING AGENT LOCATION AHMEDABAD, IN

            Itinerary Details
            TRAVEL DATE AIRLINE DEPARTURE ARRIVAL OTHER NOTES
            23 Jan 27 AIR INDIA LTD. MUMBAI, INDIA DUBAI, UNITED ARAB EMI Airline Reservation Code 5XYZ99
            AI 919 Cabin ECONOMY / V
            Operated by: Time Time Seat Number CHECK-IN REQUIRED
            AIR INDIA LTD. 15:50 17:55 Baggage Allowance 25K
            Terminal Terminal Booking Status CONFIRMED
            TERMINAL 2 DOM AND INTL TERMINAL 1 Not Valid Before 23 JAN 27
            Not Valid After 23 JAN 27
            Est. emission 121.14 KG CO2
            This is not a boarding pass

            Departure: 28 Jan 27 AIR INDIA LTD. DUBAI, UNITED ARAB EMI MUMBAI, INDIA Airline Reservation Code 5XYZ99
            Arrival: 29 Jan 27 AI 984 Cabin ECONOMY / W
            Operated by: Time Time Seat Number CHECK-IN REQUIRED
            AIR INDIA LTD. 23:40 04:30 Baggage Allowance 25K
            Terminal Terminal Booking Status CONFIRMED
            TERMINAL 1 TERMINAL 2 DOM AND INTL Not Valid Before 28 JAN 27
            Not Valid After 28 JAN 27
            This is not a boarding pass

            AI AIR INDIA LTD. Contact (MUMBAI, INDIA) — 00000000
            Payment/Fare Details
            Fare Calculation Line BOM AI DXB Q1.03 128.85AI BOM Q2.66
            DATA PROTECTION NOTICE
        """.trimIndent()

        val result = com.flightdecker.app.util.FlightTicketParser.parseAll(pdfText, "Ticket PDF")
        assertNotNull(result)
        assertEquals(com.flightdecker.app.util.TripType.ROUND_TRIP, result!!.tripType)
        assertEquals(2, result.segments.size)

        val out = result.segments[0]
        assertEquals("Outbound", out.roleLabel)
        assertEquals("AI 919", out.flight.flightNumber)
        assertEquals("Air India", out.flight.airlineName)
        assertEquals("BOM", out.flight.originCode)
        assertEquals("DXB", out.flight.destCode)
        assertEquals("2027-01-23", out.flight.departureIsoDate())
        assertEquals("15:50", FlightTimeUtils.formatClock(out.flight.departureTimeMillis, "Asia/Kolkata"))
        assertEquals("17:55", FlightTimeUtils.formatClock(out.flight.arrivalTimeMillis, "Asia/Dubai"))
        assertEquals(215L, out.flight.durationMinutes) // 3h 35m exact!
        assertEquals("2", out.flight.terminalDep)
        assertEquals("1", out.flight.terminalArr)
        assertEquals("5XYZ99", out.flight.pnr)
        assertEquals("ABC123", out.flight.agencyRef)
        assertEquals("25K", out.flight.baggageAllowance)
        assertEquals("Economy · V", out.flight.cabinClass)
        assertEquals("CONFIRMED", out.flight.bookingStatus)

        val ret = result.segments[1]
        assertEquals("Return", ret.roleLabel)
        assertEquals("AI 984", ret.flight.flightNumber)
        assertEquals("DXB", ret.flight.originCode)
        assertEquals("BOM", ret.flight.destCode)
        assertEquals("2027-01-28", ret.flight.departureIsoDate())
        assertEquals("23:40", FlightTimeUtils.formatClock(ret.flight.departureTimeMillis, "Asia/Dubai"))
        assertEquals("04:30", FlightTimeUtils.formatClock(ret.flight.arrivalTimeMillis, "Asia/Kolkata"))
        assertEquals(200L, ret.flight.durationMinutes) // 3h 20m exact (23:40 GST -> 04:30+1 IST)!
        assertEquals(1, ret.flight.dayOffset)
        assertEquals("1", ret.flight.terminalDep)
        assertEquals("2", ret.flight.terminalArr)
        assertEquals("5XYZ99", ret.flight.pnr)
        assertEquals("ABC123", ret.flight.agencyRef)
        assertEquals("25K", ret.flight.baggageAllowance)
        assertEquals("Economy · W", ret.flight.cabinClass)
        assertEquals("CONFIRMED", ret.flight.bookingStatus)
    }

    @Test
    fun ticketParser_extractsTicketNumberAndPassengerName() {
        val text = """
            eTicket Receipt
            Prepared For
            DOE / ALEX MR
            RESERVATION CODE ZX91PL
            TICKET NUMBER 0981234567890
            Itinerary Details
            23 Jan 27 AIR INDIA AI 919 BOM -> DXB 15:50 17:55
            Airline Reservation Code 7QWRT2
            Cabin ECONOMY / V
            Baggage Allowance 25K
            Booking Status CONFIRMED
        """.trimIndent()
        val parsed = com.flightdecker.app.util.FlightTicketParser.parse(text, "Ticket PDF")
        assertNotNull(parsed)
        val f = parsed!!.flight
        assertEquals("7QWRT2", f.pnr)
        assertEquals("ZX91PL", f.agencyRef)
        assertEquals("0981234567890", f.ticketNumber)
        assertEquals("DOE / ALEX MR", f.passengerName)
        assertEquals("25K", f.baggageAllowance)
        assertEquals("Economy · V", f.cabinClass)
        assertEquals("CONFIRMED", f.bookingStatus)
    }

    @Test
    fun hotelVoucherParser_parsesAnonymizedAccorStyleVoucherWithGluedOcr() {
        val voucher = """
            Details of your booking
            BOOKING NUMBER: HLT99XYZ
            5 nights | 2 people | 1 bedroom
            Reservation made by: ACME TRAVEL CORP
            Reservation made for: Alex Doe
            FromSaturday, 23 January 2027
            ToThursday, 28 January 2027
            Horizon City Inn
            Hotel
            Sample Plaza Road, Deira, PO Box, 123456, DUBAI, United
            Arab Emirates
            frontdesk@example-hotel.test
            Price of the stay
            Standard room with 2 single beds
            No cancellation charge applies up to 1 day prior to
            arrival. Beyond that time, the first night will be charged.
            Total amount ₹45,000.00
            Taxes and fees included Approx. AED 1,900.00
            Amount due at hotel ₹45,000.00
            Approx. AED 1,900.00
            Horizon City Inn
            Hotel 3
            Reservation confirmed and guaranteed
            Your stay at DUBAI
            CHECK-IN FROM 14:00
            CHECK-OUT BY 12:00
        """.trimIndent()

        assertTrue(com.flightdecker.app.util.HotelVoucherParser.looksLikeHotelVoucher(voucher))
        val parsed = com.flightdecker.app.util.HotelVoucherParser.parse(voucher, "Hotel Voucher")
        assertNotNull(parsed)
        val h = parsed!!.hotel
        assertEquals("Horizon City Inn", h.hotelName)
        assertEquals("Dubai", h.city)
        assertEquals(3, h.starRating)
        assertEquals("HLT99XYZ", h.bookingNumber)
        assertEquals("Confirmed", h.status)
        assertEquals("2027-01-23", h.checkInDateIso)
        assertEquals("14:00", h.checkInTime)
        assertEquals("2027-01-28", h.checkOutDateIso)
        assertEquals("12:00", h.checkOutTime)
        assertEquals(5, h.nights)
        assertEquals(2, h.guests)
        assertEquals(1, h.rooms)
        assertEquals("Standard room with 2 single beds", h.roomType)
        assertEquals("Alex Doe", h.guestName)
        assertEquals("ACME TRAVEL CORP", h.bookedBy)
        assertEquals("frontdesk@example-hotel.test", h.hotelEmail)
        assertTrue(h.address.contains("Sample Plaza Road"))
        assertTrue(h.address.contains("United Arab Emirates"))
        assertTrue(h.cancellationPolicy.contains("No cancellation charge"))
        assertEquals("₹45,000.00", h.totalAmount)
        assertEquals("Approx. AED 1,900.00", h.localAmount)
        assertEquals("₹45,000.00", h.amountDueText)
    }

    @Test
    fun hotelVoucherParser_rejectsFlightAndUnrelatedText() {
        val unrelated = "Monthly internet invoice. Balance due Rs 999 on 10 Jan 2027."
        org.junit.Assert.assertFalse(com.flightdecker.app.util.HotelVoucherParser.looksLikeHotelVoucher(unrelated))
        assertNull(com.flightdecker.app.util.HotelVoucherParser.parse(unrelated, "Hotel Voucher"))

        val flightOnly = """
            Air India AI 919
            BOM -> DXB
            23 Jan 2027
            15:50 Terminal 2
            17:55 Terminal 1
        """.trimIndent()
        org.junit.Assert.assertFalse(com.flightdecker.app.util.HotelVoucherParser.looksLikeHotelVoucher(flightOnly))
        assertNull(com.flightdecker.app.util.HotelVoucherParser.parse(flightOnly, "Hotel Voucher"))
    }

    @Test
    fun ticketParser_rejectsStrayArrivalDateMoreThan24HoursLater() {
        val text = """
            Air India AI 919
            BOM -> DXB
            23 Jan 2027
            15:50
            28 Jan 2027
            17:55
        """.trimIndent()
        val parsed = com.flightdecker.app.util.FlightTicketParser.parse(text, "Ticket PDF")
        assertNotNull(parsed)
        assertEquals(215L, parsed!!.flight.durationMinutes) // NOT 100+ hours!
        assertEquals(0, parsed.flight.dayOffset)
    }
}
