# Google Play Store Publishing Checklist — Flight & Stay Decker

## Already Fixed in Code (`v1.9.0`, `versionCode = 10`)
- [x] `compileSdk = 36` and `targetSdk = 36` (Android 16 — required by Google Play since Aug 31, 2026)
- [x] Removed restricted `USE_EXACT_ALARM` permission (kept `SCHEDULE_EXACT_ALARM` for user-enabled reminders)
- [x] Verified 64-bit native libs (`arm64-v8a`, `x86_64`) are 16 KB page-size aligned
- [x] Minimal permissions (system file picker only; no broad storage, camera, contacts, or location permissions)
- [x] Edge-to-edge enabled & `POST_NOTIFICATIONS` runtime prompt on Android 13+
- [x] `PRIVACY_POLICY.md` and `docs/privacy-policy.html` included
- [x] `store_assets/play_store_icon_512.png` (512 × 512) and `store_assets/feature_graphic_1024x500.png` (1024 × 500)
- [x] Release signing configured via environment variables (`KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) so secrets are never committed to Git

---

## Step 1: Create Your Private Release Keystore (Run Locally on Your PC)
Keep this file **private and backed up** (never commit it to GitHub):

```bash
keytool -genkeypair -v -keystore flight-stay-decker-release.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
```

## Step 2: Build the Signed `.aab` Bundle for Play Console
```bash
export KEYSTORE_PATH=/path/to/flight-stay-decker-release.jks
export KEYSTORE_PASSWORD="YOUR_STORE_PASSWORD"
export KEY_ALIAS=upload
export KEY_PASSWORD="YOUR_KEY_PASSWORD"
gradle --no-daemon bundleRelease
```
Upload: `app/build/outputs/bundle/release/app-release.aab`

---

## Step 3: Copy-Paste Play Store Listing Text
- **App Name:** `Flight & Stay Decker`
- **Category:** `Travel & Local`
- **Short Description (79 chars):**  
  `Offline flight & hotel tracker with PDF ticket import, alerts & dark widgets.`
- **Full Description:**  
  > Keep every flight and hotel booking in one clean, dark, offline travel deck.
  >
  > **Features**
  > - **PDF & Screenshot Auto-Import (Offline):** Import airline e-ticket PDFs, boarding-pass screenshots, and hotel vouchers — Flight & Stay Decker automatically detects whether it's a flight or hotel and extracts times, dates, routes, terminals, gates, baggage allowance, cabin class, booking status, PNR, agency ref, e-ticket #, passenger name, room type, address, check-in/out times, cancellation policy, and price summary.
  > - **Connecting & Round-Trip Flights:** Parses multi-leg PDFs into separate Outbound, Return, and layover cards with a quick booking switcher.
  > - **Dedicated Hotels Tab:** Offline hotel stay cards with one-tap Google Maps, Email, Call, copyable booking #, and links to matching flights.
  > - **Dual Timezone Clocks & Smart Alerts:** Shows departure/arrival in local airport time plus your device time, with alarm-style reminders for 24h check-in, 3h leave-for-airport, and 45m boarding.
  > - **Home Screen Widgets:** Full 4×3 flight card and 4×1 compact strip widgets.
  > - **Optional Live Flight Search:** Paste your own AirLabs or Aviationstack API key in Settings for real-time updates.
  >
  > **Privacy First:** Zero ads, zero tracking, zero accounts. Your PDFs and bookings stay stored locally on your device.

---

## Step 4: Play Console Declarations
- **Privacy Policy URL:**  
  `https://github.com/smitbakori24/FlightDecker/blob/main/PRIVACY_POLICY.md`  
  *(Or enable GitHub Pages on `docs/` and use `https://smitbakori24.github.io/FlightDecker/privacy-policy.html`.)*
- **Ads:** No, my app does not contain ads.
- **Data Safety:**
  - Does your app collect or share any required user data types? **No** (all travel data stays locally on device; optional AirLabs/Aviationstack lookup only occurs when the user enters their own API key).
- **`SCHEDULE_EXACT_ALARM` Justification:**
  - *"Users save upcoming flights and opt into time-sensitive check-in (24h), leave-for-airport (3h), and boarding (45m) reminder alarms so they don't miss flights."*
- **Closed Testing (New Personal Accounts):**
  - Invite **12+ real testers** (15–20 recommended) and keep them opted in continuously for **14 days** before applying for Production access.
- **Phone Screenshots Needed:** Upload 2–8 screenshots captured from your phone (`Flights`, `Hotels`, `PDF Import`, `Flight Details`, `Widget`, `About`).
