# Local movie/poster test catalogue — 2026-12-09

User explicitly authorized importing public site movie covers and information for the current testing phase, using the legacy project approach. Debug normal launch now searches a **129-film local snapshot** with **129 bundled covers**. It performs no website request for a search and does not call it online success. The existing fictional design preview remains separate. Release provider selection remains Wikidata; site-test assets live only under `app/src/debug/assets`.

Try `克拉拉`, `盗梦空间`, `星际穿越` or `肖申克`. Matching supports partial titles, available aliases and year; unmatched queries show an explicit limited-local-catalogue message. No site-wide coverage claim. No playback URLs, streams, accounts or site scripts are imported.

Source data combines the user's saved legacy movie records/covers with four public movie-category pages and three targeted public search pages. 99 of the retained movie records have refreshed detail facts. Available facts include year, region, genre, director, cast, writer, release date and runtime. Missing values are not invented. Existing user-saved descriptions are retained when supplied; new records use factual details and explicitly say a plot summary is absent. Metadata is not independently verified. Interface labels remain English; source Chinese names/facts remain searchable. No claim of complete English translation.

Language-edition variants are grouped by normalized title/year with aliases retained, including the familiar test films. Distinct website identities outside those recognized variants may still need manual matching. Same imported film has a stable source/id UUID and follows the existing single-film/multiple-viewings rule. No catalogue films are automatically inserted into the user's viewing journal.

Covers are bundled unchanged from source files/responses. Android decodes a bounded size on an IO dispatcher, with an 8 MB bitmap cache. The real image is a separate opaque foreground layer, ContentScale.Fit, with the original card halo beneath it; no image tint, blend or filter. Failure retains the existing title placeholder. Asset paths are selected from the packaged index, not arbitrary user input. Selected metadata survives navigation and saved local records. Backups retain minimal identity/title/year/aliases, not image bytes or descriptions, as before.

## Files

Added:
- `scripts/import_site_test_catalog.py` (bounded metadata/image importer; requires beautifulsoup4 and zstandard)
- `app/src/main/java/com/example/clivune/catalog/SiteTestCatalog.kt`
- `app/src/androidTest/java/com/example/clivune/SiteTestCatalogTest.kt`
- `app/src/androidTest/java/com/example/clivune/SiteSearchUiTest.kt`
- `app/src/debug/res/values/strings.xml` (accurate offline search/privacy copy)
- `app/src/debug/assets/site-test/catalog.json` and 129 poster files
- `docs/SITE_TEST_CATALOG.md` and verification artifacts

Updated: MainActivity, JournalViewModel, Journal validation, Components, EditorScreens, WallScreens, SettingsScreens, UiCopy and strings.xml. No account, streaming, subscription or cloud feature was added.

## Testing and boundaries

The ordinary debug app uses the existing real local journal, preserving prior records. An isolated on-device preview can be launched with `--ez demo true --ez siteTest true --es page P03`; it uses the existing separate design-demo database and the actual imported catalogue. Normal launch does not create test records.

Final packaged index was inspected: 129 records. `assembleDebug testDebugUnitTest assembleDebugAndroidTest` passed; the source Lint run passed before the final asset pruning/repackage (0 compilation errors). On-phone test and screenshot results are appended below. No measured coverage percentage. Commercial poster rights, data verification/refresh, translation and production attribution/privacy remain release gates. Debug testing authorization is not represented as a production licence. No Release APK is approved by this work.

A real-device screenshot check caught a separate thumbnail component still drawing a text placeholder, despite full-size posters being loaded. Both components now use the same asynchronous bitmap loader. The regression UI test first failed while waiting for the real thumbnail image semantics, then was rerun against the fix. A Debug resource override now also states that search is offline and does not send private records or search text to a data provider.

### Final on-phone results

Samsung SM-G991U1: updated Debug APK installed successfully using `adb install -r`, preserving the real journal (existing local records preserved). Final deterministic instrumentation **11/11 passed**: catalogue/assets/backup tests (3), real thumbnail→confirmation UI flow (1, isolated demo database with actual imported catalogue), and existing provider/selection regression tests (7). All 129 packaged covers passed Android bitmap decoding. JVM tests passed (12 tests); final source build and Lint passed, 0 Lint errors. No new user viewing was saved by the manual check or this UI regression test.

The normal phone app was reopened after instrumentation. Raw real-device screenshots are `verification/site-test/phone-search.png` and `phone-confirm.png`. The initial search thumbnail screenshot revealed the missing loader connection and was replaced after the fix; `thumbnail-regression-before-fix.log` records the expected failing test. The manual full-size image check shows the image remaining opaque over its separate edge halo, with no image tint/filter. Full accessibility, large-font, landscape and dark-theme regression has not been repeated for these imported assets. Release packaging was not rebuilt or approved in this check; assets are scoped to `src/debug`.

## Saved-viewing list thumbnails — 2026-12-09

The user's currently visible Recap timeline had date tiles beside saved movie rows, without the corresponding movie cover. The shared ViewingRow now shows the existing PosterThumbnail when the row includes a film title. This applies to Diary calendar/timeline rows, Recap timeline rows and undated-viewing rows. Date, rating, setting, mood and thought remain in the text column, and tapping the image still opens the same viewing record. The film-specific history uses showFilm=false and retains its date badge, avoiding repetition of the already visible film poster.

Existing bundled poster identity is resolved from the saved source/provider ID, including after repository reload. Missing or manually entered films keep the title placeholder; no guessing or automatic matching to another movie was added. No account/profile page or product rule was introduced. The movie index, poster files and production provider are unchanged.

Changed source: `ui/Components.kt`. Added `SavedMovieThumbnailTest.kt`: real cover in the saved record row, tap behavior, poster after local repository reload, and date-badge behavior in film history. Tests use only the separate design-demo journal, preserving normal phone records. The new row image test first failed on the old date-only row. Final build/device screenshot results follow below.

### Settings / Your data movie icons

The user clarified that the target is Settings / Your data. Both pages now include a shared **Your films** horizontal strip near the top. It reads the existing local journal, displays one small poster and English title per film, and opens that film's existing P07 journal when tapped. System/app Back returns to the originating Settings/Data page. Multiple viewing events remain one icon, including unknown-date events. The strip is hidden for an empty journal and disabled during an active data transfer. It does not populate the journal from the test catalogue or add accounts, playback or synchronization.

Additional changed source: `ui/SettingsScreens.kt` (shared saved-film strip), `ui/ClivuneApp.kt` (existing detail navigation callbacks), `UiCopy.kt`/`strings.xml` (English “Your films” label). Added `SettingsMovieIconsTest.kt`: each page displays a single actual poster for a film with two viewing events; tapping opens the film and Back returns to the same page. Fixture writes only the separate design-demo database. The first Settings test failed on the old page with no strip; final results are appended after on-device verification.

Final Settings/Data update: `assembleDebug testDebugUnitTest assembleDebugAndroidTest lintDebug` passed; 12 JVM tests and 0 Lint errors. Samsung SM-G991U1 was updated using `adb install -r`. **18/18 device tests passed**, including the two Settings/Data icon/navigation tests and the three persisted-list thumbnail tests, with prior catalogue/search/provider regressions. Normal user records were not reset or populated with fixture movies. Verification logs and final APK hash are in `verification/settings-icons/`. Full TalkBack/large-font/landscape regression and production poster licensing are not claimed by this change.

Normal-phone visual check: both Settings and Your data show the Your films strip and the saved Klara and the Sun cover. Your data displays one icon per saved film, independent of the number of viewing events. A manually entered film with no linked poster uses the title-placeholder cover rather than an unverified image. Raw screenshots `verification/settings-icons/phone-settings.png` and `phone-your-data.png` were inspected. The phone was left on Settings. No export, restore, delete or new viewing action was performed during this check.
