// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package net.planetfoss.app.ui.events

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** “30–31 Jan 2027”, “29 Dec 2026 – 1 Jan 2027” or “30 Jan 2027” for one day; [start] and [end] are YYYY-MM-DD. */
internal fun eventDates(start: String, end: String, locale: Locale): String {
    val a = LocalDate.parse(start)
    val b = runCatching { LocalDate.parse(end) }.getOrDefault(a)
    val full = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
    if (b <= a) return full.format(a)
    val day = DateTimeFormatter.ofPattern("d.", locale)
    val dayMonth = DateTimeFormatter.ofPattern(if (locale.language == "de") "dd.MM." else "d MMM", locale)
    return when {
        a.year == b.year && a.month == b.month -> (if (locale.language == "de") day.format(a) else a.dayOfMonth.toString()) + "–" + full.format(b)
        a.year == b.year -> dayMonth.format(a) + " – " + full.format(b)
        else -> full.format(a) + " – " + full.format(b)
    }
}

/** The month a date falls in, as a heading (“January 2027”). */
internal fun monthHeading(start: String, locale: Locale): String =
    YearMonth.from(LocalDate.parse(start)).atDay(1).format(DateTimeFormatter.ofPattern("LLLL yyyy", locale))

/** The day number and a three-letter month for the date block of a row: (“30”, “Jan”). */
internal fun dayBadge(start: String, locale: Locale): Pair<String, String> {
    val d = LocalDate.parse(start)
    return d.dayOfMonth.toString() to d.format(DateTimeFormatter.ofPattern("LLLL", locale)).take(3)
}

/** Days from [today] to [start]: 0 = today, negative = it began already. */
internal fun daysUntil(start: String, today: LocalDate): Long = java.time.temporal.ChronoUnit.DAYS.between(today, LocalDate.parse(start))

/** An all-day entry for the calendar app: begin = midnight UTC of the first day, end = midnight UTC after the last day. */
internal fun calendarSpan(start: String, end: String): Pair<Long, Long> {
    val a = LocalDate.parse(start)
    val b = runCatching { LocalDate.parse(end) }.getOrDefault(a).let { if (it < a) a else it }
    return a.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() to b.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
}

/** A single day for “runs until …”: “31.01.” or “31 Jan”. */
internal fun eventDay(date: String, locale: Locale): String =
    LocalDate.parse(date).format(DateTimeFormatter.ofPattern(if (locale.language == "de") "dd.MM." else "d MMM", locale))
