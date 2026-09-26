package com.taicedtea.timely.timer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.taicedtea.timely.theme.Spacing
import com.taicedtea.timely.theme.SurfaceColors
import com.taicedtea.timely.theme.TimelyTheme

// TODO(design): past sessions under the timer. No frame yet; styled like the job rows.

@Composable
fun SessionsHeader(colors: SurfaceColors) {
    Text(
        "Sessions",
        style = TimelyTheme.type.header,
        color = colors.muted,
        modifier = Modifier.padding(start = Spacing.detailEdge, top = 8.dp, bottom = 14.dp),
    )
}

/** One past session: date and time worked, the time range, each pause, then the notes. */
@Composable
fun SessionRow(session: SessionItem, colors: SurfaceColors) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .padding(start = Spacing.detailEdge, end = 36.dp, top = 20.dp, bottom = 22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(session.date, style = TimelyTheme.type.stat, color = colors.text, modifier = Modifier.weight(1f))
            Text(session.worked, style = TimelyTheme.type.stat, color = colors.text)
        }
        Text(session.range, style = TimelyTheme.type.body, color = colors.muted)
        session.pauses.forEach { Text(it, style = TimelyTheme.type.body, color = colors.muted) }
        session.notes?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, style = TimelyTheme.type.body, color = colors.text)
        }
    }
}
