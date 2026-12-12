# Clivune

Native Android private film journal — Kotlin, Jetpack Compose, Room and DataStore. Visual direction: **A — Midnight Motion**.

- [Implementation and P01–P14 / M01–M10 interaction map](docs/IMPLEMENTATION.md)
- [UI acceptance comparison](docs/UI_ACCEPTANCE_REPORT.md)
- [Build, tests and actual screenshots](docs/VERIFICATION.md)
- [Changed and added files](docs/CHANGED_FILES.md)
- [Watchlist, local reminders and JustWatch boundary](docs/WATCHLIST_REMINDERS.md)
- [Local-first online search and network verification](docs/LIVE_SEARCH_FALLBACK.md)
- [JustWatch public-page search, saved metadata and bounded posters](docs/JUSTWATCH_SEARCH.md)

A fresh installation starts an empty local journal. Updates preserve existing records. The isolated fictional design preview is available only in Debug:

```sh
adb shell am start -f 0x10008000 -n com.example.clivune/.MainActivity --ez demo true --es page P02
```

Build with Android Studio, Android SDK 37 and JDK 25 (Gradle daemon criteria are included). Let Android Studio configure your local SDK location; `local.properties` is not committed:

```sh
./gradlew assembleDebug testDebugUnitTest
./gradlew connectedDebugAndroidTest lintDebug
```

[Overseas English search and display](docs/ENGLISH_LOCALIZATION.md) is now applied to the test catalogue.

Debug searches a local test snapshot of 129 movies first and now falls back to JustWatch's public English search page on a miss. Movie confirmation fetches additional public details on demand. Selected movie metadata stays in Room; downloaded JustWatch posters use a disposable 24 MB private disk cache and 4 MB memory cache. No new poster assets or full catalogue are bundled. See [current JustWatch checks](docs/JUSTWATCH_SEARCH.md). Release retains the Wikidata metadata adapter and remote posters remain Debug-only pending production rights review. Watchlist plans and optional local Android reminders are separate from viewing events and included in version 2 backups; version 1 backups remain readable. The optional official JustWatch partner adapter is still unconfigured; the test implementation parses public HTML, not that partner API. No accounts, cloud sync, subscriptions, ads or film playback. Provider permissions, attribution and a hosted privacy URL remain business release gates. Contact: clivuneapp@gmail.com. This repository is an implementation for review, not release approval.

## Repository contents

Source, Gradle wrapper, tests, app branding and the Debug test catalogue are included. Build outputs, signing keys, local SDK/IDE settings and raw device screenshots/logs are excluded. Reports in `docs/` may refer to local-only `docs/verification/` artifacts that are intentionally not published. The catalogue import scripts are development utilities and are not required to build the bundled snapshot.
