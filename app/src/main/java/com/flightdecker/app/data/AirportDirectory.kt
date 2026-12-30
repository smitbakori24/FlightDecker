package com.flightdecker.app.data

data class Airport(
    val code: String,
    val city: String,
    val name: String,
    val country: String,
    val timeZoneId: String
)

object AirportDirectory {
    val airports: List<Airport> = listOf(
        // India
        Airport("DEL", "New Delhi", "Indira Gandhi Intl", "India", "Asia/Kolkata"),
        Airport("BOM", "Mumbai", "Chhatrapati Shivaji Intl", "India", "Asia/Kolkata"),
        Airport("BLR", "Bengaluru", "Kempegowda Intl", "India", "Asia/Kolkata"),
        Airport("MAA", "Chennai", "Chennai Intl", "India", "Asia/Kolkata"),
        Airport("HYD", "Hyderabad", "Rajiv Gandhi Intl", "India", "Asia/Kolkata"),
        Airport("CCU", "Kolkata", "Netaji Subhas Chandra Bose Intl", "India", "Asia/Kolkata"),
        Airport("AMD", "Ahmedabad", "Sardar Vallabhbhai Patel Intl", "India", "Asia/Kolkata"),
        Airport("COK", "Kochi", "Cochin Intl", "India", "Asia/Kolkata"),
        Airport("PNQ", "Pune", "Pune Airport", "India", "Asia/Kolkata"),
        Airport("GOI", "Goa (Dabolim)", "Goa Intl", "India", "Asia/Kolkata"),
        Airport("GOX", "Goa (Mopa)", "Manohar Intl", "India", "Asia/Kolkata"),
        Airport("JAI", "Jaipur", "Jaipur Intl", "India", "Asia/Kolkata"),
        Airport("LKO", "Lucknow", "Chaudhary Charan Singh Intl", "India", "Asia/Kolkata"),
        Airport("SXR", "Srinagar", "Sheikh ul-Alam Intl", "India", "Asia/Kolkata"),
        Airport("TRV", "Thiruvananthapuram", "Trivandrum Intl", "India", "Asia/Kolkata"),
        Airport("VNS", "Varanasi", "Lal Bahadur Shastri Intl", "India", "Asia/Kolkata"),
        Airport("IXC", "Chandigarh", "Shaheed Bhagat Singh Intl", "India", "Asia/Kolkata"),
        Airport("GAU", "Guwahati", "Lokpriya Gopinath Bordoloi Intl", "India", "Asia/Kolkata"),
        Airport("PAT", "Patna", "Jay Prakash Narayan Intl", "India", "Asia/Kolkata"),
        Airport("BBI", "Bhubaneswar", "Biju Patnaik Intl", "India", "Asia/Kolkata"),
        Airport("IDR", "Indore", "Devi Ahilyabai Holkar Intl", "India", "Asia/Kolkata"),
        Airport("NAG", "Nagpur", "Dr. Babasaheb Ambedkar Intl", "India", "Asia/Kolkata"),
        Airport("ATQ", "Amritsar", "Sri Guru Ram Dass Jee Intl", "India", "Asia/Kolkata"),
        Airport("CJB", "Coimbatore", "Coimbatore Intl", "India", "Asia/Kolkata"),
        Airport("STV", "Surat", "Surat Airport", "India", "Asia/Kolkata"),
        Airport("BDQ", "Vadodara", "Vadodara Airport", "India", "Asia/Kolkata"),
        Airport("RAJ", "Rajkot", "Hirasar Intl", "India", "Asia/Kolkata"),
        Airport("UDR", "Udaipur", "Maharana Pratap Airport", "India", "Asia/Kolkata"),

        // Middle East & South Asia
        Airport("DXB", "Dubai", "Dubai Intl", "UAE", "Asia/Dubai"),
        Airport("AUH", "Abu Dhabi", "Zayed Intl", "UAE", "Asia/Dubai"),
        Airport("SHJ", "Sharjah", "Sharjah Intl", "UAE", "Asia/Dubai"),
        Airport("DOH", "Doha", "Hamad Intl", "Qatar", "Asia/Qatar"),
        Airport("MCT", "Muscat", "Muscat Intl", "Oman", "Asia/Muscat"),
        Airport("KWI", "Kuwait City", "Kuwait Intl", "Kuwait", "Asia/Kuwait"),
        Airport("JED", "Jeddah", "King Abdulaziz Intl", "Saudi Arabia", "Asia/Riyadh"),
        Airport("RUH", "Riyadh", "King Khalid Intl", "Saudi Arabia", "Asia/Riyadh"),
        Airport("CMB", "Colombo", "Bandaranaike Intl", "Sri Lanka", "Asia/Colombo"),
        Airport("MLE", "Malé", "Velana Intl", "Maldives", "Indian/Maldives"),
        Airport("KTM", "Kathmandu", "Tribhuvan Intl", "Nepal", "Asia/Kathmandu"),
        Airport("DAC", "Dhaka", "Hazrat Shahjalal Intl", "Bangladesh", "Asia/Dhaka"),

        // Asia-Pacific
        Airport("SIN", "Singapore", "Changi Airport", "Singapore", "Asia/Singapore"),
        Airport("KUL", "Kuala Lumpur", "Kuala Lumpur Intl", "Malaysia", "Asia/Kuala_Lumpur"),
        Airport("BKK", "Bangkok", "Suvarnabhumi Airport", "Thailand", "Asia/Bangkok"),
        Airport("HKT", "Phuket", "Phuket Intl", "Thailand", "Asia/Bangkok"),
        Airport("DPS", "Bali", "Ngurah Rai Intl", "Indonesia", "Asia/Makassar"),
        Airport("HKG", "Hong Kong", "Hong Kong Intl", "Hong Kong", "Asia/Hong_Kong"),
        Airport("HND", "Tokyo", "Haneda Airport", "Japan", "Asia/Tokyo"),
        Airport("NRT", "Tokyo", "Narita Intl", "Japan", "Asia/Tokyo"),
        Airport("ICN", "Seoul", "Incheon Intl", "South Korea", "Asia/Seoul"),
        Airport("SYD", "Sydney", "Kingsford Smith Airport", "Australia", "Australia/Sydney"),
        Airport("MEL", "Melbourne", "Melbourne Airport", "Australia", "Australia/Melbourne"),

        // Europe
        Airport("LHR", "London", "Heathrow Airport", "UK", "Europe/London"),
        Airport("LGW", "London", "Gatwick Airport", "UK", "Europe/London"),
        Airport("CDG", "Paris", "Charles de Gaulle Airport", "France", "Europe/Paris"),
        Airport("FRA", "Frankfurt", "Frankfurt Airport", "Germany", "Europe/Berlin"),
        Airport("MUC", "Munich", "Munich Airport", "Germany", "Europe/Berlin"),
        Airport("AMS", "Amsterdam", "Schiphol Airport", "Netherlands", "Europe/Amsterdam"),
        Airport("ZRH", "Zurich", "Zurich Airport", "Switzerland", "Europe/Zurich"),
        Airport("MXP", "Milan", "Malpensa Airport", "Italy", "Europe/Rome"),
        Airport("FCO", "Rome", "Fiumicino Airport", "Italy", "Europe/Rome"),
        Airport("IST", "Istanbul", "Istanbul Airport", "Turkey", "Europe/Istanbul"),

        // North America
        Airport("JFK", "New York", "John F. Kennedy Intl", "USA", "America/New_York"),
        Airport("EWR", "Newark", "Newark Liberty Intl", "USA", "America/New_York"),
        Airport("ORD", "Chicago", "O'Hare Intl", "USA", "America/Chicago"),
        Airport("SFO", "San Francisco", "San Francisco Intl", "USA", "America/Los_Angeles"),
        Airport("LAX", "Los Angeles", "Los Angeles Intl", "USA", "America/Los_Angeles"),
        Airport("YYZ", "Toronto", "Toronto Pearson Intl", "Canada", "America/Toronto"),
        Airport("YVR", "Vancouver", "Vancouver Intl", "Canada", "America/Vancouver")
    )

    private val byCode = airports.associateBy { it.code.uppercase() }

    val airlines: Map<String, String> = mapOf(
        "6E" to "IndiGo",
        "AI" to "Air India",
        "IX" to "Air India Express",
        "QP" to "Akasa Air",
        "SG" to "SpiceJet",
        "UK" to "Vistara",
        "I5" to "AIX Connect",
        "EK" to "Emirates",
        "EY" to "Etihad Airways",
        "FZ" to "flydubai",
        "G9" to "Air Arabia",
        "QR" to "Qatar Airways",
        "WY" to "Oman Air",
        "SV" to "Saudia",
        "SQ" to "Singapore Airlines",
        "TR" to "Scoot",
        "MH" to "Malaysia Airlines",
        "AK" to "AirAsia",
        "TG" to "Thai Airways",
        "CX" to "Cathay Pacific",
        "NH" to "ANA",
        "JL" to "Japan Airlines",
        "KE" to "Korean Air",
        "QF" to "Qantas",
        "BA" to "British Airways",
        "VS" to "Virgin Atlantic",
        "LH" to "Lufthansa",
        "AF" to "Air France",
        "KL" to "KLM",
        "LX" to "SWISS",
        "TK" to "Turkish Airlines",
        "AZ" to "ITA Airways",
        "UA" to "United Airlines",
        "AA" to "American Airlines",
        "DL" to "Delta Air Lines",
        "AC" to "Air Canada",
        "UL" to "SriLankan Airlines"
    )

    fun findByCode(code: String?): Airport? {
        if (code.isNullOrBlank()) return null
        return byCode[code.trim().uppercase()]
    }

    fun search(query: String, limit: Int = 12): List<Airport> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return airports.take(limit)
        return airports.filter { airport ->
            airport.code.lowercase().contains(q) ||
                airport.city.lowercase().contains(q) ||
                airport.name.lowercase().contains(q) ||
                airport.country.lowercase().contains(q)
        }.sortedWith(
            compareBy<Airport> { !it.code.lowercase().startsWith(q) }
                .thenBy { !it.city.lowercase().startsWith(q) }
                .thenBy { it.code }
        ).take(limit)
    }

    private val cityAliases: Map<String, String> = mapOf(
        "NEW DELHI" to "DEL",
        "DELHI" to "DEL",
        "MUMBAI" to "BOM",
        "BOMBAY" to "BOM",
        "BENGALURU" to "BLR",
        "BANGALORE" to "BLR",
        "CHENNAI" to "MAA",
        "MADRAS" to "MAA",
        "KOLKATA" to "CCU",
        "CALCUTTA" to "CCU",
        "HYDERABAD" to "HYD",
        "AHMEDABAD" to "AMD",
        "KOCHI" to "COK",
        "COCHIN" to "COK",
        "PUNE" to "PNQ",
        "JAIPUR" to "JAI",
        "LUCKNOW" to "LKO",
        "SRINAGAR" to "SXR",
        "TRIVANDRUM" to "TRV",
        "THIRUVANANTHAPURAM" to "TRV",
        "VARANASI" to "VNS",
        "CHANDIGARH" to "IXC",
        "GUWAHATI" to "GAU",
        "DUBAI" to "DXB",
        "ABU DHABI" to "AUH",
        "SHARJAH" to "SHJ",
        "DOHA" to "DOH",
        "MUSCAT" to "MCT",
        "KUWAIT" to "KWI",
        "JEDDAH" to "JED",
        "RIYADH" to "RUH",
        "COLOMBO" to "CMB",
        "MALE" to "MLE",
        "KATHMANDU" to "KTM",
        "DHAKA" to "DAC",
        "SINGAPORE" to "SIN",
        "KUALA LUMPUR" to "KUL",
        "BANGKOK" to "BKK",
        "PHUKET" to "HKT",
        "BALI" to "DPS",
        "HONG KONG" to "HKG",
        "TOKYO" to "HND",
        "SEOUL" to "ICN",
        "SYDNEY" to "SYD",
        "MELBOURNE" to "MEL",
        "LONDON" to "LHR",
        "PARIS" to "CDG",
        "FRANKFURT" to "FRA",
        "MUNICH" to "MUC",
        "AMSTERDAM" to "AMS",
        "ZURICH" to "ZRH",
        "MILAN" to "MXP",
        "ROME" to "FCO",
        "ISTANBUL" to "IST",
        "NEW YORK" to "JFK",
        "NEWARK" to "EWR",
        "CHICAGO" to "ORD",
        "SAN FRANCISCO" to "SFO",
        "LOS ANGELES" to "LAX",
        "TORONTO" to "YYZ",
        "VANCOUVER" to "YVR"
    )

    fun findAirportsByCityInOrder(text: String): List<Airport> {
        val upper = text.uppercase()
        val hits = mutableListOf<Pair<Int, Airport>>()
        val sortedAliases = cityAliases.entries.sortedByDescending { it.key.length }
        val occupied = mutableListOf<IntRange>()

        for ((alias, code) in sortedAliases) {
            val airport = findByCode(code) ?: continue
            val regex = Regex("""\b${Regex.escape(alias)}\b""")
            for (m in regex.findAll(upper)) {
                val range = m.range
                if (occupied.any { it.first <= range.last && range.first <= it.last }) continue
                occupied.add(range)
                hits.add(range.first to airport)
            }
        }
        return hits.sortedBy { it.first }.map { it.second }
    }

    fun extractAirlineCode(flightNumber: String): String {
        val cleaned = flightNumber.trim().uppercase().replace(" ", "")
        return cleaned.take(2).takeIf { it.length == 2 && it.any { ch -> ch.isLetter() } }.orEmpty()
    }

    fun resolveAirlineName(flightNumber: String): String {
        val code = extractAirlineCode(flightNumber)
        return airlines[code].orEmpty()
    }

    fun formatFlightNumber(raw: String): String {
        val cleaned = raw.trim().uppercase().replace(Regex("\\s+"), "")
        if (cleaned.length <= 2) return cleaned
        val code = cleaned.take(2)
        val num = cleaned.drop(2)
        return if (code.any { it.isLetter() } && num.all { it.isDigit() }) {
            "$code $num"
        } else {
            raw.trim().uppercase()
        }
    }
}
