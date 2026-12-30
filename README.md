# Flight Decker (Android)

**Flight Decker** is a native Kotlin / Jetpack Compose (Material 3) Android flight tracker that keeps your flight times, dates, dual timezones, terminals, gates, baggage belts, seats, PNRs, and alarm-style flight alerts in one crisp boarding-pass app — with optional **AirLabs** / **Aviationstack** live status integration.

## Download / Installable APK

- **Direct APK Download (Latest v1.5.0):** [FlightDecker-v1.5.0.apk](https://github.com/smitbakori24/FlightDecker/raw/main/releases/FlightDecker-v1.5.0.apk)
- **GitHub Release:** https://github.com/smitbakori24/FlightDecker/releases/tag/v1.5.0
- **Package ID:** `com.flightdecker.app`
- **Version:** `1.5.0` (`versionCode = 6`)
- **Compatibility:** Android 8.0 (`minSdk 26`) through Android 15 (`targetSdk 35`)
- **Size:** ~67 MB (includes bundled offline PDFBox + ML Kit OCR for all CPU architectures)
- **SHA-256:** `90e0d4056be88d18321e0d175fd55331be21b0085853744583bbf95adc394f1c`

### How to Install on Android
1. Tap the **Direct APK Download** link above on your phone.
2. Open `FlightDecker-v1.5.0.apk` and allow **Install unknown apps** if prompted.
3. Grant **Notifications** and **Exact Alarms** in **Settings** so check-in, leave-for-airport, and boarding alerts fire right on time.
4. *(Optional)* Pin the **Full Card** or **Compact Strip** widget directly from **Settings → Home Screen Widgets**.
5. *(Optional)* In **Settings → Live Flight API**, paste a free API key from **airlabs.co** (HTTPS) or **aviationstack.com** to fetch real-time delays, terminals, and gates.

## Key Features
- **Multi-Leg, Connecting & Round-Trip PDF Import:** Tap **Import PDF** or **Scan Image** (or share any airline ticket PDF/screenshot from Gmail, WhatsApp, or Files) to extract **all legs** across up to 6 pages — detecting **Outbound / Return**, **Connecting layover durations** (e.g., `2h 15m layover at DEL`), shared PNR, and rendering each leg in the dark Google-style flight status card with selectable chips and **Save All X Flights**.
- **Google-Style Home Screen Widgets:** Both a **4×3 Full Flight Card** (`BOM ✈──3h 35m── DXB`, departure/arrival times, terminals, gates, progress, Refresh / Next / Share) and a **4×1 Compact Strip**.
- **65+ Built-in Airports & Airlines:** Strong India + global hub coverage with exact IANA timezones and airline auto-detection.
- **Dual Timezone Clocks:** Shows departure and arrival in each airport's local timezone plus your device time whenever they differ.
- **Alarm-Style Smart Alerts:** Exact `AlarmManager.setAlarmClock()` reminders for **24h Web Check-in**, **3h Leave for Airport**, and **45m Boarding Soon** — surviving reboots and timezone changes.
- **Live Flight Search:** Search by flight number (with instant previews for `AI 919`, `6E 2041`, `AI 101`, `EK 541`, `SQ 423`) and save directly to **My Flights**.

## Build & Test Locally

```bash
gradle --no-daemon testDebugUnitTest assembleDebug
```
