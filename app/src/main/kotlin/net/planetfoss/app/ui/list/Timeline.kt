// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package net.planetfoss.app.ui.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.planetfoss.app.R
import net.planetfoss.app.data.prefs.HomeView
import net.planetfoss.app.ui.components.CometCard
import net.planetfoss.app.ui.components.ItemCard
import net.planetfoss.app.ui.components.LocalItemActions
import net.planetfoss.app.ui.components.NovaCard
import net.planetfoss.app.ui.theme.LocalPlanetColors
import net.planetfoss.app.ui.theme.MetaStyle
import net.planetfoss.app.ui.theme.Space
import net.planetfoss.core.api.TopicRef
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Latest as on the website 2.0 (prototypes/planetfoss-2.0/KONZEPT.md): front page, grid of equal cards, or timeline.
 * Kept in the settings ([HomeView]); one tap switches.
 */
@Composable
internal fun HomeViewSwitch(view: HomeView, onView: (HomeView) -> Unit, modifier: Modifier = Modifier) {
    val labels = listOf(HomeView.FRONT to R.string.view_front, HomeView.GRID to R.string.view_grid, HomeView.TIMELINE to R.string.view_timeline)
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        labels.forEachIndexed { i, (v, label) ->
            SegmentedButton(
                selected = view == v,
                onClick = { onView(v) },
                shape = SegmentedButtonDefaults.itemShape(i, labels.size),
                icon = {},
            ) { Text(stringResource(label), maxLines = 1) }
        }
    }
}

private val AxisWidth = 20.dp
private val AxisX = 10.dp

private val clock: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private fun clock(at: Instant): String = at.atZone(Latest.Berlin).format(clock)

/** Day head of the timeline: “Today”, “Yesterday” or the date. */
@Composable
internal fun TimelineDay(date: LocalDate) {
    val today = LocalDate.now(Latest.Berlin)
    val label = when (date) {
        today -> stringResource(R.string.tl_today)
        today.minusDays(1) -> stringResource(R.string.tl_yesterday)
        else -> date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    }
    Text(
        label,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(start = AxisWidth + Space.s, top = Space.m).semantics { heading() },
    )
}

/**
 * One line of the timeline: on the left the axis (a thin line with a dot; glowing for a supernova, dashed for a comet),
 * above the entry its clock time – on a phone the time above saves the width of a column (website 2.0, Pixel 10).
 */
@Composable
private fun AxisRow(time: String, note: String? = null, kind: Int = 0, content: @Composable () -> Unit) {
    val planet = LocalPlanetColors.current
    // on the dark theme outlineVariant all but vanished on the Pixel 10: the muted text colour, softened
    val line = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
    val ring = MaterialTheme.colorScheme.onSurfaceVariant
    val nova = planet.supernova
    val comet = Color(0xFFFF8A4A)
    Row(
        Modifier.fillMaxWidth().drawBehind {
            val x = AxisX.toPx()
            when (kind) {
                1 -> drawLine(Brush.verticalGradient(listOf(nova, comet, Color.Transparent)), Offset(x, 0f), Offset(x, size.height), strokeWidth = 5.dp.toPx())
                2 -> drawLine(comet, Offset(x, 0f), Offset(x, size.height), strokeWidth = 3.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())))
                else -> drawLine(line, Offset(x, 0f), Offset(x, size.height), strokeWidth = 2.dp.toPx())
            }
        },
    ) {
        Box(Modifier.width(AxisWidth).padding(top = 4.dp), contentAlignment = Alignment.TopCenter) {
            when (kind) {
                1 -> Box(Modifier.size(16.dp).clip(CircleShape).background(nova), contentAlignment = Alignment.Center) {
                    Text("✦", fontSize = 9.sp, color = planet.onSupernova)
                }
                2 -> Box(Modifier.size(14.dp).clip(CircleShape).background(comet))
                else -> Box(Modifier.padding(top = 2.dp).size(11.dp).clip(CircleShape).background(MaterialTheme.colorScheme.background)
                    .drawBehind { drawCircle(ring, radius = size.minDimension / 2 - 1.dp.toPx(), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx())) })
            }
        }
        Column(Modifier.weight(1f).padding(start = Space.s, bottom = Space.m), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.s), verticalAlignment = Alignment.Bottom) {
                Text(time, style = MetaStyle.copy(fontSize = 13.sp), fontWeight = FontWeight.SemiBold)
                note?.let { Text(it, style = MetaStyle, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            content()
        }
    }
}

/** A post, a supernova block or a comet block on the axis. */
@Composable
internal fun TimelineEntry(e: Latest.Entry) {
    val actions = LocalItemActions.current
    when (e) {
        is Latest.Entry.Post -> AxisRow(clock(e.item.publishedAt)) { ItemCard(e.item) }
        is Latest.Entry.Nova -> AxisRow(clock(e.at), stringResource(R.string.tl_ignited, clock(e.nova.ignitedAt)), kind = 1) {
            NovaCard(e.nova, onOpen = { actions.openFrom(it, "supernova") }, onAll = { actions.topic(TopicRef(e.nova.key, e.nova.label, true)) }, compact = true)
        }
        is Latest.Entry.Rising -> AxisRow(clock(e.at), kind = 2) {
            CometCard(e.comet, onOpen = { actions.openFrom(it, "liste") }, onTopic = { actions.topic(TopicRef(e.comet.key, e.comet.label)) })
        }
        is Latest.Entry.Day -> TimelineDay(e.date)
        Latest.Entry.NewSince -> Box(Modifier.padding(start = AxisWidth + Space.s)) { ReadLine() }
    }
}
