// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package net.planetfoss.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp

/** Rubric colours of the website 2.0 (site.css `:root[data-v2] .rbg-<slug>`); unknown rubrics get the outline colour. */
fun rubricColor(slug: String): Color? = when (slug) {
    "desktop" -> Color(0xFF2B5FD9)
    "apps" -> Color(0xFF0A6F92)
    "dev" -> Color(0xFF4F5A82)
    "ki" -> Color(0xFF8B3DC9)
    "distros" -> Color(0xFF4B3FCF)
    "selfhosting" -> Color(0xFF00766A)
    "how-to" -> Color(0xFF3A7520)
    "security-privacy" -> Color(0xFFC2283A)
    "politik" -> Color(0xFF8E4B2C)
    "kernel" -> Color(0xFFC2410C)
    "hardware" -> Color(0xFF8A6100)
    "gaming" -> Color(0xFFB02E8A)
    "community" -> Color(0xFF5E6B1F)
    else -> null
}

/** The rubric colour for text and small dots: on a dark surface the website's colours are too dim, so they are lightened. */
@Composable
fun rubricInk(slug: String): Color? {
    val base = rubricColor(slug) ?: return null
    return if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) lerp(base, Color.White, 0.5f) else base
}
