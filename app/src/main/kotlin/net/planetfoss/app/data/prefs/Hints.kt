// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package net.planetfoss.app.data.prefs

/**
 * The coach marks of the app (docs/hints-and-header-mockup.html): keys, order and when one is due, in one place.
 * One at a time: a coach mark waits until those before it in [ORDER] are seen, and none comes before the first-start
 * assistant and the intro card in Latest are done.
 */
object Hints {
    /** The timeline icon in Latest's top bar. */
    const val TIMELINE = "timeline"

    /** Shown in this order, never two at once. */
    val ORDER = listOf(TIMELINE)

    fun due(settings: Settings, key: String): Boolean {
        if (!settings.loaded || !settings.setupDone || !settings.introClosed) return false
        if (key in settings.seenHints) return false
        return ORDER.takeWhile { it != key }.all { it in settings.seenHints }
    }
}
