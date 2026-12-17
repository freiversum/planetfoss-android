// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package net.planetfoss.app.ui.events

import net.planetfoss.core.api.ContentLang
import net.planetfoss.core.api.EventRow
import net.planetfoss.core.api.EventsAnswer
import net.planetfoss.core.api.HomeEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class LatestEventTest {
    private val today = LocalDate.parse("2026-12-17")

    private fun row(slug: String, start: String, end: String = start, cancelled: Boolean = false) =
        EventRow(slug = slug, name = slug.uppercase(), title = slug, start = start, end = end, cancelled = cancelled)

    private fun home(slug: String, vararg langs: String) = HomeEvent(slug = slug, name = slug, defaultFor = langs.toList())

    private fun answer(rows: List<EventRow>, strip: List<HomeEvent>) = EventsAnswer(events = rows, home = strip)

    @Test
    fun nearestOnTheStripWithinSixtyDays() {
        val a = answer(listOf(row("fosdem", "2027-01-30"), row("ccc", "2026-12-27")), listOf(home("fosdem", "de", "en"), home("ccc", "de", "en")))
        assertEquals("ccc", pickLatestEvent(a, emptySet(), ContentLang.ALL, today)?.slug)
    }

    @Test
    fun nothingBeyondTheWindow() {
        val a = answer(listOf(row("later", "2027-03-01")), listOf(home("later", "de")))
        assertNull(pickLatestEvent(a, emptySet(), ContentLang.DE, today))
    }

    @Test
    fun followedWinsAndIgnoresTheWindow() {
        val a = answer(listOf(row("ccc", "2026-12-27"), row("akademy", "2027-09-04")), listOf(home("ccc", "de")))
        val e = pickLatestEvent(a, setOf("akademy"), ContentLang.DE, today)
        assertEquals("akademy", e?.slug)
        assertEquals(true, e?.followed)
    }

    @Test
    fun runningEventCountsUntilItsEnd() {
        val a = answer(listOf(row("ccc", "2026-12-15", "2026-12-18")), listOf(home("ccc", "de")))
        assertEquals("ccc", pickLatestEvent(a, emptySet(), ContentLang.ALL, today)?.slug)
        assertNull(pickLatestEvent(a, emptySet(), ContentLang.ALL, LocalDate.parse("2026-12-19")))
    }

    @Test
    fun cancelledNeverCounts() {
        val a = answer(listOf(row("ccc", "2026-12-27", cancelled = true)), listOf(home("ccc", "de")))
        assertNull(pickLatestEvent(a, emptySet(), ContentLang.ALL, today))
        assertNull(pickLatestEvent(a, setOf("ccc"), ContentLang.ALL, today))
    }

    @Test
    fun stripFollowsTheContentLanguage() {
        val a = answer(listOf(row("de-only", "2026-12-20"), row("en-only", "2026-12-21")), listOf(home("de-only", "de"), home("en-only", "en")))
        assertEquals("de-only", pickLatestEvent(a, emptySet(), ContentLang.DE, today)?.slug)
        assertEquals("en-only", pickLatestEvent(a, emptySet(), ContentLang.EN, today)?.slug)
    }

    @Test
    fun seriesOffTheStripStayOut() {
        val a = answer(listOf(row("small", "2026-12-20")), emptyList())
        assertNull(pickLatestEvent(a, emptySet(), ContentLang.ALL, today))
    }
}
