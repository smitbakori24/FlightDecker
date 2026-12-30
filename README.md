# Flight & Stay Decker (Android)

**Flight & Stay Decker** (*Created by Smit Bakori*) is a native Kotlin / Jetpack Compose (Material 3) Android travel companion that keeps your **flight times, dates, dual timezones, terminals, gates, baggage allowances, cabin classes, PNRs, hotel stays**, and alarm-style reminders in one crisp dark app — with optional **AirLabs** / **Aviationstack** live status integration.

## Download / Installable APK

- **Direct APK Download (Latest v1.8.0):** [FlightDecker-v1.8.0.apk](https://github.com/smitbakori24/FlightDecker/raw/main/releases/FlightDecker-v1.8.0.apk)
- **GitHub Release:** https://github.com/smitbakori24/FlightDecker/releases/tag/v1.8.0
- **Package ID:** `com.flightdecker.app` *(kept unchanged so updating preserves your saved flights & hotels)*
- **Version:** `1.8.0` (`versionCode = 9`)
- **Compatibility:** Android 8.0 (`minSdk 26`) through Android 15 (`targetSdk 35`)
- **Size:** ~67 MB (includes bundled offline PDFBox + ML Kit OCR for all CPU architectures)
- **SHA-256:** `7fab13fed691cae43e1efd8395cb9ad5f110a18899e2706d02f4a39949cb4fad`

### How to Install on Android
1. Tap the **Direct APK Download** link above on your phone.
2. Open `FlightDecker-v1.8.0.apk` and allow **Install unknown apps** if prompted.
3. Grant **Notifications** and **Exact Alarms** in **Settings** so check-in, leave-for-airport, and boarding alerts fire right on time.
4. *(Optional)* Pin the **Full Card** or **Compact Strip** widget directly from **Settings → Home Screen Widgets**.
5. *(Optional)* In **Settings → Live Flight API**, paste a free API key from **airlabs.co** (HTTPS) or **aviationstack.com** to fetch real-time delays, terminals, and gates.

## Key Features
- **Round Red Cutout Logo & White-Only UI (v1.8.0):** Pure solid red (`#E60023`) **round** launcher icon and matching **round** in-app logo badge featuring a unique white **Hotel + negative-space soaring jet cutout**, plus removed all blue accents inside the app in favor of crisp pure white controls, tabs, buttons, and icons.
- **Renamed to Flight & Stay Decker + Red Combined Logo + About Dialog (v1.7.0):** Updated app label, headers, notifications, share footers, and widgets to **Flight & Stay Decker**. Added an **Info / About** button on **Flights**, **Hotels**, and **Settings** showing app info, version, offline privacy note, and creator credit (**Smit Bakori**).
- **Flight Details Enhancement (v1.6.0):** Automatically extracts **Baggage Allowance** (e.g., `25K Check-in`), **Cabin Class** (e.g., `Economy · V`), and **Booking Status** (`CONFIRMED`) pills right inside Flight Details, plus a **collapsible Booking & Passenger Details** card with one-tap copy for **Airline PNR**, **Agency / GDS Ref**, **e-Ticket #**, and **Passenger Name**.
- **Hotels Section & Voucher PDF Import (v1.6.0):** New **Hotels** tab that auto-detects hotel voucher PDFs/screenshots (Accor/ibis, Booking.com-style, MakeMyTrip, etc.) — extracting hotel name, city, star rating, check-in/check-out dates & times, nights/guests/rooms, room type, address, email, phone, booking #, cancellation policy, and total/due amounts, with one-tap **Google Maps**, **Email**, **Call**, and linked flights.
- **Crisp Dark UI with White Typography (v1.6.0):** Pure white text across the app, dark Google-style flight & hotel cards, and home screen widgets for maximum readability.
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
