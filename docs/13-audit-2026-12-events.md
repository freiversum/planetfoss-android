# Audit: events and follow-up screens (2026-12-17)

Scope: everything new in 0.7.1/0.8.0 (events calendar, series page, event follows in Radar,
timeline cards) plus a pass over existing screens (Latest, Discover, source directory).
Method: QA build against live data on the Pixel 10 (dark and light), `uiautomator` dumps for
measurements, live API timing with `curl`, and the strings in `values/` and `values-de/`.
Lenses: PlanetFOSS CI (`Space`/`Radius` tokens, Space Grotesk / Inter / JetBrains Mono),
`unslop` for UI craft, `unslop:unslop` for text. Report only; no UI code was changed.

Mockup of the proposed fixes: [audit-2026-12-events-mockup.html](audit-2026-12-events-mockup.html).

Scale: **P1** wrong or misleading behaviour, fix before the 0.8.0 release; **P2** craft or
consistency, fix in 0.8.0 if cheap, else 0.8.1; **P3** polish.

## What works

- Calendar groups by month, cancelled entries are struck through, region chips filter, the
  open-series block lists expected windows. Light and dark contrast are fine; month headings
  and section titles use the accent consistently.
- Add to calendar opens the system editor without a new permission; follow and unfollow on
  the series page work (restart persistence not re-tested).
- Page margin is 16 dp everywhere on the new screens (measured 42 px at 2.63 px/dp).
- Back stack is sane: series → Termine → Entdecken → Aktuell → exit.

## Findings

### P1 – behaviour and logic

| # | Finding | Evidence | Fix |
|---|---|---|---|
| L1 | "Zur gleichen Zeit" / "Around the same time" is wrong. The server's `near` is the next three upcoming events of the same region, with no date window. | CCC (27.12.) lists 3.1., 16.1., 20.1.; open series Akademy (no date) lists January events. | Rename to "Weitere Termine in der Region" / "More in this region" (app-only, safe), or add a ±14-day window on the server and keep the name. Recommendation: rename now, window later. |
| L2 | Open series show different things in three places. Calendar: "erwartet: September 2027". Series page: only "Üblicherweise September". Radar: "Noch kein Termin bekannt". | Akademy followed on the phone; `events.open` carries the expected window, the series page and Radar ignore it. | Use one helper that prefers the expected window, then the usual month, then "Noch kein Termin bekannt". |
| L3 | Cold-cache `event/<slug>` is slow, the user sees only the loading state. | Live: akademy 5.1 s, easterhegg 16.1 s, guadec 1.1 s, `events?region=welt` 2.1 s; cached 0.07 s (TTL 600 s). Cause: `Site::search` inside `Events::seriesPage`. | Server: warm the cache from the existing 5-minute cron, TTL 1 h, limit the search. App: show head data (name, teaser, buttons) from the list row while the page loads. |
| L4 | Online filter has no explanation. API returns `events: 0` and two open series for `online`. | `curl …events?region=online`. | Keep "Keine Termine in dieser Region" but put the open series below it, and hide the region chip when it has neither. Needs a check that the empty state appears (the screenshot taken during loading still showed the old list under the spinner). |
| L5 | Event follows are invisible outside Radar: Settings → follows lists topics and sources only. Known item, now more visible because followed events change the Radar empty state (suggestion hints disappear once one event is followed). | Radar with only Akademy followed. | Add an "Events" group to the Settings follow list; keep the Radar hints while fewer than three follows exist. The empty-state text ("Tippe bei einem Thema oder einer Quelle auf die Glocke") should also name events. |

### P2 – design and CI

| # | Finding | Measured / seen | Fix |
|---|---|---|---|
| D1 | Region chips wrap: "Online" sits alone on a second row. Horizontal gap is 8 dp, vertical gap 16 dp. | 360 dp viewport: chips end at 890 px, Online at 42–261 px on row 2; row gap 43 px. | One horizontally scrolling row, or shorten padding so five chips fit. Vertical gap equals horizontal gap (8 dp) whichever you pick. |
| D2 | Calendar rows have no day anchor. The date sits in the mono sub-line (`27.-30.12.2026 · Hamburg`), so scanning for "what is this week" means reading every row. | Termine list, 6 rows per screen. | Leading date block (day number over month) like the website; keep the sub-line for place. Mockup A. |
| D3 | Meta style is inconsistent: dated rows use JetBrains Mono, open-series rows use Inter regular for "erwartet: …". | Dark and light screenshots. | Use `MetaStyle` for both. |
| D4 | Names differ by screen. List shows the series name ("Chaos Communication Congress"), the API sends "40. Chaos Communication Congress", the series page and `near` show the event title ("Bloggerkonferenz.de BarCamp 2027"). | `curl` vs. list. | Use the event title in lists and the series name only as the page title. |
| D5 | Series page: two-line title in the top bar leaves no gap to the "Nächster Termin" block. | CCC page, two-line title in the top bar. | Short title in the bar, full name as heading in the body with 24 dp below (mockup B). |
| D6 | Three buttons wrap unevenly (primary + Folgen on row 1, Webseite alone on row 2). "Folgen" is a text button here but a bell icon on topic and rubric pages. | CCC page. | Primary "Zum Kalender"; bell icon in the top bar (same as topics); "Webseite" as text link under the teaser. |
| D7 | Posts on the series page use the old item card (chips, star, bookmark, menu) while Latest uses the calm timeline card. | Akademy page. | Use the compact timeline card there too. |
| D8 | Radar event rows start at 85 px (32 dp) while the section heading starts at 42 px (16 dp): double padding from `ListItem` inside a padded column. | uiautomator bounds, Radar. | Zero the inner horizontal padding or drop the outer one; align with the heading. |
| D9 | 18 "erwartet" rows in a row at equal weight make a long tail with no structure. | Bottom of Termine list. | Group under one heading "Termin noch nicht bekannt · 18", sorted by expected month, month named in the row's trailing text. |
| D10 | The source directory's search field is 155 px (59 dp) tall, chips 80 px. Already reported by Christoph, still open. | Das Sonnensystem. | 48 dp field with `Radius.md`, 16 dp above and below. |

### P3 – polish

- Spinner overlay sits on top of the chips while a region reloads and the old list stays
  underneath. Dim the list instead, keep the chips tappable.
- "Heute" heading in the timeline starts at 118 px, aligned with the cards, but the dot rail
  sits at 68 px. Fine; keep.
- The tab bar hides while scrolling Termine; Discover and Latest do the same. Consistent, no change.

## Text audit (`unslop:unslop`, DE and EN)

Register: UI strings, labels and short messages. Findings only; wording below is a proposal.

| Key | Now (DE / EN) | Problem | Proposal (DE / EN) |
|---|---|---|---|
| `events_near` | Zur gleichen Zeit / Around the same time | claims a time window that does not exist (L1) | Weitere Termine in der Region / More in this region |
| `events_signals` | Auf dem Weg zum Termin / On the way to the date | metaphor, unclear what is listed | Neuigkeiten zum Termin / Updates for this date |
| `events_open` | Termin noch nicht bekannt / Date not announced yet | fine, but duplicates `events_no_date` | one string for both (Radar and page) |
| `events_no_date` | Noch kein Termin bekannt / No date announced yet | same meaning, different words | merge with `events_open` |
| `events_usual` | Üblicherweise %1$s / Usually %1$s | "usually" in German feels stiff; also replaced by the expected window (L2) | Meist im %1$s / Usually in %1$s |
| `events_add_calendar` | Zum Kalender hinzufügen / Add to calendar | long for a primary button | Zum Kalender / Add to calendar |
| `events_hint` | Konferenzen und Linux-Tage mit ihren Terminen | "mit ihren Terminen" repeats the title | Konferenzen und Linux-Tage / Conferences and Linux days |
| `events_none`, `events_no_calendar` | trailing period | short strings without period (UI rule) | drop the period |
| `events_signal_date` | Termin vormerken / Save the date | reads as a button | Termin angekündigt / Date announced |
| `events_upcoming` | Spätere Termine / Later dates | fine | keep |

Mixed German/English "Call for Papers" and "Programme" (British) are intentional; "Programm"
in DE is fine. Texts that come from the website (teasers, "Üblicherweise September") are the
owner's text and not rewritten here. The new strings contain no hype words, exclamation
marks or emoji.

## Plan

1. **0.8.0 blockers (one session, no server change):** L1 rename, L2 shared open-series
   label, L4 empty state, D1 chips, D3, D4, D5/D6 series page header, D8, text changes above.
   Tests: `EventDatesTest` for the label helper, light and dark screenshots on the Pixel 10.
2. **Server (planetfoss.net):** L3 cache warm-up and TTL, optional date window for `near`.
   Deploy test environment first, live after Christoph's go.
3. **0.8.0 remaining scope:** L5 Settings group, D2 date block, D7 timeline card, D9 grouping.
4. **Later (0.8.1):** D10 search field, P3 items.

Nothing is committed for this audit except this document and the mockup.
