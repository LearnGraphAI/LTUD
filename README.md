# LearnGraph AI Android

Native Android Java 11 + XML Views + Material 3, namespace com.example.ltud.

Business data flows from screens through data/repository and the shared HttpURLConnection/org.json ApiClient to Flask REST /api/v1 and backend-managed PostgreSQL. No Android business database, direct PostgreSQL connection or offline database synchronization is used.

Absolute backend timestamps are TIMESTAMPTZ; API responses use ISO 8601 UTC with exactly three fractional digits and Z. Android uses java.time.Instant through DateTimeUtils and JsonHelper. Nullable timestamps remain null; durations, TTLs, IDs and JWT epoch seconds remain numeric. Core-library desugaring supports Java Time on minSdk 24 without raising the SDK.

## Flashcards and review

See the [graph commit and flashcard contract](docs/project/API_CONTRACT.md#automatic-cards-after-graph-commit) and [Android integration status](docs/project/STATUS.md#flashcard-integration). The backend supports 1–5 automatic cards per new concept. Android currently implements manual creation, listing, due cards and review submission. Android confirms a saved preview by scan ID. The Review tab loads due cards directly. Tracking the generation job and editing saved cards are still pending on master.

## Development
- Read AGENTS.md and docs/project/OVERVIEW.md before changes.
- API_CONTRACT.md is authoritative. Backend schema/migrations are not part of this repository.
- Use the existing wrapper and a full JDK 25 (Android Studio jbr works); a JRE without jlink cannot build Android SDK 37.
- Configure the central ApiConfig for the environment. Debug emulator HTTP is scoped to 10.0.2.2; release requires HTTPS.
- Windows checks: gradlew.bat assembleDebug testDebugUnitTest lintDebug assembleDebugAndroidTest; with an emulator, gradlew.bat connectedDebugAndroidTest.
- Preserve Keystore-protected sessions, preferences and user files. Never commit tokens, credentials or local.properties.
- See docs/project/STATUS.md for verified results and missing backend capabilities. A passing fixture test does not prove live service behavior.
