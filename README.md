# NFC Staff ID Registry v2.0 (Offline Android App)

Strictly **100% offline-first** Android application (`pk.edu.nfc.staffregistry`) in **Kotlin**, **Jetpack Compose**, **Material 3**, **Navigation Compose**, **Room (KSP)**, and **DataStore Preferences** aligned with `Complete_Master_Staff_Enrollment_Registry_v2.2.xlsx`.

## What's New in v2.0 (In-Place Upgrade)
- **Non-Destructive Room `Migration(1, 2)`:** Adds `employmentStatus`, `exitDate`, `biometricsWipedAf4c`, `biometricsWipedCkpg`, `biometricsWipedJym`, `adminRevoked`, `priority`, and `originalOwnerStatus` while preserving all existing edits, 525+ hires, and conflict resolutions.
- **Automatic Non-Destructive v2.2 Seed Sync:** Upgrades existing v1 installations on first launch (also available anytime via **Alerts → Tools → Sync Latest v2.2 Seed Updates**) — confirms IDs **179** & **316** as `Left`, ID **146** as `Active`, and assigns `P1 / P2 / P3` conflict priorities without erasing user notes or new hires.
- **Urgent Admin Security Alerts & Offboarding Checklist:** Highlights departed Admins (**ID 316 Mr. Fiaz Waheed** on AF4C & CKPG; **ID 18 Ammar Rafiq** on CKPG), reminds HR to verify a 2nd active Admin alongside **ID 270 Mr. Waqas Irshad** and rotate Comm Key, and provides a 3-machine biometric wipe checklist.
- **Dedicated Left & Offboarding View (119 Locked IDs):** Grouped into Confirmed Recent Left (2), Former Owners of Overwritten IDs (4), and collapsible searchable Historical Left/Inactive Archive (113).
- **7-Sheet Excel v2.2 Export & v2 JSON Backup:** Pure-Kotlin zero-AWT `.xlsx` export compatible with Windows Desktop App v3.3, plus v2 JSON backups that remain backward-compatible with v1 JSON files.

## Installing v2.0 Directly Over v1.0 (Zero Data Loss)
To update your existing installed `NFC Staff ID Registry` app in place without a package-signature conflict:
1. Keep `applicationId = "pk.edu.nfc.staffregistry"` unchanged (`versionCode` is bumped from `1` to `2`).
2. **Reuse the EXACT SAME signing keystore** in your GitHub repository secrets (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`) — or if v1 was built with the same GitHub repository's signing setup, keep the exact same signing secrets untouched.
3. Upload **`nfc-staff-id-registry-v2.0.zip`** to your repository (or extract and push), wait for **Actions → Build NFC Staff ID Registry APK** to pass unit tests and finish, then download **`nfc-staff-id-registry-v2-debug-apk`** and tap **Update**.

## Regenerating Seed Data From Excel v2.2
```bash
python scripts/convert_excel_to_seed.py Complete_Master_Staff_Enrollment_Registry_v2.2.xlsx app/src/main/assets/seed_registry.json
```
