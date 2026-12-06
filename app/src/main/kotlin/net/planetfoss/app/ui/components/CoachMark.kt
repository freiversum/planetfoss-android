// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package net.planetfoss.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import net.planetfoss.app.R
import net.planetfoss.app.ui.theme.LocalPlanetColors

/** The violet of the coach marks: the website's accent on light screens, the lighter nebula violet on dark ones. */
private val CoachLight = Color(0xFF4527D9)
private val CoachRing = Color(0xFF8F7BFF)

/**
 * A coach mark (docs/hints-and-header-mockup.html, variant B): a violet bubble below [content] that points at it, and a
 * violet ring around it. Violet stands out from the white and grey cards, the dark supernova blocks and the night sky of
 * the top bar alike; a light hairline and a shadow carry it where the colour alone would not.
 *
 * Shown while [visible] and while [content] is fully on screen (the top bar scrolls away with the list). Only
 * “Got it” – [onGotIt] – or using the element closes it for good; leaving the screen does not, it comes back next time.
 * Which coach mark is due decides [net.planetfoss.app.data.prefs.Hints].
 */
@Composable
fun CoachMark(
    visible: Boolean,
    title: String,
    text: String,
    onGotIt: () -> Unit,
    modifier: Modifier = Modifier,
    /** Optional quiet second button, e.g. the help page on the feature. */
    more: Pair<String, () -> Unit>? = null,
    content: @Composable () -> Unit,
) {
    var onScreen by remember { mutableStateOf(false) }
    Box(
        modifier
            .onGloballyPositioned { c ->
                // boundsInWindow is clipped by the parents: a top bar half scrolled away hides the bubble
                val b = c.boundsInWindow()
                onScreen = c.size.height > 0 && b.height >= c.size.height * 0.9f && b.width >= c.size.width * 0.9f
            }
            .then(
                if (visible && onScreen) Modifier.drawWithContent {
                    drawContent()
                    drawCircle(CoachRing, radius = size.minDimension / 2 + 1.dp.toPx(), style = Stroke(2.dp.toPx()))
                } else Modifier,
            ),
    ) {
        content()
        if (visible && onScreen) CoachBubble(title, text, onGotIt, more)
    }
}

@Composable
private fun CoachBubble(title: String, text: String, onGotIt: () -> Unit, more: Pair<String, () -> Unit>?) {
    val density = LocalDensity.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val bg = if (dark) LocalPlanetColors.current.violet else CoachLight
    // where the tip sits inside the bubble, set by the position provider
    var caretX by remember { mutableIntStateOf(0) }
    val provider = remember(density) {
        object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
                val margin = with(density) { 4.dp.roundToPx() }
                val x = (anchorBounds.center.x - popupContentSize.width / 2)
                    .coerceIn(margin, (windowSize.width - margin - popupContentSize.width).coerceAtLeast(margin))
                caretX = anchorBounds.center.x - x
                return IntOffset(x, anchorBounds.bottom + with(density) { 2.dp.roundToPx() })
            }
        }
    }
    Popup(popupPositionProvider = provider, properties = PopupProperties(focusable = false)) {
        // room around the surface for its shadow inside the popup window; the tip above it
        Box(
            Modifier
                .padding(start = 8.dp, end = 8.dp, bottom = 12.dp)
                .drawBehind {
                    val half = 8.dp.toPx()
                    // caretX counts from the popup's edge, this box starts after its 8 dp padding
                    val cx = (caretX - 8.dp.toPx()).coerceIn(half + 14.dp.toPx(), size.width - half - 14.dp.toPx())
                    drawPath(Path().apply { moveTo(cx - half, 9.dp.toPx()); lineTo(cx, 0f); lineTo(cx + half, 9.dp.toPx()); close() }, bg)
                }
                .padding(top = 8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bg,
                contentColor = Color.White,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                shadowElevation = 8.dp,
                modifier = Modifier.widthIn(max = 280.dp).semantics {
                    paneTitle = title
                    liveRegion = LiveRegionMode.Polite
                },
            ) {
                Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(end = 8.dp))
                    Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(end = 8.dp))
                    Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        more?.let { (label, onMore) ->
                            TextButton(onClick = onMore, colors = ButtonDefaults.textButtonColors(contentColor = Color.White.copy(alpha = 0.85f))) { Text(label) }
                        }
                        TextButton(
                            onClick = onGotIt,
                            colors = ButtonDefaults.textButtonColors(containerColor = Color.White.copy(alpha = 0.16f), contentColor = Color.White),
                        ) { Text(stringResource(R.string.coach_got_it)) }
                    }
                }
            }
        }
    }
}
