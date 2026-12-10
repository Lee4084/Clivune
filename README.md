# Clivune

Native Android private film journal — Kotlin, Jetpack Compose, Room and DataStore. Visual direction: **A — Midnight Motion**.

- [Implementation and P01–P14 / M01–M10 interaction map](docs/IMPLEMENTATION.md)
- [UI acceptance comparison](docs/UI_ACCEPTANCE_REPORT.md)
- [Build, tests and actual screenshots](docs/VERIFICATION.md)
- [Changed and added files](docs/CHANGED_FILES.md)

Normal launch starts an empty local journal. The isolated fictional design preview is available only in Debug:

```sh
adb shell am start -f 0x10008000 -n com.example.clivune/.MainActivity --ez demo true --es page P02
```

Build with Android Studio, Android SDK 37 and JDK 25 (Gradle daemon criteria are included). Let Android Studio configure your local SDK location; `local.properties` is not committed:

```sh
./gradlew assembleDebug testDebugUnitTest
./gradlew connectedDebugAndroidTest lintDebug
```

[Overseas English search and display](docs/ENGLISH_LOCALIZATION.md) is now applied to the test catalogue.

Debug currently searches a user-authorized local test snapshot of 129 movies with bundled posters. See [test catalogue and device checks](docs/SITE_TEST_CATALOG.md). Release retains the Wikidata metadata adapter. See [online search implementation and verification](docs/ONLINE_SEARCH.md). Commercial poster assets are included for Debug testing only; production poster permission and full plot summaries remain pending. No accounts, cloud sync, subscriptions, ads or film playback. Provider permissions, attribution, privacy URL and support contact remain business release gates. This repository is an implementation for review, not release approval.

## Repository contents

Source, Gradle wrapper, tests, app branding and the Debug test catalogue are included. Build outputs, signing keys, local SDK/IDE settings and raw device screenshots/logs are excluded. Reports in `docs/` may refer to local-only `docs/verification/` artifacts that are intentionally not published. The catalogue import scripts are development utilities and are not required to build the bundled snapshot.
