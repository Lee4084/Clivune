# Overseas English display and search — 2026-12-09

The user requested English movie search and an English movie/poster page for the overseas first version, and confirmed: prefer a real English poster where available, retain the original where unavailable. This update changes display metadata; it does not claim all catalogue films are English-language productions.

## Implemented

- All 129 test-catalogue display titles and displayed metadata are English. Original Chinese titles, source metadata and searchable aliases remain in the packaged index. No private notes or manually entered film titles are translated.
- Search handles case, whitespace, punctuation and accent normalization. Examples: `Inception`, `Interstellar`, `Shawshank`, `Klara`, `Mr Poppers Penguins`. Chinese aliases still match the same source ID and stable UUID.
- Existing imported amj51 journal/draft metadata is refreshed in memory on load. Movie/event IDs, dates, favorites, ratings, notes and timestamps are preserved. Manual films are left unchanged. No separate viewing event or duplicate film is created by changing display language.
- Provider selection remains a local Debug snapshot. The Release Wikidata adapter now prefers an English label/description and retains the Chinese label as a search alias; it does not display a Chinese description as English or fabricate a translation when English data is absent. No new service was connected.
- New scripts provide a curated English glossary and reproducible localisation. An import with missing glossary entries fails before replacing the prior catalogue; this requires review rather than silently publishing new untranslated titles.

## Poster policy and observations

Existing Inception, The Shawshank Redemption, and Klara and the Sun images were visually inspected and already have English printed titles. They were retained unchanged. Four public Interstellar poster candidates on amj51 were inspected; all were Chinese editions. A real English theatrical poster was obtained from:

- Source page: https://en.wikipedia.org/wiki/Interstellar_(film)
- Original image: https://upload.wikimedia.org/wikipedia/en/b/bc/Interstellar_film_poster.jpg

The original English image replaces `app/src/debug/assets/site-test/posters/556462.jpg`. Its origin/language and verification are recorded in the catalogue and `scripts/site_poster_overrides.json`. No image text was overlaid, recolored, inpainted or generated. Image rendering remains a separate opaque layer above the halo, with no tint/filter/blend. Other unreviewed posters remain their original images; this is **not** a claim that all 129 covers are English. Debug testing use does not establish production poster licensing.

## Metadata limits

The glossary includes working English translations for source titles without a verified English release name. Those are explicitly tagged `display_translation_pending_verification` in the index; the four visually checked printed English poster titles are tagged `verified_against_poster_title`. These tags are not legal/official title verification. Source release years and film identity may be inaccurate and were not silently corrected by this localisation.

Region/genre/runtime/release-date facts are translated when clear. Unverified actor/director name romanizations and untranslated long descriptions are retained in `sourceOverview`, rather than inventing English identities or showing Chinese data as English. Four test-film synopses are short English translations/summaries; other movies explicitly say an English synopsis is unavailable. This snapshot is not a release-quality worldwide movie database.

## Changed files

- Added: `scripts/site_english_titles.json`, `scripts/localize_site_catalog.py`, `scripts/site_poster_overrides.json`, this report and verification artifacts.
- Modified: Debug catalogue JSON and Interstellar image; `scripts/import_site_test_catalog.py`; `catalog/SiteTestCatalog.kt`; `catalog/WikidataCatalog.kt`; `ui/JournalViewModel.kt`; `res/values/strings.xml`; `SiteTestCatalogTest.kt`, `SiteSearchUiTest.kt`, `CatalogTest.kt`.
- Source image and original site data remain test-only Debug assets. No Release poster assets were added.

## Verification

Pending final build/device results below. No measured coverage percentage and no production release approval.

### Final verification

- `assembleDebug testDebugUnitTest assembleDebugAndroidTest lintDebug`: passed. 12 JVM tests, 0 failures; Lint 0 errors. Final source log: `verification/english/build-lint.log`.
- Samsung SM-G991U1: updated Debug APK installed with `adb install -r`; **13/13 device tests passed** (5 local catalogue/localisation tests, 1 real image search→confirmation UI flow in the isolated test journal, 7 provider/selection regressions). The UI selector was changed from text to image content description because the English query and English result title are now identical; both nodes correctly contain “Inception”. No app behavior was relaxed to accommodate the test.
- Tests cover English title/detail output for all 129 catalogue records; common English queries and Chinese aliases; punctuation/case normalization; preservation of existing imported identity/favorite/timestamps; manual film preservation; backup identity; all packaged poster decoding; actual thumbnail and confirmation image semantics.
- APK inspection confirmed 129 English display titles and a byte-for-byte match with the new Interstellar English poster asset. No complete real online catalogue, official-title verification for all entries, or production rights approval is claimed. No measured 80% coverage claim.
- Final APK/hash is recorded in `verification/english/apk.json`. No manual viewing record was saved during the screenshot check; private journal data was preserved.

Manual normal-phone check after installation: searching `Interstellar` displayed its English title and real poster thumbnail, then opening the result displayed the unchanged English poster, English title and English factual text/summary. The observed movie-page text contained no Chinese. Raw screenshots: `verification/english/phone-english-search.png` and `phone-english-confirm.png`; UI XML is alongside them. These screenshots were visually inspected. The phone was left on the English Interstellar confirmation page, with no viewing saved. This is not a full font-scale, landscape, TalkBack or all-129-poster-language visual audit.
