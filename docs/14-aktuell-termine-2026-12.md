# Events on Latest (0.8.0, plan)

Status: plan and mockup, nothing built. Mockup: `aktuell-termine-2026-12-mockup.html`.

## Why

The calendar sits in Discover (top group since the audit) and in Radar ("Next events"). Latest, the tab people
open first, says nothing about events. A person who never opens Discover or Radar never finds the calendar.

## Proposal (variant A, one line)

One slim card on Latest, between the logbook banner and the timeline. It scrolls away with the list and takes no
fixed space.

- Content: date block (day, three-letter month, same as the calendar rows), series name, dates and distance
  ("30.–31.01. · in 44 days"), a chevron. A tap opens the *Events* screen (not the series page): the line is the entry
  to the calendar, the series page is one tap further.
- Which event: from `home` of the events answer, the strip the website's front page shows (`default_for` carries the
  content languages). A followed series with a date wins; among equals the nearest start.
- When it shows: next start within 60 days, or still running (`end` today or later), or a followed series with a
  date. Cancelled dates never. Otherwise no line, Latest looks as it does today.
- States: within seven days the distance is set in the accent colour ("tomorrow", "today"); while it runs, "runs until
  31.01." replaces the day count; a followed series carries the bell.
- No new request: `FeedRepository.eventsOrCached(null)` is already cached for the calendar and Radar. Offline it shows
  the cached line.
- Setting: *Settings → Appearance → Events on Latest* (on by default), so the line can be switched off.
- Accessibility: one `Role.Button` with the content description "Events, FOSDEM, 30 to 31 January, in 44 days".
- Tablet: same card, capped at `ContentMaxWidth`, above the timeline column.

Variant B (up to three cards side by side, scrolling sideways) is in the mockup for comparison: more choice, but a
second horizontal row above the timeline. Not recommended.

## Work

1. `LatestEvent` selection as a pure function in `events/` (inputs: answer, followed slugs, content language, today)
   with unit tests: window, running event, followed wins, cancelled, no date, language.
2. Composable `EventLine` in `ItemListScreen` (Latest only), data from a small flow in the existing view model.
3. Setting `eventsOnLatest` in `SettingsRepository` and the Appearance page, DE + EN strings
   (`latest_events_*`, `events_running_until`, `events_tomorrow`, `events_today`).
4. Pixel 10 check: dark and light, line present and absent, followed series, running event, offline, TalkBack.
5. CHANGELOG `[Unreleased]`, README screenshot list unchanged.

Effort: about half a day including tests. No server change.

## Open decisions

- E1: variant A (one line) or B (cards). Recommendation: **A**.
- E2: opens the Events list (recommended) or the series page of the shown event.
- E3: window of 60 days as decided for D1, or shorter (30). Recommendation: keep 60; the strip is quiet and an
  event two months out is worth knowing about.
