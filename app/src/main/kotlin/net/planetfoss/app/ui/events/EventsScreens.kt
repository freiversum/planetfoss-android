// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package net.planetfoss.app.ui.events

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import net.planetfoss.app.data.FollowRepository
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import net.planetfoss.app.R
import net.planetfoss.app.data.FeedRepository
import net.planetfoss.app.data.prefs.SettingsRepository
import net.planetfoss.app.ui.components.ItemCard
import net.planetfoss.app.ui.components.LocalItemActions
import net.planetfoss.app.ui.directory.DirectoryScaffold
import net.planetfoss.app.ui.directory.Loaded
import net.planetfoss.app.ui.directory.SectionTitle
import net.planetfoss.app.ui.theme.ContentMaxWidth
import net.planetfoss.app.ui.theme.MetaStyle
import net.planetfoss.app.ui.theme.Space
import net.planetfoss.core.api.EventPage
import net.planetfoss.core.api.EventRow
import net.planetfoss.core.api.EventsAnswer
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject

/** The region chips of the calendar: null = all. The values are the API's `region`. */
private val Regions = listOf(null to R.string.events_region_all, "dach" to R.string.events_region_dach, "europa" to R.string.events_region_europe,
    "welt" to R.string.events_region_world, "online" to R.string.events_region_online)

@HiltViewModel
class EventsViewModel @Inject constructor(private val repo: FeedRepository) : ViewModel() {
    private val _state = MutableStateFlow(Loaded<EventsAnswer>())
    val state: StateFlow<Loaded<EventsAnswer>> = _state.asStateFlow()
    private val _region = MutableStateFlow<String?>(null)
    val region: StateFlow<String?> = _region.asStateFlow()

    init { refresh() }

    fun pick(region: String?) {
        _region.value = region
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(refreshing = true, error = null) }
            val r = runCatching { repo.eventsOrCached(_region.value) }
            _state.update { Loaded.of(r, it) }
        }
    }
}

@HiltViewModel
class EventViewModel @Inject constructor(
    private val repo: FeedRepository,
    private val settings: SettingsRepository,
    private val follows: FollowRepository,
    handle: SavedStateHandle,
) : ViewModel() {
    private val slug: String = handle["slug"] ?: ""
    val following: StateFlow<Boolean> = follows.events.map { l -> l.any { it.ref == slug } }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    fun toggleFollow(name: String) {
        viewModelScope.launch { if (following.value) follows.unfollow(FollowRepository.EVENT, slug) else follows.followEvent(slug, name) }
    }
    private val _state = MutableStateFlow(Loaded<EventPage>())
    val state: StateFlow<Loaded<EventPage>> = _state.asStateFlow()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(refreshing = true, error = null) }
            val r = runCatching { repo.eventOrCached(slug, settings.settings.first().contentLang) }
            _state.update { Loaded.of(r, it) }
        }
    }
}

/** “30–31 Jan 2027 · Brussels”, or only the date when no place is known. */
@Composable
private fun whenWhere(e: EventRow): String {
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val dates = eventDates(e.start, e.end, locale)
    return if (e.place.isBlank()) dates else "$dates · ${e.place}"
}

/** The event calendar like the website's /termine/: by month, narrowed by region, then the series without a date yet. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EventsScreen(onBack: () -> Unit, onEvent: (String) -> Unit, vm: EventsViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val region by vm.region.collectAsStateWithLifecycle()
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    DirectoryScaffold(stringResource(R.string.events_title), onBack, state, vm::refresh) { data ->
        LazyColumn(contentPadding = PaddingValues(bottom = Space.l), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
            item(key = "regions") {
                FlowRow(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(horizontal = Space.l, vertical = Space.s), horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                    Regions.forEach { (key, label) -> FilterChip(selected = region == key, onClick = { vm.pick(key) }, label = { Text(stringResource(label)) }) }
                }
            }
            if (data.events.isEmpty()) {
                item(key = "none") {
                    Text(stringResource(R.string.events_none), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(Space.l))
                }
            }
            data.events.groupBy { monthHeading(it.start, locale) }.forEach { (month, rows) ->
                item(key = "m-$month") { SectionTitle(month) }
                items(rows, key = { it.slug + "-" + it.start }) { e -> EventRowItem(e) { onEvent(e.slug) } }
            }
            if (data.open.isNotEmpty()) {
                item(key = "open-h") { SectionTitle(stringResource(R.string.events_open)) }
                items(data.open, key = { "o-" + it.slug }) { o ->
                    ListItem(
                        headlineContent = { Text(o.name) },
                        supportingContent = (o.expected ?: o.usual?.let { stringResource(R.string.events_usual, it) })?.let { text -> { Text(text) } },
                        modifier = Modifier.widthIn(max = ContentMaxWidth).clickable(role = Role.Button) { onEvent(o.slug) },
                    )
                }
            }
        }
    }
}

@Composable
private fun EventRowItem(e: EventRow, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(e.name, textDecoration = if (e.cancelled) TextDecoration.LineThrough else null, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        supportingContent = { Text(whenWhere(e) + if (e.cancelled) " · " + stringResource(R.string.events_cancelled) else "", style = MetaStyle) },
        modifier = Modifier.widthIn(max = ContentMaxWidth).clickable(role = Role.Button, onClick = onClick),
    )
}

/** The landing page of one series: next date with “add to calendar”, signs on the way, later dates, posts and videos. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventScreen(onBack: () -> Unit, onEvent: (String) -> Unit, vm: EventViewModel = hiltViewModel()) {
    val state by vm.state.collectAsStateWithLifecycle()
    val following by vm.following.collectAsStateWithLifecycle()
    val actions = LocalItemActions.current
    val context = LocalContext.current
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    DirectoryScaffold(state.data?.series?.name ?: stringResource(R.string.events_title), onBack, state, vm::refresh) { page ->
        LazyColumn(contentPadding = PaddingValues(bottom = Space.l), horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize()) {
            item(key = "head") {
                Column(Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth().padding(horizontal = Space.l, vertical = Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    val next = page.next
                    if (next != null) {
                        Text(stringResource(R.string.events_next), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Text(whenWhere(next), style = MaterialTheme.typography.titleMedium,
                            textDecoration = if (next.cancelled) TextDecoration.LineThrough else null)
                        val left = daysUntil(next.start, LocalDate.now())
                        if (left > 0 && !next.cancelled) Text(pluralStringResource(R.plurals.events_in_days, left.toInt(), left.toInt()), style = MetaStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Text(page.series.usual?.let { stringResource(R.string.events_usual, it) } ?: stringResource(R.string.events_no_date), style = MaterialTheme.typography.bodyMedium)
                    }
                    page.series.teaser?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                        if (next != null && !next.cancelled) {
                            Button(onClick = { addToCalendar(context, next, page) }) { Text(stringResource(R.string.events_add_calendar)) }
                        }
                        OutlinedButton(onClick = { vm.toggleFollow(page.series.name) }) {
                            Text(stringResource(if (following) R.string.events_unfollow else R.string.events_follow))
                        }
                        if (page.series.website.isNotBlank()) {
                            OutlinedButton(onClick = { actions.open(page.series.website) }) { Text(stringResource(R.string.events_website)) }
                        }
                    }
                }
            }
            if (page.signals.isNotEmpty()) {
                item(key = "signals-h") { SectionTitle(stringResource(R.string.events_signals)) }
                items(page.signals, key = { "sg-" + it.item.id }) { s ->
                    ListItem(
                        overlineContent = { Text(stringResource(signalLabel(s.kind))) },
                        headlineContent = { Text(s.item.title, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.widthIn(max = ContentMaxWidth).clickable(role = Role.Button) { actions.openFrom(s.item, "event") },
                    )
                }
            }
            val later = page.upcoming.drop(if (page.next != null) 1 else 0)
            if (later.isNotEmpty()) {
                item(key = "later-h") { SectionTitle(stringResource(R.string.events_upcoming)) }
                items(later, key = { "u-" + it.start }) { e -> EventRowItem(e) {} }
            }
            if (page.dates.isNotEmpty()) {
                item(key = "dates-h") { SectionTitle(stringResource(R.string.events_upcoming)) }
                items(page.dates, key = { "d-" + it.start }) { d ->
                    ListItem(headlineContent = { Text(eventDates(d.start, d.end.ifBlank { d.start }, locale) + if (d.place.isBlank()) "" else " · " + d.place) })
                }
            }
            if (page.posts.isNotEmpty()) {
                item(key = "posts-h") { SectionTitle(stringResource(R.string.events_posts)) }
                items(page.posts, key = { "p-" + it.id }) { ItemCard(it, Modifier.widthIn(max = ContentMaxWidth).padding(horizontal = Space.l, vertical = Space.xs)) }
            }
            if (page.videos.isNotEmpty()) {
                item(key = "videos-h") { SectionTitle(stringResource(R.string.events_videos)) }
                items(page.videos, key = { "v-" + it.id }) { ItemCard(it, Modifier.widthIn(max = ContentMaxWidth).padding(horizontal = Space.l, vertical = Space.xs)) }
            }
            if (page.past.isNotEmpty()) {
                item(key = "past-h") { SectionTitle(stringResource(R.string.events_past)) }
                items(page.past, key = { "pa-" + it.start }) { e -> EventRowItem(e) {} }
            }
            if (page.near.isNotEmpty()) {
                item(key = "near-h") { SectionTitle(stringResource(R.string.events_near)) }
                items(page.near, key = { "n-" + it.slug }) { n ->
                    ListItem(
                        headlineContent = { Text(n.name) },
                        supportingContent = n.start?.let { s -> { Text(eventDates(s, s, locale) + if (n.place.isBlank()) "" else " · " + n.place, style = MetaStyle) } },
                        modifier = Modifier.widthIn(max = ContentMaxWidth).clickable(role = Role.Button) { onEvent(n.slug) },
                    )
                }
            }
        }
    }
}

private fun signalLabel(kind: String): Int = when (kind) {
    "cfp" -> R.string.events_signal_cfp
    "date" -> R.string.events_signal_date
    "reg" -> R.string.events_signal_reg
    "cancel" -> R.string.events_signal_cancel
    else -> R.string.events_signal_program
}

/** Hand the date to the calendar app as an all-day entry – no permission needed, the user confirms it there. */
private fun addToCalendar(context: android.content.Context, e: EventRow, page: EventPage) {
    val (from, to) = calendarSpan(e.start, e.end)
    val intent = Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, from).putExtra(CalendarContract.EXTRA_EVENT_END_TIME, to)
        .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
        .putExtra(CalendarContract.Events.TITLE, e.title.ifBlank { e.name })
        .putExtra(CalendarContract.Events.EVENT_LOCATION, e.place)
        .putExtra(CalendarContract.Events.DESCRIPTION, page.series.website)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.events_no_calendar, Toast.LENGTH_SHORT).show()
    }
}
