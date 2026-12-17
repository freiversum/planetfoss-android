// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package net.planetfoss.app.ui.events

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class EventDatesTest {
    @Test
    fun spansReadNaturally() {
        assertEquals("30.–31.01.2027", eventDates("2027-01-30", "2027-01-31", Locale.GERMANY).replace(" ", ""))
        assertEquals("31.01. – 01.02.2027", eventDates("2027-01-31", "2027-02-01", Locale.GERMANY))
        assertEquals("Jan 30, 2027", eventDates("2027-01-30", "2027-01-30", Locale.US))
    }

    @Test
    fun daysAndMonths() {
        assertEquals(45L, daysUntil("2027-01-31", LocalDate.parse("2026-12-17")))
        assertEquals("Januar 2027", monthHeading("2027-01-31", Locale.GERMANY))
    }

    @Test
    fun calendarSpanIsAllDayUtc() {
        val (from, to) = calendarSpan("2027-01-30", "2027-01-31")
        assertEquals(2 * 86_400_000L, to - from)
        assertEquals(0L, from % 86_400_000L)
    }

    @Test
    fun dayBadgeIsDayAndShortMonth() {
        assertEquals("30" to "Jan", dayBadge("2027-01-30", Locale.GERMANY))
        assertEquals("1" to "Mär", dayBadge("2027-03-01", Locale.GERMANY))
        assertEquals("27" to "Dec", dayBadge("2026-12-27", Locale.US))
    }

    @Test
    fun eventDayIsShort() {
        assertEquals("31.01.", eventDay("2027-01-31", Locale.GERMANY))
        assertEquals("31 Jan", eventDay("2027-01-31", Locale.US))
    }
}
