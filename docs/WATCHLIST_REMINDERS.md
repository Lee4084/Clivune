# Watchlist and movie-night reminders — 2026-12-11

Later update: [JustWatch native public-page search](JUSTWATCH_SEARCH.md) is now implemented in Debug. The external-only/unconfigured description below records the earlier handoff; the official partner adapter remains unconfigured.

Implemented in the existing Kotlin / Jetpack Compose app using Direction A, Midnight Motion. This is the user-authorized extension to the original P01–P14 design. The original three bottom navigation items remain Film wall / Diary / Recap. The new entry is on Film wall (“Plan your next film”) and Settings (“Watchlist”). All new interface copy is English, in values/watchlist.xml.

## Pages and interactions

| Entry | Implementation | Behavior |
| --- | --- | --- |
| P15 Watchlist | ui/WatchlistScreens.kt: WatchlistScreen | Separate film/reminder counts, next movie night card, All films / Reminders filter, poster list, empty state, Find a film. |
| P16 Film plan | WatchPlanScreen | Film cover/title/year/description, current reminder, change/remove reminder, Log viewing, remove plan confirmation, external JustWatch country search. |
| P04 Film confirmation | EditorScreens.kt: ConfirmScreen | Add to watchlist / Open in watchlist beside the existing Log viewing action. Does not create a viewing event. |
| Reminder dialog | ReminderDialog | Future local date/time, visible time zone, native Android date/time pickers, explicit save/cancel, native POST_NOTIFICATIONS permission request, denial/settings guidance, save failure and past-time validation. |
| Remove confirmation | WatchPlanScreen | Cancels the plan and its notification/alarm; existing viewing history is preserved. |
| Android notification | reminders/WatchReminders.kt | Local one-shot notification; tap opens the corresponding film plan. Public lock-screen text hides the film title. |
| Your data / restore | SettingsScreens.kt, BackupCodec.kt, ClivuneModal.kt | Counts and exports include watchlist. Replacement impact and reminder reset after restore are disclosed. |

Visuals use the existing theme, spacing, rounded panels, gradient primary button and Poster component. The electric glow is behind each poster, visible at edges, without tinting or filtering images. Plan detail uses a compact poster/title layout and switches to a vertical layout for narrow content or large font sizes. New screen transitions and glows are static; no persistent animation was added.

## Data and reminder rules

- Watch plans are independent of viewing events. Adding a film, setting a reminder, cancelling a reminder, or removing a plan never increases the watched-film or viewing count. Provider identity deduplicates plans; manual duplicates use title/year.
- Log viewing opens the existing date/rating/thought form. Only a successful commit of a new viewing removes its matching plan. Plan removal and journal saving share the same Room transaction. Cancelling the editor keeps the plan; unknown watched dates stay null. Rewatching remains an independent event.
- Room version 1→2 migration adds a separate watchlist table without clearing films, viewings or drafts. No destructive migration fallback is used. Local state retains image source identity and overview.
- JSON schema version 2 includes minimal watchlist metadata and reminder timestamps. Version 1 remains readable. Posters and descriptions are excluded from exported watchlist metadata. Imported plans are retained, but notification times are reset by replaceBackup; users explicitly set reminders again on the destination device. Restore replaces the watchlist as well as the journal; deleting all data removes both and cancels reminders.
- Reminders use AlarmManager.setAndAllowWhileIdle (inexact RTC), a NotificationChannel and the actual Android permission dialog on API 33+. No exact-alarm permission, foreground timer, custom system permission popup, account, server or push messaging is added. Android may delay delivery; the UI explains this.
- Timestamp and delivery checks suppress stale, cancelled and duplicate broadcasts. Changing/removing a reminder cancels its old alarm and notification. Reboot/package replacement/time change and normal app resume reconcile saved plans. Force-stopping an Android app can prevent reminders until it is opened again. Reboot/Doze/OEM battery limits were not physically verified in this change.

## Movie data sources

User confirmed there is no JustWatch partner authorization yet. No JustWatch catalogue, artwork, prices, streaming availability or plot text was scraped/imported, and no undocumented/private API or embedded credential was added. Existing local/Wikidata search remains active; the bundled catalogue remains 129 entries.

JustWatchLink builds an HTTPS external search URL for the explicitly displayed country (US, GB, CA, AU). The browser may show several same-name results; the UI asks users to check title/year. Opening it sends only the film title in the URL, and the privacy screen explains the external website policy. Clivune does not display fabricated streaming availability or claim that a browser lookup imported data.

PartnerFilmDetails / PartnerDetailsResult and UnconfiguredJustWatch define the future authorized boundary. The current adapter truthfully returns NotConfigured. Official partner API credentials, approved fields, country coverage, attribution and image rights must be established before actual data ingestion. Source: [JustWatch partner API](https://apis.justwatch.com/docs/api/) and [partner guide](https://apis.justwatch.com/docs/content_partner/).

The two additional suggested sources are not unrestricted reusable catalogues. Plex's ordinary terms grant personal, noncommercial access, not a general redistribution licence. Movies Anywhere's terms restrict automated extraction/database building; its OEM Title API documentation is not proof of unrestricted access. Neither was added as an app data provider. Sources: [Plex terms](https://www.plex.tv/about/privacy-legal/plex-terms-of-service/), [Movies Anywhere terms](https://moviesanywhere.com/terms-of-use), [OEM Title API](https://api.moviesanywhere.com/v1/title/docs/index.html).

## Changed and added files

Added (under app/src/main unless stated otherwise):

- java/com/example/clivune/core/Watchlist.kt
- java/com/example/clivune/data/WatchlistCodec.kt
- java/com/example/clivune/reminders/WatchReminders.kt
- java/com/example/clivune/ui/WatchlistScreens.kt
- java/com/example/clivune/catalog/JustWatchLink.kt
- res/values/watchlist.xml, res/drawable/ic_notification.xml
- app/src/test/java/com/example/clivune/core/WatchlistTest.kt
- app/src/androidTest/java/com/example/clivune/WatchlistIntegrationTest.kt
- app/src/androidTest/java/com/example/clivune/WatchlistFlowTest.kt
- app/src/androidTest/java/com/example/clivune/WatchReminderDeliveryTest.kt
- app/src/androidTest/java/com/example/clivune/WatchlistPreviewTest.kt
- docs/WATCHLIST_REMINDERS.md

Updated:

- MainActivity.kt, AndroidManifest.xml
- data/JournalDatabase.java, JournalRepository.kt, BackupCodec.kt
- ui/JournalViewModel.kt, ClivuneApp.kt, EditorScreens.kt, WallScreens.kt, SettingsScreens.kt, Components.kt, UiCopy.kt, ClivuneModal.kt
- res/values/strings.xml
- app/src/androidTest/java/com/example/clivune/JournalIntegrationTest.kt (version 2 expectations)
- README.md

## Verification

- Debug and instrumentation builds succeeded; all 22 JVM tests passed (including 6 watchlist rule tests).
- 38 selected deterministic Samsung instrumentation tests passed: 4 watchlist storage/migration/backup/link tests, 3 complete watchlist UI flows, 7 existing backup tests, 5 existing journal flows, 2 settings icon tests, 3 saved-thumbnail tests, 5 local-catalogue tests, 1 search UI test and 8 provider tests.
- Actual system permission denial and allowance were exercised through the Android permission dialog. Denial kept the reminder editor with settings guidance. Native date/time pickers were opened and cancelled; ordinary system back/cancel paths were checked.
- Opt-in WatchReminderDeliveryTest passed on Samsung: a real AlarmManager broadcast posted the notification, stored its delivery marker, suppressed a repeat delivery, opened MainActivity with the correct film via the notification PendingIntent, and removal cancelled the notification. Notification cancellation is asynchronous; the test waits for the OS result.
- Visually inspected physical Samsung screenshots at 360dp width: dark watchlist, dark film plan, reminder dialog, light watchlist, and 200% text for list/detail. The larger font reflows and scrolls; the primary footer remains reachable. Original font scale was 1.0 and restored after the check. Preview content uses original fictional cover art in the separate design-demo database. No new real poster assets were downloaded or bundled for this feature.
- Full manual TalkBack traversal, a real reboot, long Doze/battery restriction cases, every OEM, tablet layouts, and real SAF export/import through a chosen document provider were not newly verified. Backup format behavior is covered by instrumentation. No coverage percentage or complete release acceptance is claimed.

Evidence is local-only under docs/verification/watchlist/: build/test logs, watchlist-dark.png, plan-dark.png, reminder-dialog.png, watchlist-light.png, watchlist-200.png, plan-200.png, native-date.png, native-time.png, system-permission.png, permission-denied.png, and system-notification.png. Raw evidence and the private pre-upgrade safety backup are excluded from Git. Source was not pushed in this task.

Final installed APK hash, normal-data preservation check and final device state are recorded below.

- Installed Debug APK SHA-256: `aa9ea54ee744403e264e7c10017ae64c4e77794e7cbf5f4a4a1b9ea70c8683bb`.
- Physical device: Samsung, Android API 35, 1080×2400 / 360dp layout width. Final build, unit tests and lint succeeded. A final 7-test watchlist storage/UI smoke run passed after the last error-recovery change.
- Private pre-upgrade and post-upgrade snapshots have identical sorted film/viewing/draft row payload checksums. Personal record counts and checksums are omitted from this public report. Database version is 2.
- Demo reminders/plans were cleared after screenshots/tests. Phone was returned to the normal app with the user's real data. Global font scale verified restored to 1.0. Phone VPN and Edge Panel settings were not changed by this feature task. Notification permission is enabled after the actual allow/deny test; no personal reminders were created.
- Physical airplane-mode delivery and TalkBack traversal are not claimed as verified. The reminder implementation makes no network request. JustWatch partner access remains intentionally unconfigured; no new catalogue was imported from the three suggested commercial websites.
