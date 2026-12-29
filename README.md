# Flight Decker (Android)

**Flight Decker** is a native Kotlin / Jetpack Compose (Material 3) Android flight tracker that keeps your flight times, dates, dual timezones, terminals, gates, baggage belts, seats, PNRs, and alarm-style flight alerts in one crisp boarding-pass app — with optional **AirLabs** / **Aviationstack** live status integration.

## Download / Installable APK

- **Direct APK Download:** [FlightDecker-v1.0.0.apk](https://github.com/smitbakori24/FlightDecker/raw/main/releases/FlightDecker-v1.0.0.apk)
- **GitHub Release:** https://github.com/smitbakori24/FlightDecker/releases/tag/v1.0.0
- **Package ID:** `com.flightdecker.app`
- **Version:** `1.0.0` (`versionCode = 1`)
- **Compatibility:** Android 8.0 (`minSdk 26`) through Android 15 (`targetSdk 35`)
- **SHA-256:** `d30e51c07fd3d6cf188f8e9f7a495dcb9705dfbd6f315cf17349773cfcb1fdec`

### How to Install on Android
1. Tap the **Direct APK Download** link above on your phone.
2. Open `FlightDecker-v1.0.0.apk` and allow **Install unknown apps** if prompted.
3. Grant **Notifications** and **Exact Alarms** in **Settings** so check-in, leave-for-airport, and boarding alerts fire right on time.
4. *(Optional)* In **Settings → Live Flight API**, paste a free API key from **airlabs.co** (HTTPS) or **aviationstack.com** to fetch real-time delays, terminals, gates, and baggage belts for any flight worldwide.

## Key Features
- **Boarding-Pass Flight Board:** Hero card for your next flight, live route progress arc with moving aircraft icon, `+1d` overnight indicator, and Upcoming / Past tabs.
- **65+ Built-in Airports & Airlines:** Strong India + global hub coverage (`DEL`, `BOM`, `BLR`, `AMD`, `HYD`, `MAA`, `CCU`, `DXB`, `SIN`, `LHR`, `JFK`, `SFO`, etc.) with exact IANA timezones and airline auto-detection (`6E`, `AI`, `EK`, `SQ`, `BA`, etc.).
- **Dual Timezone Clocks:** Shows departure and arrival in each airport's local timezone plus your device time whenever they differ.
- **Alarm-Style Smart Alerts:** Exact `AlarmManager.setAlarmClock()` reminders for **24h Web Check-in**, **3h Leave for Airport**, and **45m Boarding Soon** — surviving reboots and timezone changes. Includes a **Send Test Flight Alert (5 sec)** button.
- **Live Flight Search:** Search by flight number (with instant demo previews for `6E 2041`, `AI 101`, `EK 541`, and `SQ 423` even without an API key) and save directly to **My Flights**.
- **Trip Essentials:** Terminal, gate, seat, baggage belt, notes, delay tracking, and **one-tap Copy PNR**.

## Build & Test Locally

```bash
gradle --no-daemon testDebugUnitTest assembleDebug
```
