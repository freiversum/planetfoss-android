// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package net.planetfoss.app.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.planetfoss.app.R
import net.planetfoss.app.data.prefs.HomeView
import net.planetfoss.app.ui.theme.Space

/**
 * How Latest shows its posts: front page or grid, each as a small picture of the layout (docs/latest-view-switch-mockup.html).
 * The timeline is not here: it has its own switch in Latest's top bar.
 */
@Composable
internal fun HomeLayoutPicker(selected: HomeView, onSelect: (HomeView) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.s), verticalArrangement = Arrangement.spacedBy(Space.s)) {
        Text(stringResource(R.string.home_layout_title), style = MaterialTheme.typography.bodyLarge)
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(Space.m)) {
            LayoutCard(stringResource(R.string.view_front), selected == HomeView.FRONT, { onSelect(HomeView.FRONT) }, Modifier.weight(1f)) {
                Bar(34.dp); Bar(6.dp, 0.85f); Bar(14.dp); Bar(14.dp)
            }
            LayoutCard(stringResource(R.string.view_grid), selected == HomeView.GRID, { onSelect(HomeView.GRID) }, Modifier.weight(1f)) {
                repeat(2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.weight(1f)) { Column { Bar(38.dp) } }
                        Box(Modifier.weight(1f)) { Column { Bar(38.dp) } }
                    }
                }
            }
        }
        Text(stringResource(R.string.home_layout_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LayoutCard(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier, preview: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(2.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.clip(shape).selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
    ) {
        Column(Modifier.padding(Space.s), verticalArrangement = Arrangement.spacedBy(Space.xs), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(
                Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                content = preview,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = selected, onClick = null)
                Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = Space.xs))
            }
        }
    }
}

/** A grey block standing for an image or a line of text in the picture of the layout. */
@Composable
private fun ColumnScope.Bar(height: Dp, width: Float = 1f) {
    Box(Modifier.fillMaxWidth(width).height(height).clip(RoundedCornerShape(3.dp)).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)))
}
