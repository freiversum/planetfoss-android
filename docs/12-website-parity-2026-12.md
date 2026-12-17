# Website parity, December 2026

Status: 0.7.1 part (B1–B6, compact timeline card = D2) built 2026-12-17, checked in the emulator and on the Pixel 10, not released; C items open. Mockups: `website-parity-2026-12-mockup.html` (German).

Scope: what changed on planetfoss.net since app 0.7.0 (2026-12-06), from the website's `CHANGELOG.md` and code.

## A. Already in the app through the API (no work)

Longer excerpts and large images for linuxnews.de, a bundle's stand-in preferring a large image, the topic
*Market Share*, bundling on direct links and across languages, DE and EN editions counted as one source, the
comparison and origin fixes for topics, comet ranking, the four-source rule for routine releases, the new sources
(LinuxPULSE, filtered BleepingComputer, CNX Software, heise).

## B. App only (data is already there)

| # | Website | App today | Change | Size |
|---|---|---|---|---|
| B1 | Timeline dot in the rubric colour, dot before the rubric in the grid | grey ring; coloured name only | `Timeline.kt` `AxisRow`, `Cards.kt` `GridCard` with `rubricColor()` | S |
| B2 | Star button gold from one reader's star, own star filled | grey outline; count only in the source line | `StarButton`: golden outline when `stars.count(item) > 0` | S |
| B3 | Videos show their rubric instead of "Video" | topic, rubric and "Video" chip | drop the chip when there is a rubric; ▶ also on cards without a thumbnail | S |
| B4 | Calmer timeline entries (no dark button backgrounds, menu only on hover) | full card: excerpt, chips, three buttons | compact card on the axis; save and share by long press (variant, see mockup) | M |
| B5 | Source search, chip "posts in 7 days" | filter "can be supported" only | search field and second chip in `SourcesScreen` (`week` is in the answer) | S |
| B6 | Renamed sources keep working: **followed** ones | a followed source keeps the old slug | the follow check's `source/<old>` answer carries the new slug: rewrite the stored one | S |

B5: no DE/EN chip – the content language in the top bar already filters the directory.

## C. Needs the website's API first

Order as usual: website (test environment, then live), then app release.

### C1 Events (the large item)

The website has a calendar with 45+ series, a landing page per series, the user's own selection on the front page,
ICS subscriptions and a submission form. The app has none of it and `AppApi` has no endpoint.

API (new, built on `Events`):

- `GET /api/app/v1/events?ui=&region=` → `{ events: [{slug, name, start, end, place, region, state, teaser, kind}],
  home: [{slug, name, start, end, place, cancelled, expected, home: ["de","en"]}] }` (`upcoming`, `homeList`)
- `GET /api/app/v1/event/<slug>?lang=&ui=` → head, next and past dates, posts and videos, signals
  (CfP, save the date, programme, cancelled) as `seriesPage` returns them

App:

- *Events* screen under Discover: by month, chips All · DACH · Europe · World · Online.
- Series page: next date, "Add to calendar" (`Intent.ACTION_INSERT` on `CalendarContract`, no permission),
  follow, website, posts.
- Followed series: a fourth follow kind `event`, listed in Radar with the distance ("in 10 days"). Stored on the
  phone only, like the website keeps them in the browser.
- Latest: one line with the next three events (variant A in the mockup), or nothing there (variant B).
- "Submit an event" and the ICS subscription open the website in the browser.
- Cache for offline use, like Discover.
- Later, only if wanted: a reminder notification a week before a followed event.

### C2 Timeline with videos

`Home2::timeline` includes videos; the app's timeline is built from `home`, which filters `is_video = 0`.
New `GET /api/app/v1/timeline?lang=&ui=&before=<ts>-<id>` mirroring `Home2::timeline` (cursor, seven days).

### C3 Timeline compass

Already in the backlog (side sheet from a second top-bar icon). The website counts posts per hour over the whole
window (`Site::hourlyCounts`), not over the loaded cards: the timeline answer of C2 should carry `hours`.
Rubric filter and "only my Radar" come with it.

### C4 Community filters

The rubric *Community & Events* has chips All · Events · Projects & people · Scene: `rubric/community?facet=`.

### C5 Search order

The website sorts by relevance or newest and limits the period in the database. The app filters its 60 hits
locally; "Newest" needs `search?sort=new` to be honest (otherwise it only sorts the 60 most relevant).

### C6 Renamed hidden sources

A hidden source is never requested, so the app never learns its new slug and it silently reappears. `sources` should
carry `old_slugs`; the app then rewrites the hidden entry when the directory loads.

## Not for the app

Pager above lists (the app scrolls on), Dark Reader lock, OpenSearch and SEO, statistics and CRM, the event
submission form (browser link instead), source luminosity (not public yet – `/api/leuchtkraft` answers 404;
revisit once it is), the new ad slots `tl_stream`/`tl_side` (nothing booked), comet as footer of the supernova
card and the weekly review as a link (the app's "Rising" row and teaser card already do this job).

## Suggested order

1. **0.7.1**: B1, B2, B3, B5, B6 (followed sources) – small, no server work.
2. **0.8.0**: C1 events (API first).
3. **0.9.0**: C2 + C3 timeline, B4 if chosen; C4 and C5 along the way.

## Open decisions

- D1: events on Latest – A (one line) or B (only Discover and Radar). Recommendation: **A**, only when the next
  event is at most 60 days away or a series is followed.
- D2: timeline cards – full (as today) or compact. Recommendation: **compact**.

Checking: server work needs the website's test environment (up on 2026-12-17); app screens against it or
`tools/fixture-server.py`.
