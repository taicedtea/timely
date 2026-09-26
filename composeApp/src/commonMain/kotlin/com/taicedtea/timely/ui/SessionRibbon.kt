package com.taicedtea.timely.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.taicedtea.timely.theme.Spacing
import com.taicedtea.timely.theme.SurfaceColors
import com.taicedtea.timely.theme.TimelyTheme

// TODO(design): past sessions (under the Timer and in History). No frame yet; built from the Home ribbon.

/**
 * One finished session as a ribbon: a 57pt line like Home's ("**Mon, Aug 24** / 3:20pm – 5:43pm"
 * with the time worked on the right), then any extra lines (pauses) and the notes underneath,
 * inside the same colored band.
 */
@Composable
fun SessionRibbon(
    bold: String,
    light: String?,
    worked: String,
    details: List<String>,
    notes: String?,
    colors: SurfaceColors,
) {
    val type = TimelyTheme.type
    Column(Modifier.fillMaxWidth().background(colors.background)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().height(Spacing.ribbonHeight).padding(horizontal = Spacing.ribbonText),
        ) {
            val label = buildAnnotatedString {
                append(bold)
                light?.let { withStyle(type.ribbonJob.toSpanStyle()) { append(" / $it") } }
            }
            Text(label, style = type.ribbon, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            Text(worked, style = type.ribbonJob, color = colors.text)
        }
        if (details.isNotEmpty() || notes != null) {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(start = Spacing.ribbonText, end = Spacing.ribbonText, bottom = 18.dp),
            ) {
                details.forEach { Text(it, style = type.body, color = colors.muted) }
                notes?.let { Text(it, style = type.body, color = colors.text) }
            }
        }
    }
}
