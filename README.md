# AOffice

AOffice is an Android-first office suite starter project.

## App identity
- App name: AOffice
- Application ID: `com.harmanibike.tataoffice`
- Language: Kotlin
- UI: Jetpack Compose
- Minimum Android: 8.0 (API 26)
- Compile / Target SDK: 35
- JDK: 17

## Current starter features
- Compose-based home screen
- Android system document picker
- Display selected document name and MIME type
- Multi-page PDF reader using Android PdfRenderer
- EPUB 2/3 text reader with chapter navigation (offline; complex layout and embedded media are not rendered)
- Offline-first foundation

## Planned modules
- Writer: DOCX and TXT
- Sheets: XLSX and CSV
- Slides: PPTX
- PDF tools: annotations, merge and split (planned)
- Document scanner and OCR (planned)

## Build APK with GitHub Actions
1. Push changes to the `main` branch, or open Actions.
2. Select **AOffice Android Build**.
3. Run the workflow using **Run workflow**.
4. Download the `AOffice-debug` artifact when the run succeeds.

The first build produces a debug APK. A signed release APK will be configured after a signing keystore is safely added through GitHub Actions secrets.

## Local build
This starter uses Gradle 8.9 and JDK 17:
```bash
gradle assembleDebug
```
