# Family Docs

Android app to keep the family's documents (passports, Qatar IDs, licences, visas…) encrypted on the phone as PDFs, with expiry reminders and flexible sharing.

- Kotlin + Jetpack Compose, Midnight gold theme (dark/light), English + Arabic (RTL)
- Google ML Kit document scanner, on-device OCR for expiry date / passport number
- AES-256 encryption with Android Keystore; fingerprint / PIN / password lock, optional two-method unlock
- Share one document, a ZIP, merged PDF per person, or one PDF of a selection
- Encrypted `.fdbak` backup & restore, home-screen widget, calendar export, renewal history, custom document types

## Get the APK
Every push to `main` builds a signed APK and publishes it under **Releases** (latest: https://github.com/Amin-9127/family-docs/releases/latest).
Release builds are signed with a key kept in GitHub Actions secrets, so updates install over the previous version. The signing key changed once: if you have an older build installed, make a backup in the app, uninstall it, install the new APK and restore.
