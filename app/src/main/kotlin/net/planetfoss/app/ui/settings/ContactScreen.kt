// SPDX-FileCopyrightText: 2026 Christoph Langner
// SPDX-License-Identifier: GPL-3.0-or-later

package net.planetfoss.app.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import net.planetfoss.app.R
import net.planetfoss.app.ui.components.REPORT_ADDRESS
import net.planetfoss.app.ui.components.openOutsideApp
import net.planetfoss.app.ui.theme.ContentMaxWidth
import net.planetfoss.app.ui.theme.MetaStyle
import net.planetfoss.app.ui.theme.Radius
import net.planetfoss.app.ui.theme.Space

/** The website's /kontakt/ page, adapted to the app (without the form): mail, where to go with what, social media, source note, FAQ, who is behind it. */
private val FAQ = listOf(
    R.string.contact_faq1_q to R.string.contact_faq1_a,
    R.string.contact_faq2_q to R.string.contact_faq2_a,
    R.string.contact_faq3_q to R.string.contact_faq3_a,
    R.string.contact_faq4_q to R.string.contact_faq4_a,
)

/** Opens the mail app with the address filled in; without a mail app a message names the address. */
internal fun writeMail(context: Context) {
    val mail = Intent(Intent.ACTION_SENDTO, android.net.Uri.parse("mailto:")).putExtra(Intent.EXTRA_EMAIL, arrayOf(REPORT_ADDRESS))
    try {
        context.startActivity(mail)
    } catch (_: ActivityNotFoundException) {
        android.widget.Toast.makeText(context, context.getString(R.string.reply_report_no_mail, REPORT_ADDRESS), android.widget.Toast.LENGTH_LONG).show()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.contact)) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = ContentMaxWidth).fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = Space.xl),
            ) {
                Card(
                    Modifier.padding(horizontal = Space.l, vertical = Space.xs).fillMaxWidth(),
                    shape = Radius.card,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(Modifier.padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                        Text(stringResource(R.string.contact_intro_t), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                        Text(stringResource(R.string.contact_intro), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(REPORT_ADDRESS, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold))
                        Button(onClick = { writeMail(context) }) { Text(stringResource(R.string.contact_mail_btn)) }
                    }
                }

                Heading(R.string.contact_where)
                LinkRow(R.string.contact_tip_t, R.string.contact_tip_h, stringResource(R.string.contact_tip_url))
                LinkRow(R.string.contact_event_t, R.string.contact_event_h, stringResource(R.string.contact_event_url))
                LinkRow(R.string.contact_bug_t, R.string.contact_bug_h, "https://github.com/freiversum/planetfoss-android/issues")

                Heading(R.string.contact_social)
                LinkRow(R.string.mastodon_name, null, "https://mastodon.social/@planetfoss", "@planetfoss@mastodon.social")
                LinkRow(R.string.bluesky_name, null, "https://bsky.app/profile/planetfoss.net", "@planetfoss.net")
                Text(stringResource(R.string.contact_dm), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = Space.l))

                Card(
                    Modifier.padding(horizontal = Space.l, vertical = Space.l).fillMaxWidth(),
                    shape = Radius.card,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    Column(Modifier.padding(Space.l), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                        Text(stringResource(R.string.contact_source_t), style = MaterialTheme.typography.titleSmall)
                        Text(stringResource(R.string.contact_source), style = MaterialTheme.typography.bodyMedium)
                    }
                }

                Heading(R.string.contact_faq)
                Column(Modifier.padding(horizontal = Space.l), verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    FAQ.forEach { (q, a) -> FaqItem(q, a) }
                }

                Heading(R.string.contact_who)
                Text(
                    stringResource(R.string.contact_who_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Space.l),
                )
                Row(Modifier.padding(horizontal = Space.s)) {
                    TextButton(onClick = { openOutsideApp(context, "https://planetfoss.net/impressum/") }) { Text(stringResource(R.string.imprint)) }
                    TextButton(onClick = { openOutsideApp(context, "https://planetfoss.net/datenschutz/") }) { Text(stringResource(R.string.privacy_policy)) }
                }
            }
        }
    }
}

@Composable
private fun Heading(res: Int) {
    Text(
        stringResource(res),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = Space.l, end = Space.l, top = Space.l, bottom = Space.xs).semantics { heading() },
    )
}

/** A row that opens a page in the user's browser; [subtitle] overrides the hint line (e.g. the account name). */
@Composable
private fun LinkRow(title: Int, hint: Int?, url: String, subtitle: String? = null) {
    val context = LocalContext.current
    ListItem(
        headlineContent = { Text(stringResource(title)) },
        supportingContent = if (hint != null || subtitle != null) { { if (subtitle != null) Text(subtitle, style = MetaStyle) else Text(stringResource(hint!!), style = MaterialTheme.typography.bodyMedium) } } else null,
        trailingContent = { Icon(painterResource(R.drawable.ic_open_in_new), null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(role = Role.Button) { openOutsideApp(context, url) },
    )
}

@Composable
private fun FaqItem(q: Int, a: Int) {
    var open by rememberSaveable(q) { mutableStateOf(false) }
    Card(
        Modifier.fillMaxWidth().clickable(role = Role.Button) { open = !open },
        shape = Radius.card,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(Modifier.padding(horizontal = Space.l, vertical = Space.m)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(q), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Text(if (open) "−" else "+", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = Space.m))
            }
            if (open) {
                Text(stringResource(a), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = Space.s))
            }
        }
    }
}
