# Public movie-page extraction feasibility — 2026-12-11

Subsequent implementation: [JustWatch live search and poster loading](JUSTWATCH_SEARCH.md) now runs in the Debug app. The findings below record the initial source investigation.

The user asked whether JustWatch, Plex and Movies Anywhere could technically supply public movie metadata and poster URLs without applying for an official API key. This task tested public HTML and its JSON-LD, rather than treating partner authorization as a prerequisite for a technical feasibility check.

## Live samples

All three detail pages and all three corresponding images returned HTTP 200, using ordinary unauthenticated requests from the Mac's currently accessible network. No account, API key, captured session, private endpoint, CAPTCHA bypass or media playback extraction was used.

| Website | Public sample | Actual extracted metadata | Downloaded image |
| --- | --- | --- | --- |
| JustWatch | https://www.justwatch.com/us/movie/titanic-1997 | Titanic, 1997-12-18, James Cameron, 194 min, Drama/Romance, PG-13, actor names, description field present | JPEG 718×1024; images.justwatch.com |
| Plex | https://watch.plex.tv/movie/the-dark-knight-2008-1 | The Dark Knight, 2008-07-16, Christopher Nolan, 152 min, Action/Crime/Thriller/Drama, PG-13, actor names, description field present | JPEG 960×1440; images.plex.tv |
| Movies Anywhere | https://moviesanywhere.com/movie/the-dark-knight | The Dark Knight, 2008, release date 2008-7-18, Christopher Nolan, PG-13, actor names, description field present; HTML also shows runtime 2 h 32 m | JPEG 2000×3000; images.moviesanywhere.com |

Movie JSON-LD in public HTML was sufficient for these samples; no undocumented web API was necessary. JustWatch's image field references a separate ImageObject by @id and must be resolved inside @graph. Plex's director is a single object rather than an array, and its ISO 8601 duration uses a seconds component (9120S). Movies Anywhere's poster is in Movie.image; og:image is a different landscape hero image and should not be blindly used as the poster.

The Plex watch-free URL is primarily a marketing page. Its links lead to watch.plex.tv/movie-database, which links to public year indexes such as /movie-database/2008 and then movie detail pages. Movies Anywhere's public home page also includes detail-page links. Index presence is not proof of complete catalogue coverage or working live keyword search.

An important match hazard was observed: JustWatch /us/movie/titanic is a 1996 production directed by Rob Lieberman, while the 1997 James Cameron film is /us/movie/titanic-1997. A title-only guessed slug can silently return a different film. Importers need year, title and preferably cross-provider IDs; release-date differences between sites should not overwrite viewing dates.

## Local evidence

docs/verification/source-probes/ contains the inspection parser, reduced metadata JSON and the three poster samples. The parser records description presence and character count, not a copy of the full protected synopsis. Images were decoded/viewed and dimensions checked. These local files are excluded from Git and were not added to app assets or the production catalogue. No phone settings or app data were changed by this source investigation.

## Limits and next implementation boundary

This verifies one movie page per site at the time of testing. It does not establish full-site crawling, anonymous live search, complete title coverage, ongoing hotlink availability, a numerical request limit or access from every phone/network. It also does not grant redistribution rights or override website terms. Prior authorization/licensing concerns and demonstrated technical extractability are separate findings.

A subsequent development adapter can parse public Movie JSON-LD, normalize title/year/director/cast/runtime/genres, resolve an actual portrait poster, retain source URL and provenance, and use bounded caching and explicit no-result/network errors. It should stop on access denial/rate limiting, preserve independent viewing events and dates, and keep production poster/data rights status visible to the developer. Nothing in this investigation claims online search or a new catalogue has already been installed in Clivune.

For a next technical prototype, JustWatch offers rich structured fields in the tested English page; Plex is also viable and has an observable year-index path. Movies Anywhere is a viable supplemental parser. That priority is an engineering inference from these samples, not a measured all-site comparison or a recommendation for unlicensed commercial redistribution.
