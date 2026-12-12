# Local-first online movie search testing — 2026-12-11

Normal Debug search now uses the 129-entry local catalogue first. Only an actual local miss invokes Wikidata; a local hit makes no online metadata request. Search results explicitly identify Local catalogue results or Online results · Wikidata. Empty, offline, unavailable, rate-limited and protocol errors keep their separate meanings. Fictional design previews remain isolated. No movie/video playback or download service was added.

Online metadata is English and source/provider IDs continue through selection, Room storage, drafts and the existing minimal backup format. No private viewing dates, ratings, thoughts, companions or notes are sent. The existing 400ms debounce, cancellation, 30-second search timeout and provider backoff apply. A real API test uncovered shared `mul` movie labels (for example Titanic) being discarded by the old English-label-only parser; this is now covered by a regression test and parsed correctly.

Debug-only online posters resolve the exact Wikidata ID to its English Wikipedia page, verify the summary's wikibase_item matches that ID, and fetch the thumbnail only from HTTPS upload.wikimedia.org. They use separate opaque image layers, with no tint/blend/filter. Downloaded bytes stay in private cache, bounded by response size, decoded dimensions and disk/memory cache budgets; Clear image cache clears this online cache. No poster URL is added to backup files. If an online image cannot be loaded, the existing title placeholder remains; the app does not claim image download success. No new poster assets were bundled, no image rights or production licensing is asserted, and remote poster loading is guarded by BuildConfig.DEBUG.

Privacy/search notices now describe query and online poster requests to Wikidata/Wikipedia/Wikimedia and the connection/IP information received by those services. Local matches remain offline. This updates the earlier Debug-only-offline statements in other historical reports.

## Files

Added: catalog/FallbackCatalog.kt, catalog/OnlinePosters.kt, test/core/FallbackCatalogTest.kt, androidTest/LiveFallbackTest.kt, this report.

Updated: CatalogProvider search origin, SiteTestCatalog local origin, WikidataCatalog origin/shared-name parsing/User-Agent, JournalViewModel provider composition, Components online image loading, JournalRepository cache clearing, EditorScreens result labels, UiCopy, main/debug English strings and the provider regression tests.

## Test plan and conditions

Deterministic unit tests verify no network on local hits, fallback on a genuine miss, query/year propagation, truthful remote failures and cancellation. Provider fixtures test shared multilingual labels. Opt-in LiveFallbackTest verifies Titanic (1997), Avatar (2009), and The Matrix (1999) are absent from the bundled catalogue before requesting real online metadata and decoding actual downloaded posters. It does not add them to the journal.

Initial direct Samsung test returned RateLimited. A first proxy-assisted test then returned Empty, exposing the shared-label parser bug rather than missing movie data. The fix was built before retesting. The test proxy is the Mac's existing 127.0.0.1:7897 connection, temporarily exposed via adb reverse to phone loopback port 17897; no proxy is compiled into the APK. Phone original proxy was null and will be restored after testing.

Final results and screenshots are recorded below. No coverage percentage or production acceptance is inferred from passing deterministic tests.

## Verified results

- `assembleDebug testDebugUnitTest assembleDebugAndroidTest lintDebug`: BUILD SUCCESSFUL. All 16 JVM tests passed; all 19 selected deterministic Samsung instrumentation tests passed.
- Opt-in live instrumentation: OK (1 test covering three movies). Each movie was first confirmed absent from the bundled catalogue, then returned by the real online provider, with its actual remote poster decoded: Titanic (1997), Q44578, 259×386; Avatar (2009), Q24871, 250×370; The Matrix (1999), Q83495, 260×376.
- Live success required the temporary accessible-network proxy. The same phone's direct request returned RateLimited after the parser fix. Ordinary direct-network stability is therefore **not accepted**; offline/error states are covered by deterministic fixtures, not a physical airplane-mode test.
- Manual Samsung UI: entering Titanic and release year 1997 displayed Online results · Wikidata, English metadata and the actual poster. Tapping the result opened Film confirmation with the same title/year/description/poster. Screenshots were visually inspected: no clipping at this device size, the poster remains untinted and the glow appears around the card edge. Other screen sizes and accessibility combinations were not reaccepted in this change.
- No Log viewing/Save action was performed in the normal journal. Existing personal records were retained. The temporary global proxy was deleted, verified `null`, and adb reverse port 17897 removed after screenshots.
- Latest Debug APK was installed on Samsung. SHA-256: `e049b03fbc96f8cd4c15f8157c1d0df4e1004e25d90faca95c4828f34cbc3ce7`.

Evidence (local, ignored by Git): `docs/verification/live-fallback/phone-online-search.png`, `phone-online-confirm.png`, their hierarchy XML, `accessible-network.log`, `direct-network.log`, `regressions.log`, and `build-lint.log`.

The bundled catalogue remains 129 entries. Online search is an additional lookup, not automatic bulk import, and coverage is limited by Wikidata. Its English descriptions are short metadata descriptions, not full plot synopses. Poster licensing, production image/data provider terms and attribution, and the hosted privacy-policy URL still require business confirmation before release. No production poster authorization is implied by this Debug verification.

## User-network recheck

After the user enabled their network, repeated the opt-in live test twice without configuring any proxy (global http_proxy remained null). Online poster disk cache was removed before the first run so cached images would not be mistaken for a new successful download. Both runs stopped at Titanic metadata with SearchState.Offline, after approximately 15 seconds; no online result or new poster success was established. Android reported a validated Wi-Fi default network and ping to www.wikidata.org succeeded twice, which proves basic reachability but not successful HTTPS API access. The precise transport failure remains unresolved; this does not establish that the phone has no internet. Normal app was reopened afterwards, and no journal entries were changed. Evidence: user-network.log and user-network-retry.log in the ignored verification folder.

## Transport diagnosis after user confirmed no VPN

Added opt-in NetworkDiagnosticsTest (public fixed requests, no diary access or network setting changes). On the same Samsung, same current network, inside the app process:

- DNS succeeded for example.com, www.wikidata.org, en.wikipedia.org and upload.wikimedia.org in 51–67ms.
- TCP to www.wikidata.org:443 connected in 128ms.
- TLS handshake to www.wikidata.org:443 failed after 15,179ms with SocketTimeoutException: Read timed out, before HTTP.
- HTTPS example.com returned HTTP 200 in 1,069ms, confirming working general HTTPS in this app.
- Wikidata homepage, exact public Titanic search API, and English Wikipedia Titanic summary all timed out in approximately 15 seconds without an HTTP response.

This localizes the observed failure to secure connectivity to the Wikimedia services, before query parsing, film filtering or JSON parsing. It does not identify which router, carrier, filtering system or remote server caused it. No VPN requirement, invalid credentials, API rate limit or certificate validation failure is established by this result. DNS resolution and TCP success alone do not prove HTTPS usability. The diagnostic JUnit run completes successfully as a report collector; that is not successful online search acceptance.

Production classification corrected: SocketTimeoutException and SSLException now map to Unavailable instead of incorrectly claiming the phone is offline. Provider regression assertions cover both cases. Public UI remains the established English copy “Film search is unavailable right now.” Evidence: network-phases.log and network-diagnostics-result.log under the ignored verification folder.

The corrected Debug APK was installed and reopened on the Samsung. All 16 JVM tests and all 8 provider instrumentation tests passed, including timeout/TLS classification assertions. Full build and lint output is archived as network-fix-build.log; provider results as network-classification-regression.log. This correction improves the error classification; it does not make the unreachable remote services reachable.

## User-enabled VPN retest — successful

After the user enabled their phone VPN, repeated LiveFallbackTest without adding a global proxy or adb reverse. Global http_proxy remained null. Removed only the app's online poster cache before starting so downloaded images were fresh. The opt-in test passed in 49.419 seconds: Titanic (1997), Q44578, 259×386; Avatar (2009), Q24871, 250×370; The Matrix (1999), Q83495, 260×376. Each was first asserted absent from the local catalogue, then returned with real online metadata and a newly downloaded decoded poster. No journal records were added or changed. Evidence: user-vpn-live.log and user-vpn-posters.log under the ignored verification folder.

This verifies the user's current VPN route can access the required services; it does not establish every VPN works or that direct-network connectivity has recovered. The user's VPN setting was left unchanged.
