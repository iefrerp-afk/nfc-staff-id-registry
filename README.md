# NFC Staff ID Registry (Offline Android App)

Strictly **100% offline-first** Android application in **Kotlin**, **Jetpack Compose**, **Material 3**, **Navigation Compose**, **Room (KSP)**, and **DataStore Preferences** for managing the campus biometric staff enrollment registry across 3 ZKTeco terminals:

- **AF4C211960443** — Main Terminal (Face Algo 7)
- **CKPG224760097** — Machine 2 (Face Algo 12)
- **JYM6243800108** — Machine 3 (Face Algo 12)

## Privacy & Offline Architecture
- **Zero `INTERNET` permission** declared in `AndroidManifest.xml`.
- **`android:allowBackup="false"`** prevents silent third-party cloud backups of staff records.
- **Metadata only:** Stores Personal No., name, department, designation, enrollment status, and sync audit notes — never stores raw fingerprint templates, face templates, device passwords, or Comm Keys.
- **Pre-loaded Seed Data:** Ships with `app/src/main/assets/seed_registry.json` containing all **272** `Staff_Master` rows, **451** `Complete_All_451_IDs` rows, **27** `Do_Not_Use` conflicts, **13** missing-machine checklists, and **76** reserved `525–600` slots.

## Regenerating Seed Data From Excel
```bash
python scripts/convert_excel_to_seed.py Complete_Master_Staff_Enrollment_Registry.xlsx app/src/main/assets/seed_registry.json
```

## Building via GitHub Actions (No Android Studio Required)
1. Push this repository to GitHub (`main` branch).
2. Open the **Actions** tab → **Build NFC Staff ID Registry APK**.
3. The workflow installs JDK 17 + Gradle 8.9, runs `./gradlew testDebugUnitTest`, compiles `./gradlew assembleDebug --stacktrace`, and uploads **`nfc-staff-id-registry-debug-apk`** (`app-debug.apk`) under **Artifacts**.

## Optional Permanent Keystore Signing (Seamless In-Place Updates)
To sign builds with a permanent keystore so future updates install directly over the existing APK without uninstalling:

1. Generate a keystore locally or via a one-time workflow:
   ```bash
   keytool -genkeypair -v -keystore staffregistry.jks -storetype PKCS12 \
     -keyalg RSA -keysize 2048 -validity 10000 -alias staffregistrykey
   base64 -w 0 staffregistry.jks > keystore-base64.txt
   ```
2. Add the following repository secrets under **Settings → Secrets and variables → Actions**:
   - `KEYSTORE_BASE64` — contents of `keystore-base64.txt`
   - `KEYSTORE_PASSWORD` — keystore password
   - `KEY_ALIAS` — e.g. `staffregistrykey`
   - `KEY_PASSWORD` — key password
3. Optionally update `.github/workflows/build-apk.yml` to run `./gradlew assembleRelease` and upload `app/build/outputs/apk/release/app-release.apk`.
