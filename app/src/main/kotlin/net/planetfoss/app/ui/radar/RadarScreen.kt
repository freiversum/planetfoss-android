// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package net.planetfoss.app.ui.radar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import net.planetfoss.app.data.db.FollowEntity
import net.planetfoss.app.ui.theme.rubricColor
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import net.planetfoss.app.ui.components.openBeside
import net.planetfoss.app.R
import net.planetfoss.app.data.FeedRepository
import net.planetfoss.app.data.FollowRepository
import net.planetfoss.app.data.RadarCounter
import net.planetfoss.app.data.RadarRow
import net.planetfoss.app.data.prefs.SettingsRepository
import net.planetfoss.app.ui.components.CenterMessage
import net.planetfoss.app.ui.components.ErrorBanner
import net.planetfoss.app.ui.components.ItemCard
import net.planetfoss.app.ui.components.LocalItemActions
import net.planetfoss.app.ui.components.RefreshBox
import net.planetfoss.app.ui.components.ScrollToTopOnTabTap
import net.planetfoss.app.ui.components.SectionHead
import net.planetfoss.app.ui.components.TabTopBar
import net.planetfoss.app.ui.components.UiError
import net.planetfoss.app.ui.components.errorText
import net.planetfoss.app.ui.theme.ContentMaxWidth
import net.planetfoss.app.ui.theme.LocalPlanetColors
import net.planetfoss.app.ui.theme.MetaStyle
import net.planetfoss.app.ui.theme.Radius
import net.planetfoss.app.ui.theme.Space
import net.planetfoss.core.api.ContentLang
import net.planetfoss.core.api.Item
import net.planetfoss.core.api.Source
import net.planetfoss.core.api.TopicRef
import javax.inject.Inject

/** A suggestion for an empty Radar: something in the sky right now. */
data class RadarHint(val key: String, val label: String, val comet: Boolean)

/** A followed event series with its next date (null = none announced yet). */
data class RadarEvent(val slug: String, val name: String, val next: net.planetfoss.core.api.EventRow?, val open: net.planetfoss.core.api.OpenSeries? = null)

data class RadarUi(
    val rows: List<RadarRow> = emptyList(),
    val events: List<RadarEvent> = emptyList(),
    /** The next dates of the whole calendar (not only followed series), so the calendar is found from here. */
    val upcoming: List<net.planetfoss.core.api.EventRow> = emptyList(),
    /** Posts of everything followed, newest first, without doubles (a post can be in a topic and its source). */
    val items: List<Item> = emptyList(),
    val hints: List<RadarHint> = emptyList(),
    /** False until the follows were read once (no flash of the empty state). */
    val loaded: Boolean = false,
    val refreshing: Boolean = false,
    val error: UiError? = null,
)

/**
 * Radar (STRATEGIE.md 4.2, variant A, 6.11.2026): what the user follows, at a glance. Page 1 of each followed topic or source
 * in the content language – the same requests the follow check makes – counted against the end of the last visit
 * ([SeenRepository]). Nothing about the follows leaves the phone beyond these public list requests.
 */
@HiltViewModel
class RadarViewModel @Inject constructor(
    private val follows: FollowRepository,
    private val feed: FeedRepository,
    private val settings: SettingsRepository,
    private val counter: RadarCounter,
) : ViewModel() {
    private val _state = MutableStateFlow(RadarUi())
    val state: StateFlow<RadarUi> = _state.asStateFlow()
    val lang: StateFlow<ContentLang> = settings.settings.map { it.contentLang }.stateIn(viewModelScope, SharingStarted.Eagerly, ContentLang.ALL)
    private var loadedAt = 0L
    private var lastKeys: Set<String>? = null

    init {
        // a follow added or removed elsewhere (bell on a topic page): load again
        viewModelScope.launch {
            follows.all.collect { list ->
                val keys = (list + follows.events.first()).map { it.kind + ":" + it.ref }.toSet()
                if (keys != lastKeys) {
                    lastKeys = keys
                    load()
                }
            }
        }
    }

    /** The followed series with their next dates, from the calendar (one request, cached); without an answer only the names. */
    private fun followedEvents(followed: List<FollowEntity>, answer: net.planetfoss.core.api.EventsAnswer?): List<RadarEvent> {
        if (followed.isEmpty()) return emptyList()
        val calendar = answer?.events ?: emptyList()
        return followed.map { f -> RadarEvent(f.ref, f.label, calendar.firstOrNull { it.slug == f.ref && !it.cancelled }, answer?.open?.firstOrNull { it.slug == f.ref }) }
            .sortedWith(compareBy(nullsLast()) { it.next?.start })
    }

    /** Back on the tab: ask again after five minutes. */
    fun resumed() {
        if (System.currentTimeMillis() - loadedAt > 5 * 60_000L) load()
    }

    fun setLang(l: ContentLang) {
        viewModelScope.launch {
            settings.setContentLang(l)
            load()
        }
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(refreshing = true, error = null) }
            val c = counter.count()
            val followedSeries = follows.events.first()
            val answer = runCatching { feed.eventsOrCached(null).value }.getOrNull()
            val events = followedEvents(followedSeries, answer)
            val today = java.time.LocalDate.now().toString()
            val upcoming = answer?.events.orEmpty().filter { !it.cancelled && it.end >= today && it.slug !in followedSeries.map { f -> f.ref } }.sortedBy { it.start }.take(3)
            if (c.rows.isEmpty() && c.error == null) {
                // nothing followed: suggestions from the sky right now
                val lang = settings.settings.first().contentLang
                val novas = runCatching { feed.refreshSupernovas(lang) }.getOrDefault(emptyList()).take(4).map { RadarHint(it.key, it.label, false) }
                val comets = runCatching { feed.observeSupernovas(lang).first().first.comets.take(2).map { RadarHint(it.key, it.label, true) } }.getOrDefault(emptyList())
                _state.value = RadarUi(events = events, upcoming = upcoming, hints = if (events.isEmpty()) novas + comets else emptyList(), loaded = true)
            } else {
                val error = c.error?.let(UiError::from)
                _state.update { old ->
                    if (error != null && old.rows.isNotEmpty()) old.copy(refreshing = false, error = error)
                    else RadarUi(c.rows, events, upcoming, c.items, loaded = true, error = error)
                }
            }
            if (c.error == null) loadedAt = System.currentTimeMillis()
        }
    }
}

@Composable
fun RadarScreen(onSettings: () -> Unit, onSearch: () -> Unit, onEvent: (String) -> Unit = {}, onEvents: () -> Unit = {}, vm: RadarViewModel = hiltViewModel()) {
    val ui by vm.state.collectAsStateWithLifecycle()
    val lang by vm.lang.collectAsStateWithLifecycle()
    val actions = LocalItemActions.current
    val listState = rememberLazyListState()
    ScrollToTopOnTabTap(listState)
    LifecycleResumeEffect(Unit) { vm.resumed(); onPauseOrDispose { } }
    Scaffold(topBar = { TabTopBar(stringResource(R.string.tab_radar), lang, vm::setLang, onSettings, onSearch = onSearch) }) { padding ->
        RefreshBox(isRefreshing = ui.refreshing && ui.loaded, onRefresh = vm::load, modifier = Modifier.padding(padding).fillMaxSize()) {
            when {
                !ui.loaded && ui.error != null -> CenterMessage(errorText(ui.error!!, hasData = false), onRetry = vm::load)
                !ui.loaded -> CenterMessage(stringResource(R.string.loading), loading = true)
                else -> Column(Modifier.fillMaxSize()) {
                    ui.error?.let { ErrorBanner(errorText(it, hasData = true), vm::load) }
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(Space.l),
                        verticalArrangement = Arrangement.spacedBy(Space.s),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        val width = Modifier.widthIn(max = ContentMaxWidth).fillMaxWidth()
                        if (ui.events.isNotEmpty()) {
                            item(key = "events-h") { SectionHead(stringResource(R.string.radar_events), width) }
                            items(ui.events, key = { "e-" + it.slug }) { e -> EventFollowRow(e, width) { onEvent(e.slug) } }
                        }
                        if (ui.rows.isEmpty()) {
                            if (ui.events.isEmpty()) item(key = "empty") { EmptyRadar(width) }
                            if (ui.hints.isNotEmpty()) {
                                item(key = "hints-h") { SectionHead(stringResource(R.string.radar_hints), width.padding(top = Space.m)) }
                                items(ui.hints, key = { "hint-" + it.key }) { h ->
                                    FollowRow(
                                        label = h.label,
                                        kind = stringResource(if (h.comet) R.string.radar_comet else R.string.radar_supernova),
                                        icon = if (h.comet) "☄" else "✦", count = null, burning = false, modifier = width.openBeside("topic:" + h.key),
                                    ) { actions.topic(TopicRef(h.key, h.label, !h.comet)) }
                                }
                            }
                        } else {
                            // Rubriken first, each unfolding to its three newest posts (Rubrik folgen, variant A, 1.12.2026)
                            val rubrics = ui.rows.filter { it.follow.kind == FollowRepository.RUBRIC }
                            val others = ui.rows.filter { it.follow.kind != FollowRepository.RUBRIC }
                            if (rubrics.isNotEmpty()) {
                                item(key = "rubrics-h") { SectionHead(stringResource(R.string.radar_rubrics), width) }
                                items(rubrics, key = { "f-" + it.follow.kind + it.follow.ref }) { r ->
                                    RubricRow(r, width.openBeside("rubric:" + r.follow.ref), onItem = actions::openItem) {
                                        actions.rubric(net.planetfoss.core.api.Category(r.follow.ref, r.follow.label))
                                    }
                                }
                            }
                            if (others.isNotEmpty()) item(key = "follows-h") {
                                SectionHead(stringResource(R.string.radar_follows), if (rubrics.isNotEmpty()) width.padding(top = Space.m) else width, hint = stringResource(R.string.radar_follows_hint))
                            }
                            items(others, key = { "f-" + it.follow.kind + it.follow.ref }) { r ->
                                val topic = r.follow.kind == FollowRepository.TOPIC
                                val kind = when {
                                    r.supernova -> pluralStringResource(R.plurals.radar_burning, r.sources, r.sources)
                                    r.comet -> stringResource(R.string.radar_comet)
                                    topic -> stringResource(R.string.radar_topic)
                                    else -> stringResource(R.string.radar_source)
                                }
                                FollowRow(
                                    label = r.follow.label, kind = kind,
                                    icon = when { r.supernova -> "✦"; r.comet -> "☄"; topic -> "#"; else -> r.follow.label.take(2) },
                                    count = if (r.failed) -1 else r.fresh, burning = r.supernova,
                                    modifier = width.openBeside((if (topic) "topic:" else "source:") + r.follow.ref),
                                ) {
                                    if (topic) actions.topic(TopicRef(r.follow.ref, r.follow.label, r.supernova))
                                    else actions.source(Source(r.follow.ref, r.follow.label))
                                }
                            }
                            if (ui.items.isNotEmpty()) {
                                // “New for you” only when something is new since the last visit, else simply the latest
                                val anyNew = ui.rows.any { it.fresh > 0 }
                                item(key = "items-h") { SectionHead(stringResource(if (anyNew) R.string.radar_items else R.string.radar_latest), width.padding(top = Space.m)) }
                                items(ui.items, key = { "i-" + it.id }) { ItemCard(it, width) }
                            }
                        }
                        if (ui.upcoming.isNotEmpty()) {
                            item(key = "upcoming-h") { SectionHead(stringResource(R.string.radar_upcoming), width.padding(top = Space.m)) }
                            items(ui.upcoming, key = { "u-" + it.slug + it.start }) { e ->
                                net.planetfoss.app.ui.events.EventRowItem(e) { onEvent(e.slug) }
                            }
                            item(key = "upcoming-all") {
                                androidx.compose.material3.TextButton(onClick = onEvents, modifier = width) {
                                    Text(stringResource(R.string.radar_all_events), modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Start)
                                }
                            }
                        }
                        item(key = "end") { Box(Modifier.padding(bottom = Space.l)) }
                    }
                }
            }
        }
    }
}

/** A followed topic or source (or a suggestion): sign, name, kind, and on the right how many posts are new. */
@Composable
private fun FollowRow(label: String, kind: String, icon: String, count: Int?, burning: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val planet = LocalPlanetColors.current
    Card(
        onClick = onClick, modifier = modifier, shape = Radius.card,
        colors = CardDefaults.cardColors(containerColor = if (burning) planet.night else MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        ListItem(
            colors = ListItemDefaults.colors(
                containerColor = Color.Transparent,
                headlineColor = if (burning) Color.White else MaterialTheme.colorScheme.onSurface,
                supportingColor = if (burning) Color(0xFFC9CEE3) else MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            leadingContent = {
                Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                    Text(icon, style = MaterialTheme.typography.titleMedium, color = if (burning) planet.supernova else MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            },
            headlineContent = { Text(label, fontWeight = FontWeight.Bold) },
            supportingContent = { Text(kind, style = MetaStyle) },
            trailingContent = when {
                count == null -> null
                count < 0 -> ({ Text(stringResource(R.string.radar_failed), style = MetaStyle) })
                count == 0 -> ({ Text(stringResource(R.string.radar_nothing_new), style = MetaStyle) })
                else -> ({
                    Text(
                        "+$count", style = MetaStyle, fontWeight = FontWeight.Bold,
                        color = if (burning) Color(0xFF5EE4DF) else planet.aurora,
                    )
                })
            },
        )
    }
}

/** A followed rubric: colour, name, notification level, count; a tap on the arrow unfolds the three newest posts. */
@Composable
private fun RubricRow(r: RadarRow, modifier: Modifier, onItem: (Item) -> Unit, onOpen: () -> Unit) {
    var open by rememberSaveable(r.follow.ref) { mutableStateOf(true) }
    val planet = LocalPlanetColors.current
    val level = stringResource(
        when (r.follow.level) {
            FollowEntity.LEVEL_IMPORTANT -> R.string.radar_rubric_important
            FollowEntity.LEVEL_ALL -> R.string.radar_rubric_all
            else -> R.string.radar_rubric
        },
    )
    Card(modifier = modifier, shape = Radius.card, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        ListItem(
            modifier = Modifier.clickable(onClick = onOpen),
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            leadingContent = {
                Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(14.dp).clip(CircleShape).background(rubricColor(r.follow.ref) ?: MaterialTheme.colorScheme.outline))
                }
            },
            headlineContent = { Text(r.follow.label, fontWeight = FontWeight.Bold) },
            supportingContent = { Text(level, style = MetaStyle) },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    when {
                        r.failed -> Text(stringResource(R.string.radar_failed), style = MetaStyle)
                        r.fresh == 0 -> Text(stringResource(R.string.radar_nothing_new), style = MetaStyle)
                        else -> Text("+${r.fresh}", style = MetaStyle, fontWeight = FontWeight.Bold, color = planet.aurora)
                    }
                    if (r.latest.isNotEmpty()) {
                        IconButton(onClick = { open = !open }) {
                            Icon(
                                if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                stringResource(if (open) R.string.radar_fold else R.string.radar_unfold, r.follow.label),
                            )
                        }
                    }
                }
            },
        )
        AnimatedVisibility(open && r.latest.isNotEmpty()) {
            Column(Modifier.padding(start = Space.l, end = Space.l, bottom = Space.m), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                r.latest.forEach { item ->
                    Column(Modifier.fillMaxWidth().clickable { onItem(item) }.padding(vertical = Space.xs)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        val n = item.bundle?.also?.size ?: 0
                        Text(
                            if (n > 0) pluralStringResource(R.plurals.radar_sources, n + 1, n + 1) else item.source.name,
                            style = MetaStyle, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                TextButton(onClick = onOpen, contentPadding = PaddingValues(0.dp)) {
                    Text(if (r.fresh > 0) pluralStringResource(R.plurals.radar_all_new, r.fresh, r.fresh) else stringResource(R.string.radar_open_rubric))
                }
            }
        }
    }
}

@Composable
private fun EmptyRadar(modifier: Modifier) {
    Card(modifier, shape = Radius.card, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.s)) {
            Icon(painterResource(R.drawable.ic_radar), null, tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.radar_empty_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.radar_empty_text), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** A followed event series: its name, and on the right when the next date is; a card like the other follows. */
@Composable
private fun EventFollowRow(e: RadarEvent, modifier: Modifier, onClick: () -> Unit) {
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0]
    val next = e.next
    val days = next?.let { net.planetfoss.app.ui.events.daysUntil(it.start, java.time.LocalDate.now()) }
    Card(onClick = onClick, modifier = modifier, shape = Radius.card, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            headlineContent = { Text(e.name, fontWeight = FontWeight.Bold) },
            supportingContent = {
                Text(
                    next?.let { net.planetfoss.app.ui.events.eventDates(it.start, it.end, locale) } ?: net.planetfoss.app.ui.events.openText(e.open?.expected, e.open?.usual),
                    style = MetaStyle,
                )
            },
            trailingContent = if (days != null && days >= 0) ({ Text(pluralStringResource(R.plurals.events_in_days, days.toInt(), days.toInt()), style = MetaStyle) }) else null,
        )
    }
}
