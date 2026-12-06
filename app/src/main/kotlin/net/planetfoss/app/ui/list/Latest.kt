// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package net.planetfoss.app.ui.list

import net.planetfoss.core.api.Comet
import net.planetfoss.core.api.ContentLang
import net.planetfoss.core.api.LogbookTeaser
import net.planetfoss.core.api.OrbitTopic
import net.planetfoss.core.api.Item
import net.planetfoss.core.api.Supernova
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Rules of the Latest tab (docs/09-latest-tab.md): what stands on top and where the logbook goes. Pure functions,
 * so they are tested without Compose.
 */
object Latest {
    val Berlin: ZoneId = ZoneId.of("Europe/Berlin")

    /** The logbook appears at 6:00 Berlin time and covers the 24 hours before. */
    fun logbookAt(day: String): Instant? =
        runCatching { LocalDate.parse(day).atTime(6, 0).atZone(Berlin).toInstant() }.getOrNull()

    /**
     * D-L3: the entry stands on top as a card while it is today's, unread and it is not yet noon; afterwards it is a
     * marker at its 6:00 between the posts.
     */
    fun logbookAsCard(t: LogbookTeaser?, read: String, now: ZonedDateTime = ZonedDateTime.now(Berlin)): Boolean {
        if (t == null || t.day == read) return false
        val here = now.withZoneSameInstant(Berlin)
        return here.toLocalDate().toString() == t.day && here.hour < 12
    }

    /** Where the logbook marker goes: before the first post that is not newer than 6:00; null when it would not sit between posts. */
    fun logbookIndex(published: List<Instant>, at: Instant): Int? =
        published.indexOfFirst { !it.isAfter(at) }.takeIf { it > 0 }

    /** D-L4: burning supernovas, newest first – the first as the big card, the others compact. */
    fun burning(novas: List<Supernova>): List<Supernova> = novas.filter { it.burning }.sortedByDescending { it.ignitedAt }

    /**
     * The stream below the burning supernovas: without their posts, which stand in the supernova card on top (or in the
     * situation beside the list) – as the website leaves the band's posts out of “Latest”. A post counts by its topic or
     * as one of the card's reports (24.11.2026: Ladybird stood in the card and twice more in the stream).
     */
    fun withoutNovaPosts(items: List<Item>, burning: List<Supernova>): List<Item> {
        if (burning.isEmpty()) return items
        val keys = burning.map { it.key }.toSet()
        val ids = burning.flatMap { n -> n.reports.map { it.id } }.toSet()
        return items.filter { it.topic?.key !in keys && it.id !in ids }
    }

    /** Supernovas of the last seven days that no longer burn: the chip row “This week in the sky”. */
    fun cooled(novas: List<Supernova>): List<Supernova> = novas.filterNot { it.burning }.sortedByDescending { it.ignitedAt }

    /**
     * “Rising”: comets of the last 24 hours first, then the orbit topics; nothing twice and nothing that already
     * stands on top as a burning supernova.
     */
    fun rising(comets: List<Comet>, orbit: List<OrbitTopic>, burning: List<Supernova>): List<OrbitTopic> {
        val taken = burning.map { it.key }.toMutableSet()
        val out = mutableListOf<OrbitTopic>()
        comets.forEach { c -> if (taken.add(c.key)) out += OrbitTopic(c.key, c.label, supernova = false, status = "komet") }
        orbit.forEach { o -> if (taken.add(o.key)) out += o }
        return out
    }

    /** One line of the timeline (website 2.0, Zeitstrahl): a day head, a post, a supernova or comet block, or the new-since line. */
    sealed interface Entry {
        data class Day(val date: LocalDate) : Entry
        data class Post(val item: Item) : Entry
        data class Nova(val nova: Supernova, val at: Instant) : Entry
        data class Rising(val comet: Comet, val at: Instant) : Entry
        data object NewSince : Entry
    }

    /**
     * The timeline: newest first; a burning supernova and a comet are one block each at the time of their newest post
     * (website 2.0, decided 6.12.2026), their posts do not stand again on their own. Day heads where the Berlin date changes;
     * the new-since line before the first post not newer than [since] – only when something newer stands above it.
     */
    fun timeline(items: List<Item>, burning: List<Supernova>, comets: List<Comet>, since: Long? = null): List<Entry> {
        val novaKeys = burning.map { it.key }.toSet()
        val novaIds = burning.flatMap { n -> n.reports.map { it.id } }.toSet()
        val rising = comets.filter { it.key !in novaKeys }
        val cometKeys = rising.map { it.key }.toSet()
        val cometIds = rising.flatMap { c -> c.reports.map { it.id } }.toSet()
        val blocks = burning.map { n -> Entry.Nova(n, n.reports.maxOfOrNull { it.publishedAt } ?: n.ignitedAt) } +
            rising.map { c -> Entry.Rising(c, c.reports.maxOfOrNull { it.publishedAt } ?: c.lastAt) }
        val posts = items.filter { it.topic?.key !in novaKeys && it.topic?.key !in cometKeys && it.id !in novaIds && it.id !in cometIds }
            .map { it.publishedAt to (Entry.Post(it) as Entry) }
        val timed = (posts + blocks.map { b -> (if (b is Entry.Nova) b.at else (b as Entry.Rising).at) to b })
            .sortedByDescending { it.first }
        val out = mutableListOf<Entry>()
        var day: LocalDate? = null
        var newDone = since == null
        timed.forEachIndexed { i, (at, e) ->
            if (!newDone && e is Entry.Post && at.toEpochMilli() <= since!!) {
                newDone = true
                if (i > 0) out += Entry.NewSince
            }
            val d = at.atZone(Berlin).toLocalDate()
            if (d != day) { day = d; out += Entry.Day(d) }
            out += e
        }
        return out
    }

    /**
     * D-L2: a supernova without a report in the chosen content language still shows, with a note. Returns the language
     * the reports are in ("en" or "de") when none is in [lang]; null when there is nothing to say.
     */
    fun otherLanguageOnly(nova: Supernova, lang: ContentLang): String? {
        val want = when (lang) {
            ContentLang.DE -> "de"
            ContentLang.EN -> "en"
            else -> return null
        }
        if (nova.reports.isEmpty() || nova.reports.any { it.lang == want }) return null
        return if (want == "de") "en" else "de"
    }
}
