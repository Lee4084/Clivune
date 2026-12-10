# Online movie search — 2026-12-08

This change supersedes the previous reports' statements that normal film search always returns Unavailable. Previous UI acceptance and screenshot reports remain historical evidence, not acceptance of this change.

## Result and usage

Normal launch now queries Wikidata. Add film → search an English or Chinese title → optionally filter release year → select the result → check its title/year and factual description → log a viewing. Existing viewing records remain local; selecting the same Wikidata entity resolves to the existing film. Wall search also matches the stored Chinese alternate title. Manual entry remains available on network failures or when no film is found.

The English UI remains unchanged in language. English titles are preferred; Chinese titles and available English/Chinese descriptions are included. These are community-provided brief factual descriptions, **not full plot summaries or machine translations**. Missing descriptions are displayed as unavailable. Search inspects at most 20 candidates per query language and follows bounded film subclass relations; it is not a complete movie catalogue. Earliest supplied publication year is used and can differ from a local theatrical release year. No claims of exhaustive recall or translation completeness.

## Source decision

- https://amj51.com/index.html: inspected public responses and robots.txt only. One request returned HTTP 200 but did not expose usable page markup to the inspection; another returned 403. No authenticated endpoints, access controls, playback resources, or rate limits were bypassed. A reusable public metadata API and redistribution terms were not established. No site catalogue was copied into the APK.
- Wikidata structured data is CC0: https://www.wikidata.org/wiki/Wikidata:Licensing . API: https://www.mediawiki.org/wiki/Wikibase/API . This integration uses only entity labels, descriptions and claims. No Wikipedia article text, images or posters.
- TMDB is a stronger candidate for full plot summaries and movie-specific coverage, but requires the project owner's API registration and applicable terms/attribution: https://developer.themoviedb.org/docs/faq . It is not configured or called by this build. No credentials are embedded.

## Boundaries and safeguards

HTTPS only, fixed wikidata.org API hostname; URL-encoded title input; no query text/private journal logging. Requests use a named User-Agent and maxlag=5. Responses are bounded to 2 MB, entity ids validated, film types verified through P31/P279, deprecated claims ignored, traversal bounded. No posters are fetched. Loading, no results, protocol errors, offline and throttling map to the existing UI states. HTTP 429 triggers a 30-second in-process backoff; cached successful results remain available. Query debounce/cancellation and a 30-second overall search timeout prevent stale results; successful results have a bounded in-memory five-minute cache (16 search terms), not a bundled movie database. Cache disappears with the process.

New source `wikidata` is accepted by local journal and backup validation. Stable UUIDs derive from the entity ID; source/provider ID maintain the existing one-film/multiple-viewings identity rule. Backups retain identity/title/year/alternate title, but do not include provider descriptions, as before. Automatic description refresh after restore is not implemented by this update; descriptions are not recovered from the exported backup. Existing manual films are not silently matched: use the existing match flow.

Search sends the entered title and the device's IP address to Wikimedia. Viewing dates, ratings, thoughts, companions and private notes are never sent. Search screen and Data & credits/Privacy explain this. Source links open the system browser only on user action. The final app privacy policy URL remains a business release gate.

## Files

Added:
- app/src/main/java/com/example/clivune/catalog/WikidataCatalog.kt
- app/src/main/java/com/example/clivune/catalog/FilmSelectionState.kt
- app/src/androidTest/java/com/example/clivune/CatalogTest.kt
- app/src/androidTest/java/com/example/clivune/LiveCatalogTest.kt (network check, opt in with `-e liveCatalog true`)
- docs/ONLINE_SEARCH.md

Modified:
- app/src/main/AndroidManifest.xml — INTERNET and HTTPS-only policy
- app/src/main/java/com/example/clivune/catalog/CatalogProvider.kt — remove unavailable-only adapter
- app/src/main/java/com/example/clivune/core/Journal.kt — validate Wikidata identity; match alternate titles on wall
- app/src/main/java/com/example/clivune/ui/JournalViewModel.kt — live adapter and bounded query time
- app/src/main/java/com/example/clivune/ui/ClivuneApp.kt — retain provider descriptions through film selection and saved screen state
- app/src/main/java/com/example/clivune/ui/EditorScreens.kt — live-data notice, confirmation source
- app/src/main/java/com/example/clivune/ui/Components.kt — provider credit/source browser action
- app/src/main/java/com/example/clivune/ui/WallScreens.kt — saved factual description and source
- app/src/main/java/com/example/clivune/ui/SettingsScreens.kt — provider/privacy information
- app/src/main/java/com/example/clivune/ui/UiCopy.kt
- app/src/main/res/values/strings.xml
- README.md
- docs/CHANGED_FILES.md

## Verification

See the appended command and device results below. This change has no measured coverage percentage; do not infer 80% coverage from passing tests.

### Final results (2026-12-08)

- `assembleDebug testDebugUnitTest assembleDebugAndroidTest lintDebug`: **PASS**, final log `verification/online-search/build.log`. 12 JVM tests passed; Lint 0 errors / 24 warnings. This includes the final 429 backoff implementation. The earlier first Lint run caught resource access through LocalContext; it was fixed with stringResource and rechecked.
- Final emulator instrumentation: see the description-state regression addendum below. The earlier run passed **13/13** (`CatalogTest` 6 + `JournalIntegrationTest` 7). Covers film/non-film classification, bilingual metadata, year filtering, blank input, malformed and network error mapping, cancellation, film subclasses, identity/cache, Wikidata validation/backup round-trip and throttle backoff; existing backup/Room tests also passed. Test fixtures use injected responses and are not evidence of live network availability.
- Live network check: **partial / not accepted**. With emulator direct networking, request returned Offline. Initially Wi-Fi was disconnected; after connecting AndroidWifi, direct HTTPS still failed. Host Mac uses an existing system HTTP proxy. With the emulator configured to use that same host proxy for testing, **real English `Inception` returned Wikidata Q25188, year 2010**. The subsequent real Chinese `盗梦空间` request returned **HTTP 429 RateLimited**; the combined live test therefore failed. See `verification/online-search/live-network.log`. The live test failure was not changed into a pass or replaced with demo content. No claim of successful Chinese live search, ordinary-network reliability or exhaustive coverage.
- HTTP 429 then motivated an additional failing test (two outgoing requests instead of one), followed by a 30-second backoff fix and the final 13-test passing run. See `backoff-before-fix.log` and `device-tests.log`.
- Live verification is opt-in: `adb shell am instrument -w -e class com.example.clivune.LiveCatalogTest -e liveCatalog true com.example.clivune.test/androidx.test.runner.AndroidJUnitRunner`. It needs a reachable source and may fail due to network conditions or throttling. It must not be treated as a deterministic offline unit test.
- No Samsung phone was connected during this update. This APK has **not** been installed or verified on the user's phone. It was installed on the Android 15 ATD emulator. APK hash: `verification/online-search/apk-sha256.json`.
- The proxy was only emulator test configuration, never added to app source or the APK. Direct network availability and full plot-summary data remain unresolved. A project-owned, reachable metadata service with approved credentials/terms is needed before promising a stable production search experience. Commercial posters remain excluded. The former app's broad visual/accessibility acceptance does not automatically cover these new notices/source links; full TalkBack/font-scale regression was not repeated.

### Description-state regression and final UI check

Manual live UI inspection found that the existing film-selection route serialized candidates with the minimal backup format. Thus the search result had a description but the confirmation screen dropped it. Added `FilmSelectionState` for local saved screen state, and changed ClivuneApp to use it; exported backups remain deliberately minimal. A regression test now checks description preservation, backward compatibility with minimal state, and omission from exported metadata. Final instrumentation after this fix: **14/14 passed** (CatalogTest 7 + JournalIntegrationTest 7); final JVM tests **12/12 passed**, final build and Lint **passed**. `verification/online-search/build.log`, `device-tests.log` and `apk-sha256.json` refer to this final APK.

On the final APK, a fresh real query for `Inception` with release year `2010` returned the actual film. Selecting it retained the English and Chinese description on the confirmation screen. This used the emulator test proxy as above. Raw screenshots were visually inspected: `P03-final.png` and `P04-final.png`; `ui-flow.json` and XML files record the observed UI text. Source/confirmation layout is readable in the tested 360dp, font-scale 1.0 light theme. No commercial poster was added: the displayed cover is the existing title placeholder. This inspection does not establish dark-theme, large-font or full TalkBack acceptance for the new content. No viewing was saved during this manual UI check.

## Correction after site/legacy inspection — 2026-12-09

The site's public catalogue is technically readable in the current Mac environment. The previous 403 observations did not establish that the site cannot provide metadata or poster URLs. A fresh homepage response was HTTP 200 with `Content-Encoding: zstd` (12,567 compressed bytes); decoding the response produced 73,622 bytes of HTML with film links, image URLs and the public search form. Reading compressed bytes directly as UTF-8 explains the absence of recognizable markup in that inspection path; HTTP 403 remains a separate, request-dependent observation.

Read-only probes using normal public URLs:
- `https://amj51.com/index.html`: 200; decoded title and HTML catalogue present.
- `https://amj51.com/vodsearch/-------------.html?wd=盗梦空间`: 200; search-result page title present and 24 distinct detail links in the returned HTML. This link count includes any surrounding recommendations; it is not a verified count of matching films.
- `https://amj51.com/voddetail/822535.html`: 200; detail page has images and a `pk-synopsis` section.
- A single homepage poster URL was checked with HEAD only: 200, `image/jpeg`, Content-Length 55705. This establishes resource availability for that sample, not successful Android rendering or poster licensing. No poster was imported into Clivune.

Legacy code was found at `/Users/mac/Desktop/vidbento/VidBentoV2/tools/import_saved_catalog.py`. This particular importer reads user-saved HTML and existing local poster files from `../网站素材`, copies covers to `app/src/main/res/drawable-nodpi`, and generates SiteCatalog.kt. Its existing JSON contains 107 records (45 marked as movies), and the project has 107 `site_*` cover resources. This establishes that the located old version bundles imported metadata/images; it does not establish that every prior version used only static data or that it implements live full-site search.

Current Clivune still queries Wikidata and renders original/title placeholders. It does not contain an amj51 HTML search adapter, imported SiteCatalog, a poster-URL field, or a remote poster-loading implementation. The missing site covers in Clivune therefore come from this integration boundary, not proof that the website's resources stopped working. No app source, image assets, provider selection or APK was changed during this diagnostic check. Original product restrictions on importing commercial posters remain unchanged.
