# LearnGraph AI Android

Native Android Java 11 + XML Views + Material 3, namespace com.example.ltud.

Business data flows from screens through data/repository and the shared HttpURLConnection/org.json ApiClient to Flask REST /api/v1 and backend-managed PostgreSQL. No Android business database, direct PostgreSQL connection or offline database synchronization is used.

Absolute backend timestamps are TIMESTAMPTZ; API responses use ISO 8601 UTC with exactly three fractional digits and Z. Android uses java.time.Instant through DateTimeUtils and JsonHelper. Nullable timestamps remain null; durations, TTLs, IDs and JWT epoch seconds remain numeric. Core-library desugaring supports Java Time on minSdk 24 without raising the SDK.

## Development
- Read AGENTS.md and docs/project/OVERVIEW.md before changes.
- API_CONTRACT.md is authoritative. Backend schema/migrations are not part of this repository.
- Use the existing wrapper and a full JDK 25 (Android Studio jbr works); a JRE without jlink cannot build Android SDK 37.
- Configure the central ApiConfig for the environment. Debug emulator HTTP is scoped to 10.0.2.2; release requires HTTPS.
- Windows checks: gradlew.bat assembleDebug testDebugUnitTest lintDebug assembleDebugAndroidTest; with an emulator, gradlew.bat connectedDebugAndroidTest.
- Preserve Keystore-protected sessions, preferences and user files. Never commit tokens, credentials or local.properties.
- See docs/project/STATUS.md for verified results and missing backend capabilities. A passing fixture test does not prove live service behavior.
