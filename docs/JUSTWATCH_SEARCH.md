# JustWatch online search and posters — 2026-12-11

Implemented the user's requested native movie search using public JustWatch pages, without an API key, account, private endpoint or bulk catalogue import. This supersedes the earlier external-link-only implementation. The optional official partner interface remains unconfigured; it is separate from this public-page adapter.

## User-visible behavior

- Existing Debug local catalogue (129 entries) is checked first. An actual local miss now queries JustWatch's public US English search page. Fictional previews remain isolated; Release still uses Wikidata and does not enable commercial remote posters pending production review.
- Results show “Top film matches · JustWatch (US)”, real title/year and a downloaded poster when available. Search is debounced, cancellable and year-filtered. JustWatch's public page returns a limited initial connection (five titles in the observed responses), which may contain TV shows. Only movies with usable detail URLs are shown. This is not a complete/all-title search guarantee.
- Opening a film loads its public detail page on demand: synopsis, director, runtime, genres and cast. Cast expands explicitly. A real loading state, retry and unavailable-details message are shown. Title/year may still be saved if additional details fail. Web entities such as &amp;rsquo; are decoded into readable text; scripts/ads/players from the page are not executed.
- The existing viewing editor and Watchlist work with these films. No viewing event is created just by searching or opening a result. Saving a viewing or adding a watch plan stores public display metadata in private Room storage. Unknown watched dates stay null, repeated viewings remain independent, and one stable film identity is retained per JustWatch tm ID. Refreshing public facts preserves favorites, original IDs, plans and private viewing history.
- Posters stay in the existing independent, untinted image layer. The glow remains behind the card. Images preserve aspect ratio; missing/failed images use the existing title placeholder.

## Storage and size

- No new movie/poster assets, full catalogue, third-party SDK or parser dependency were bundled. Search responses are transient; eight recent search terms/results can be reused in memory for five minutes. Complete HTML is not stored in the journal.
- Selected metadata is small JSON attached to existing Room film/watch-plan/draft payloads; no Room schema change was needed beyond the previously deployed version 2. Screen state also retains details. Raw image bytes are never written into database rows.
- JustWatch JPEG cache: private cache/justwatch-posters; at most 24,000,000 bytes, oldest images evicted on download; sampled decoded bitmaps at most 360×540, memory LRU at most 4 MB. Per image response cap 4 MB; HTML response cap 5 MB after decompression; oversized/invalid images are rejected. Writes use temporary files and replacement. Clear image cache removes the JustWatch cache. Existing other-provider caches are separate.
- Export remains the existing minimal version 2 backup format: provider identity, title/year and private journal data. Public synopsis, structured facts, poster URLs and image bytes are excluded. Minimal restored JustWatch films can resolve a poster again through a fresh exact provider-ID match. The extra public facts are intentionally not backup content. New JustWatch source values require this or a later compatible app version to restore.

## Parser and transport

JustWatchCatalog parses only the matched searchTitles connection inside the page's Nuxt/Apollo state. It validates the echoed search query, follows its edge/node references, ignores TV shows and footer/recommendation records, and derives a stable UUID from the tm ID. It never guesses a slug from the title. A real Matrix response contained a 2004 same-name item with no fullPath; this is skipped without discarding the valid 1999 film. Missing overall page structure is an error, not a fabricated no-result response.

Details use public Movie JSON-LD, verify exact source page, title and release year, resolve ImageObject references, and decode text entities. Selected facts and source paths/URLs are retained locally. This does not retrieve playback streams, trailers or downloads.

Requests use HTTPS, an identified Clivune User-Agent/contact email, English preference, bounded decompression, connection/read timeouts, serialized transport and explicit cancellation checks. Only www.justwatch.com pages and images.justwatch.com portrait locations are accepted; credentials, custom ports, traversal-like page paths and arbitrary hosts are rejected. Automatic redirects are disabled. HTTP denial/rate-limit responses are surfaced; there is no CAPTCHA/session/proxy bypass. HTTP 429 backs off transport across pages/images and the provider. Website structure, availability and limits can change.

Privacy copy now discloses search text, selected public film-page requests, poster downloads and IP/connection exposure to JustWatch. Ratings, dates, notes, companions and reminders are not put into requests. Current native online/poster integration is a Debug test implementation, not production licensing approval. The user's present phone VPN route was used for live verification; direct connectivity without it was not tested here.

## Files and entry points

Added:

- catalog/JustWatchCatalog.kt — public search/detail parser and bounded transport; JustWatchUrls validates page/image locations.
- catalog/JustWatchPosters.kt — bounded download, decode, memory/disk cache and cache clearing.
- data/FilmMetadataCodec.kt — local public metadata encoding, distinct from exported backups.
- res/values/justwatch.xml — new English copy.
- androidTest/JustWatchCatalogTest.kt — parser, identity, wrong-year, unlinked hits, text entities, error/backoff/cancellation and URL-policy fixtures.
- androidTest/JustWatchStorageTest.kt — Room/draft/watchlist metadata, minimal backup and real bitmap/cache-bound checks.
- androidTest/LiveJustWatchTest.kt — opt-in real search/details/fresh images for three unbundled films.
- androidTest/LiveJustWatchUiTest.kt — opt-in real UI search → poster/details → Watchlist → recreate → unknown-date viewing, restricted to design-demo.db for writes.
- docs/JUSTWATCH_SEARCH.md.

Updated:

- core/Journal.kt, core/Watchlist.kt — structured facts and JustWatch identity validation; safe public-metadata enrichment.
- data/JournalRepository.kt, data/BackupCodec.kt, data/WatchlistCodec.kt; catalog/FilmSelectionState.kt — retain local facts while keeping exports minimal.
- ui/JournalViewModel.kt, ClivuneApp.kt — provider composition, on-demand details and selected metadata persistence.
- ui/EditorScreens.kt, Components.kt, WallScreens.kt, WatchlistScreens.kt, SettingsScreens.kt, UiCopy.kt — result/source labels, image loading, loading/error/retry and film facts.
- catalog/JustWatchLink.kt — comment clarifies external link helper vs native adapter.
- test/core/WatchlistTest.kt — enrichment retains original identity/favorite/reminder and independent unknown-date events.
- README.md, docs/WATCHLIST_REMINDERS.md, docs/SOURCE_FEASIBILITY.md — current behavior and links to this report.

All Java/Kotlin paths above are relative to app/src/main/java/com/example/clivune unless a test/resource path is specified.

## Verification

- Real JustWatch search/details/fresh poster test passed (one test, three films confirmed absent from the local snapshot): Titanic (1997), tm191110, James Cameron, 194 min; Avatar (2009), tm135853, James Cameron, 162 min; The Matrix (1999), tm10, Lilly/Lana Wachowski, 136 min. All three decoded posters were 359×512.
- A second real UI test passed: actual downloaded poster, loaded director/runtime, Watchlist persistence after Activity recreation, then saved viewing with null watched date and retained structured facts. All writes were in the isolated design-demo database and were cleaned afterwards.
- Before the final text-entity fix, 47 deterministic device tests passed, plus 23 JVM tests and full build/lint. The additional text-entity regression is included in the final verification recorded below. A screenshot check caught the raw &amp;rsquo; issue rather than accepting the earlier image as final.
- Cache fixtures verify existing oversized old cache entries are evicted, repeated image loads reuse cache, clearing removes it, decoding is bounded, and exported backups contain no image URL or synopsis.
- Tests do not establish full JustWatch catalogue coverage, stable unrestricted scraping, every network/country, live rate-limit behavior under load, new TalkBack acceptance, or a production licence. No full coverage percentage is claimed. Production rights/attribution and hosted Clivune privacy policy remain unresolved business items.

Local evidence lives under docs/verification/justwatch-live/ (excluded from Git): builds/tests, real network logs, search and detail screenshots, and private pre/post safety snapshots. No code was pushed in this task. Final checks, package size/hash and normal-data preservation follow below.

- Final `assembleDebug assembleDebugAndroidTest testDebugUnitTest lintDebug`: BUILD SUCCESSFUL. All 23 JVM tests passed. After the text-entity fix, 48 selected deterministic phone tests passed (8 JustWatch parser/error/URL fixtures, 2 storage/cache fixtures and the prior 38 regressions). One interrupted USB-disconnected run was repeated after reconnection; the completed run is the one reported.
- Final real UI test passed again in 5.435 seconds on Samsung Android API 35. No normal journal writes were performed; test writes were isolated and cleaned in design-demo.db. Live three-film test passed in 8.797 seconds after the unlinked Matrix hit fix. These are two opt-in JUnit cases, not a claim of exhaustive live coverage.
- Existing installed APK before this change: 44,801,971 bytes. Final Debug APK: 44,834,791 bytes. Growth: 32,820 bytes (about 32.1 KiB); no new movie images bundled. SHA-256: `8fe9b24ea2b825b681c3c0e96a866153e099867b0ce78710ebe00eb2c9dae324`.
- Normal private pre/post snapshots have identical sorted film/viewing/draft/watchlist row payload hashes. Personal record counts and checksums are omitted from this public report.
- Current normal app search/confirmation was also checked manually. Screenshot artifacts: search.png (actual JustWatch title/year/poster), details-poster.png (independent untinted image/glow), details-facts.png (director/runtime/genres/source). The initial screenshot exposed the HTML entity issue and was replaced after correction. Phone is left in the normal app's genuine JustWatch result flow, without saving a new personal record.
- No network/proxy, VPN, font-scale, Edge Panel, notification permission or account setting was changed in this source-integration task. The source website's commercial poster/description redistribution rights and a production provider strategy remain unconfirmed; current enablement is Debug-only. Test logs and private evidence remain excluded from Git.

## Poster fill follow-up

At the user's request, both shared image renderers in ui/Components.kt (Poster and PosterThumbnail) now use centered ContentScale.Crop to fill their rounded 2:3 viewports instead of fitting the complete image with letterboxing. This applies across wall, Watchlist, confirmation/detail, diary and saved-film thumbnails. Source images keep their aspect ratio; overflow is cropped. The independent untinted image layer, rounded clip, frame and background halo remain in place.

assembleDebug and lintDebug passed. The update was installed on the connected Samsung after USB reconnection. Actual wall cards (Tenzing, The Hunger Games, Avatar), Tenzing detail and Settings thumbnails were visually inspected; they fill the image viewport without the previous fit-induced top/bottom gaps. Normal journal content was unchanged by installation; no viewing or plan was added/deleted by this visual fix. Screenshots/build output: docs/verification/poster-fill/. No new tests were added for the two reversible presentation-attribute changes.
