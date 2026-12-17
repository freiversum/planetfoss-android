// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package net.planetfoss.app.ui

import net.planetfoss.app.ui.directory.matchesSource
import net.planetfoss.core.api.Source
import org.junit.Assert.assertEquals
import org.junit.Test

/** The source directory's search and chips (website /quellen/, 15.12.2026). */
class DirectorySearchTest {
    private val heise = Source("heise-online", "heise online", week = 12)
    private val kde = Source("kde-blogs", "KDE-Blogs", week = 0)

    @Test
    fun searchIgnoresCaseAccentsAndSeparators() {
        assertEquals(true, matchesSource(heise, "HEISE", false, false))
        assertEquals(true, matchesSource(heise, "heise-online", false, false))
        assertEquals(true, matchesSource(kde, "kde blogs", false, false))
        assertEquals(true, matchesSource(Source("nachbelichtet", "Süd Café"), "sud cafe", false, false))
        assertEquals(false, matchesSource(heise, "golem", false, false))
        assertEquals(true, matchesSource(heise, "  ", false, false))
    }

    @Test
    fun chipsNarrowTheList() {
        assertEquals(false, matchesSource(kde, "", false, true))
        assertEquals(true, matchesSource(heise, "", false, true))
        assertEquals(false, matchesSource(heise, "", true, false))
    }
}
