// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package net.planetfoss.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RichTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.height
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import net.planetfoss.app.ui.theme.LocalPlanetColors
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import net.planetfoss.app.R
import net.planetfoss.core.api.ContentLang

@Composable
fun langLabel(lang: ContentLang): String = stringResource(
    when (lang) {
        ContentLang.ALL -> R.string.lang_all
        ContentLang.DE -> R.string.lang_de
        ContentLang.EN -> R.string.lang_en
    },
)

/** Where the stars of the night header sit (x, y as fractions, radius in dp) – like the website's header. */
private val NIGHT_STARS = listOf(
    Triple(0.08f, 0.35f, 1f), Triple(0.23f, 0.75f, 0.8f), Triple(0.41f, 0.25f, 1.2f),
    Triple(0.63f, 0.65f, 0.8f), Triple(0.78f, 0.3f, 1f), Triple(0.91f, 0.7f, 1.2f),
)

/** True for pages in the list pane while a detail pane stands beside it (wide screens, docs/11-tablet-mode.md). */
val LocalBesidePane = androidx.compose.runtime.staticCompositionLocalOf { false }

/** Light status bar icons while the night header is on screen; the theme's choice again afterwards. */
@Composable
private fun LightStatusIcons() {
    val view = LocalView.current
    val dark = isSystemInDarkTheme()
    DisposableEffect(view, dark) {
        val window = (view.context as? android.app.Activity)?.window
        val bars = window?.let { WindowCompat.getInsetsController(it, view) }
        bars?.isAppearanceLightStatusBars = false
        onDispose { bars?.isAppearanceLightStatusBars = !dark }
    }
}

/**
 * Top bar of every tab: title, content language (as on the website: Alle | DE | EN), settings.
 * [brand] (the Latest tab, the app's home): the PlanetFOSS wordmark instead of the title, as in
 * the website's header; TalkBack still hears the tab's name.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabTopBar(
    title: String,
    lang: ContentLang,
    onLang: (ContentLang) -> Unit,
    onSettings: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    onSearch: (() -> Unit)? = null,
    brand: Boolean = false,
    /** A former tab page now pushed from Discover (sky, rubrics): back arrow instead of nothing. */
    onBack: (() -> Unit)? = null,
    /** Latest: the timeline switch (website 2.0) – null without the icon, otherwise whether the timeline is on. */
    timeline: Boolean? = null,
    onTimeline: (Boolean) -> Unit = {},
    /** Shows the one-time hint on the timeline icon; [onTimelineHintClosed] when it goes away. */
    timelineHint: Boolean = false,
    onTimelineHintClosed: () -> Unit = {},
) {
    val planet = LocalPlanetColors.current
    // brand: the website's header – night sky with a few stars, light wordmark, in light and dark mode alike
    val night = Modifier.drawBehind {
        drawRect(planet.night)
        NIGHT_STARS.forEach { (x, y, r) -> drawCircle(Color.White.copy(alpha = 0.5f), radius = r * density, center = Offset(size.width * x, size.height * y)) }
    }
    // beside the detail pane the night header covers only the list; the status bar has one icon colour for the whole
    // window, so it follows the larger pane on the right
    if (brand && !LocalBesidePane.current) LightStatusIcons()
    TopAppBar(
        modifier = if (brand) night else Modifier,
        colors = if (brand) {
            TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent,
                actionIconContentColor = Color(0xFFC9CEE3),
                titleContentColor = Color(0xFFF5F6FB),
            )
        } else {
            TopAppBarDefaults.topAppBarColors()
        },
        title = {
            if (brand) {
                Image(
                    painterResource(R.drawable.wordmark_on_night),
                    contentDescription = stringResource(R.string.wordmark_title, title),
                    modifier = Modifier.height(30.dp).semantics { heading() },
                )
            } else {
                Text(title)
            }
        },
        scrollBehavior = scrollBehavior,
        navigationIcon = {
            if (onBack != null) IconButton(onClick = onBack) {
                Icon(androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
            }
        },
        actions = {
            if (timeline != null) TimelineButton(timeline, brand, onTimeline, timelineHint, onTimelineHintClosed)
            if (onSearch != null) IconButton(onClick = onSearch) { Icon(Icons.Filled.Search, stringResource(R.string.search)) }
            var open by rememberSaveable { mutableStateOf(false) }
            val chooser = stringResource(R.string.lang_choose)
            val current = langLabel(lang)
            Box {
                IconButton(
                    onClick = { open = true },
                    colors = if (brand) androidx.compose.material3.IconButtonDefaults.iconButtonColors(contentColor = Color(0xFFC9CEE3)) else androidx.compose.material3.IconButtonDefaults.iconButtonColors(),
                    modifier = Modifier.semantics { contentDescription = "$chooser: $current" },
                ) {
                    LangGlyph(lang, brand)
                }
                DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                    ContentLang.entries.forEach { l ->
                        DropdownMenuItem(
                            text = { Text(langLabel(l)) },
                            leadingIcon = { RadioButton(selected = l == lang, onClick = null) },
                            onClick = { open = false; onLang(l) },
                        )
                    }
                }
            }
            IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, stringResource(R.string.settings)) }
        },
    )
}

/**
 * The timeline switch of Latest (docs/latest-view-switch-mockup.html, variant A): an icon toggle in the top bar, filled
 * while the timeline is on. A tap switches between the timeline and the layout from the settings (front page or grid).
 * Once, a coach mark below it explains it ([CoachMark]); using the icon counts as having read it.
 */
@Composable
private fun TimelineButton(on: Boolean, brand: Boolean, onChange: (Boolean) -> Unit, hint: Boolean, onHintClosed: () -> Unit) {
    val label = stringResource(R.string.view_timeline)
    CoachMark(
        visible = hint,
        title = stringResource(R.string.timeline_hint_title),
        text = stringResource(R.string.timeline_hint_text),
        onGotIt = onHintClosed,
    ) {
        androidx.compose.material3.FilledTonalIconToggleButton(
            checked = on,
            onCheckedChange = onChange,
            colors = if (brand) {
                androidx.compose.material3.IconButtonDefaults.filledTonalIconToggleButtonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color(0xFFC9CEE3),
                    checkedContainerColor = Color(0xFF2A2363),
                    checkedContentColor = Color(0xFFE6E0FF),
                )
            } else {
                androidx.compose.material3.IconButtonDefaults.filledTonalIconToggleButtonColors()
            },
            modifier = Modifier.semantics { contentDescription = label },
        ) {
            Icon(painterResource(R.drawable.ic_timeline), contentDescription = null)
        }
    }
}

/**
 * The content language as a globe with the language's code on it (docs/hints-and-header-mockup.html, variant 3): the same
 * width as the icons beside it whatever is chosen, so the timeline icon and the search no longer jump. Without a code
 * the globe means both languages.
 */
@Composable
private fun LangGlyph(lang: ContentLang, brand: Boolean) {
    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
        Icon(painterResource(R.drawable.ic_language), contentDescription = null, modifier = Modifier.size(24.dp))
        if (lang != ContentLang.ALL) {
            Text(
                lang.param.uppercase(),
                style = net.planetfoss.app.ui.theme.MetaStyle.copy(fontSize = 8.5.sp, lineHeight = 9.sp, fontWeight = FontWeight.SemiBold),
                color = Color.White,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 3.dp, bottom = 7.dp)
                    .background(if (brand) Color(0xFF4527D9) else MaterialTheme.colorScheme.primary, RoundedCornerShape(3.dp))
                    .padding(horizontal = 2.dp, vertical = 0.5.dp),
            )
        }
    }
}
