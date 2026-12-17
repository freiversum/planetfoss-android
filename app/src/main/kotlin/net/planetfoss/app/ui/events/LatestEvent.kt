// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package net.planetfoss.app.ui.events

import net.planetfoss.core.api.ContentLang
import net.planetfoss.core.api.EventRow
import net.planetfoss.core.api.EventsAnswer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.planetfoss.app.R
import net.planetfoss.app.ui.theme.MetaStyle
import net.planetfoss.app.ui.theme.Radius
import net.planetfoss.app.ui.theme.Space
import java.time.LocalDate

/** The one event Latest points to: the next date of a series, [followed] when the user follows the series. */
data class LatestEvent(val slug: String, val name: String, val start: String, val end: String, val followed: Boolean)

/** How far ahead an event is worth a line on Latest. */
internal const val LATEST_WINDOW_DAYS = 60L

/**
 * The event line on Latest (docs/14-aktuell-termine-2026-12.md): a followed series with a date wins, otherwise the nearest
 * date of the series on the website's front-page strip for the content language ([EventsAnswer.home]). Only dates starting
 * within [LATEST_WINDOW_DAYS] or running today count (a followed series counts at any distance); cancelled dates and dates
 * in the past never do. null = no line.
 */
internal fun pickLatestEvent(answer: EventsAnswer, followed: Set<String>, lang: ContentLang, today: LocalDate): LatestEvent? {
    val strip = answer.home.filter { lang == ContentLang.ALL || it.defaultFor.isEmpty() || lang.param in it.defaultFor }.map { it.slug }.toSet()
    val next = answer.events
        .filter { !it.cancelled && it.end >= today.toString() && (it.slug in followed || it.slug in strip) }
        .sortedBy { it.start }
        .distinctBy { it.slug }
    val inReach = next.filter { it.slug in followed || daysUntil(it.start, today) <= LATEST_WINDOW_DAYS }
    val pick: EventRow = inReach.firstOrNull { it.slug in followed } ?: inReach.firstOrNull() ?: return null
    return LatestEvent(pick.slug, pick.name, pick.start, pick.end, pick.slug in followed)
}

/**
 * The line itself: a date tile, the series name (up to two lines), dates and distance below; on the right the bell when the
 * series is followed and the chevron. A tap opens the events list.
 */
@Composable
internal fun EventLine(e: LatestEvent, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val today = LocalDate.now()
    val left = daysUntil(e.start, today)
    val running = left < 0
    val distance = when {
        running -> stringResource(R.string.events_running_until, eventDay(e.end, locale))
        left == 0L -> stringResource(R.string.events_today)
        left == 1L -> stringResource(R.string.events_tomorrow)
        else -> pluralStringResource(R.plurals.events_in_days, left.toInt(), left.toInt())
    }
    val soon = running || left <= 7
    val (day, month) = dayBadge(if (running) today.toString() else e.start, locale)
    val scheme = MaterialTheme.colorScheme
    Card(
        onClick = onClick, shape = Radius.card, colors = CardDefaults.cardColors(containerColor = scheme.surfaceContainerLow),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(Space.m), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            Column(
                Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(scheme.surfaceContainerHighest),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Text(day, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = scheme.onSurface)
                Text(month.uppercase(locale), style = MetaStyle, color = scheme.onSurfaceVariant)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(e.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, color = scheme.onSurface)
                Text(eventDates(e.start, e.end, locale), style = MetaStyle, color = scheme.onSurfaceVariant)
                Text(
                    distance, style = MetaStyle, color = if (soon) scheme.primary else scheme.onSurfaceVariant,
                    fontWeight = if (soon) FontWeight.Medium else null,
                )
            }
            if (e.followed) Icon(Icons.Filled.Notifications, stringResource(R.string.events_unfollow, e.name), Modifier.size(24.dp), tint = scheme.primary)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(24.dp), tint = scheme.onSurfaceVariant)
        }
    }
}
