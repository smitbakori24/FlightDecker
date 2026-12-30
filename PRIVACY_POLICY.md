# Privacy Policy — Flight & Stay Decker

**Effective Date:** December 30, 2026  
**Developer:** Smit Bakori  
**Package ID:** `com.flightdecker.app`

Flight & Stay Decker is built with privacy first. We do **not** run ads, do **not** include analytics or tracking SDKs, and do **not** collect or sell your personal data.

## 1. Data Stored Locally on Your Device
All travel details you enter or import are stored **only on your device** using local Android SQLite databases and SharedPreferences:
- Flight details (flight number, route, dates/times, terminal, gate, seat, baggage allowance, cabin class, booking status, PNR, agency reference, e-ticket number, passenger name, notes)
- Hotel stay details (hotel name, dates/times, room type, address, email, phone, booking number, guest name, cancellation policy, price summary)
- App preferences (clock format, alarm sound toggle, optional API provider and key)

If Android Auto Backup is enabled on your phone, Android may back up these databases and preferences to your own private Google account backup storage according to your device settings.

## 2. PDF & Image Import (100% On-Device)
When you import a flight ticket PDF, hotel voucher PDF, or screenshot:
- Text extraction runs **offline on your device** using bundled PDFBox and Google ML Kit on-device text recognition.
- Your PDFs and images are **never uploaded** to the developer's servers.

## 3. Optional Live Flight Lookup (Third-Party APIs)
The app works completely offline without an API key. If you **voluntarily** enter your own API key in **Settings → Live Flight API**, the app sends only the flight number, optional date, and your API key directly from your device to the provider you selected:
- **AirLabs** (`https://airlabs.co`) — encrypted over HTTPS.
- **Aviationstack** (`http://api.aviationstack.com`) — Aviationstack's free tier uses unencrypted HTTP. If you want encrypted HTTPS requests, use AirLabs instead.

Please review the privacy policy of whichever API provider you choose to use.

## 4. Permissions Used
- `INTERNET` — used **only** when you manually search or refresh live flight status with your own API key.
- `POST_NOTIFICATIONS` — used to show flight check-in, leave-for-airport, and boarding reminders.
- `SCHEDULE_EXACT_ALARM`, `WAKE_LOCK`, `VIBRATE`, `RECEIVE_BOOT_COMPLETED` — used to trigger reliable flight reminder notifications on time and restore them after device restart or timezone changes.

We do **not** request broad storage access, camera, contacts, microphone, SMS, call log, or location permissions.

## 5. Data Deletion
You can delete any individual flight or hotel inside the app, clear demo flights, or delete all app data at any time by clearing storage or uninstalling **Flight & Stay Decker**.

## 6. Children's Privacy
Flight & Stay Decker is a general travel utility app and does not knowingly collect personal information from children under 13.

## 7. Contact
If you have questions about this Privacy Policy, please contact the developer via the GitHub repository issue tracker:  
https://github.com/smitbakori24/FlightDecker/issues
