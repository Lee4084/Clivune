# Clivune Android implementation

Design baseline: the complete archive was extracted to `/Users/mac/Desktop/UI设计图库/projects/clivune/` and read in the requested order. Direction A — Midnight Motion. The HTML is reference material only; the app is Kotlin/Compose.

## Running

Normal launch uses an empty private journal and the one-page welcome. No network permission, credentials, commercial posters or seeded user records are included. Debug-only fictional preview uses a separate Room database and separate DataStore:

```sh
adb shell am start -f 0x10008000 -n com.example.clivune/.MainActivity --ez demo true --es page P02
```

`page` can be P01–P14. P04/P05/P07/P08 have a suitable fictional film/event selected. The debug preview starts in November 2026; normal operation uses the actual device month/date. Release ignores preview extras. For screenshots, stop the Activity before switching the preview page. Preview state is real local demo state; saves and deletes change the demo database.

## Files and architecture

- `core/Journal.kt`: immutable Film, Viewing, Draft, preferences, filters, monthly aggregation, validation, identity migration and fictional fixtures.
- `data/JournalDatabase.java`: Room database and DAO, foreign-key relationship between film and viewing rows; one persisted draft.
- `data/JournalRepository.kt`: stream validation before a transactional journal commit, DataStore settings, separate demo storage.
- `data/BackupCodec.kt`: strict versioned streaming JSON reader/writer; bounds, identity/relationship validation, no artwork/synopsis/draft export.
- `catalog/CatalogProvider.kt`: replaceable search boundary; fictional adapter in explicit debug preview, unavailable adapter otherwise. No successful online service is simulated.
- `ui/JournalViewModel.kt`: lifecycle state, cancellable debounced search, debounced persisted draft, serialized local mutations and error feedback.
- `ui/ClivuneApp.kt`: route history, main tabs, draft guards, SAF callbacks and Sharesheet.
- `ui/Components.kt`: tokens-based controls, cards, external halo, independent image slot and original geometric title covers.
- `ui/ClivuneModal.kt`: M01–M10 and variants; reduced-motion dialogs.
- `ui/*Screens.kt`: page families detailed below.
- `ui/RecapRenderer.kt`: a shared bitmap for preview/save/share, with only month/counts/optional top film titles and personal ratings.
- `ui/theme/*`: exact dark/light palette and Android sans-serif fallback (licensed Manrope files were not supplied).
- `res/values/strings.xml`: all UI_COPY keys plus handoff layout names and explicit pending-service/policy/contact notices; film/viewing plurals and individual weekday resources.
- Manifest and XML: no account/network/storage permission requests, disabled automatic backup/transfer rules and narrowly scoped FileProvider.

The Java Room declarations use the Room annotation processor, avoiding adding a second Kotlin compiler plugin to the existing AGP built-in Kotlin project. Rows carry validated serialized domain fields; the film/viewing key relationship and replacement commit are enforced in SQLite. Preferences use DataStore rather than journal state snapshots.

## Page entry and interaction map

| ID | Compose entry | Primary paths |
|---|---|---|
| P01 | `WelcomeScreen` | Start → P02; Privacy → local P14; works offline |
| P02 | `WallScreen` | Live local title/period/rating/favorite filtering; Carousel/Grid/List; M01; draft resume; film → P07; Add → P03 |
| P03 | `SearchScreen` | Debounced fictional lookup in demo; explicit service pending in normal app; year validation; candidate → P04; manual → P06; correction suppresses manual |
| P04 | `ConfirmScreen` | Check title/year; existing history → P07; Log → P05; identity correction → M06 |
| P05 | `EditorScreen` | Native DatePicker, nullable date/rating, optional details, counters and validation; keyboard-aware save footer; M02/M03; atomic save → P07 |
| P06 | `ManualScreen` | Title/year validation and text cover; duplicate → M05; new → P05; edit title updates only the Film and returns P07 |
| P07 | `FilmJournalScreen` | Separate viewing events, favorite, log again, options for correction/title/delete; pending restore poster action remains service unavailable until provider approval |
| P08 | `MemoryScreen` | One stored event, sparse/null state, edit original event or confirm delete; private text never sent to recap renderer |
| P09 | `RecapScreen` | M07 month, exact derived counts/latest monthly ratings/mood sample, film and viewing drilldown, empty-month sharing disabled |
| P10 | `RecapCardScreen` | Square/Story, titles off by default; same rendered bitmap shown and output; SAF PNG creation or Android Sharesheet |
| P11 | `DiaryScreen` | Monday-first calendar/day details or timeline; M07; M10 undated entries; selected-date/unknown-date Add seeds |
| P12 | `DataScreen` | JSON export sensitivity warning, SAF restore and validation → M08; cache/delete → M09; backup timestamp only after successful write |
| P13 | `SettingsScreen` | Persisted System/Light/Dark and Reduce motion; data → P12; Privacy/Credits/Help → P14 |
| P14 | `InfoScreen` | Three local information variants; unavailable privacy/support URLs are disabled with explicit pending notices; no fake TMDB endorsement |

Route strings live in `ClivuneApp` (`P07:<film UUID>`, `P08:<viewing UUID>`, `P14:<section>`). Android Back uses the route history. A bounded page-keyed SaveableStateHolder preserves searches and scroll positions; filter state survives recreation. New creation flows and journal replacement/clear reset their relevant saved UI state. Saving removes the temporary creation/editing flow so Back cannot resubmit it. IME receives system Back first. Main navigation has exactly Film wall / Diary / Recap.

## Modal entry and behavior map

| ID | `ClivuneModal` kind | Entry / effect |
|---|---|---|
| M01 | `M01` | P02 Filters; draft filter changes until Apply; Reset; Cancel leaves active query unchanged |
| M02 | `M02Leave`, `M02New`, `M02Conflict`, `M02Changed`, `M02MissingFilm`, `M02MissingEntry` | Exit, start another, affected identity/destructive action, stale edit or missing identity. Explicit resume/keep/discard/load-current/save-new/reselect paths; conflict cannot keep a draft and continue destructive work |
| M03 | `M03` | Same film and known date for a new event; show latest matching summary; View existing preserves draft or Save another |
| M04 | `M04V`, `M04F` | Delete one event or all film events, including final-viewing warning; no silent deduplication or undo claim |
| M05 | `M05` | Same normalized manual title/year; explicitly select existing candidate with year/count/date, or keep separate; edit-title offers no merge shortcut |
| M06 | `M06` | Source/target identity and affected counts; preserve all event UUIDs, OR favorites and combine existing identity only on confirmation |
| M07 | `M07` | Year/month chooser from diary/recap; future months disabled |
| M08 | `M08`, `M08Empty` | Validated SAF backup with source/current counts and replacement warning; second empty-backup confirmation |
| M09 | `M09Export`, `M09Cache`, `M09Delete` | Sensitive backup notice, clear derived cache, or clear journal/draft/settings; external exported files remain |
| M10 | `M10` | Separate undated event list, memory drilldown and Add with null date |

`Options` is the film action menu, not an additional product page. Modal Back/outside dismissal cancels. The normal sheet is draggable; Reduce motion uses an immediate dialog with the same actions. Artwork/halo is static in all settings.

## Product invariants

- All screens derive from one immutable journal snapshot, persisted in Room. No page maintains separate counts.
- Event ordering: watched date descending, unknown last, then creation time and UUID. Filters group by film after restricting dates; latest rating qualifies the film and all its period events contribute to the count.
- Same-day duplicates are allowed only after M03. A fixed viewing UUID makes retry idempotent. Editing retains event identity.
- Unknown dates stay null and do not enter any monthly calendar/recap.
- Local input, future dates, 1–5 ratings, Unicode lengths, 10,000-event limit, strict backup schema and the 256 MiB streaming bound are checked before journal replacement.
- Restore validation happens before the Room transaction; malformed/cancelled imports do not modify the journal. Online identities are marked pendingRestore. No automatic poster fetching occurs.
- Halo is the bottom sibling of the opaque clipped 2:3 poster viewport. `Image` uses `ContentScale.Fit` and no filter/tint/blend/overlay. The geometric fallback is original Compose drawing, not copied commercial art.
- Recap bitmap cannot receive notes, companions, synopsis, mood or poster data through its rendering paths. Titles default off per P10 entry.

## Business confirmation still required

Data provider and commercial/API costs; credential/proxy architecture and budget; image/metadata storage, backup, caching, removal and attribution terms; authorized poster delivery; exact official provider branding/notice; licensed fonts if Manrope is desired; privacy policy URL and support contact; trademark and store copy; production signing/Play policy and OEM transfer validation. No provider approval, poster license or publishing readiness is implied by this implementation.

## Interpretations retained for review

The older PRD's selected “B” refers to the product proposal, while the current explicit visual approval and design handoff specify A. The implementation uses A. Conflicting contain/crop poster guidance is resolved to full image Fit, consistent with the requirement to preserve authorized poster art. Carousel is added alongside Grid/List as explicitly confirmed in the later handoff. No product rules were added.
