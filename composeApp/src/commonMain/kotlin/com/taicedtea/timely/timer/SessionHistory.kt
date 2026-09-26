package com.taicedtea.timely.timer

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.taicedtea.timely.theme.Spacing
import com.taicedtea.timely.theme.SurfaceColors
import com.taicedtea.timely.theme.TimelyTheme
import com.taicedtea.timely.ui.SessionRibbon
import com.taicedtea.timely.ui.SwipeToDelete

// TODO(design): past sessions under the timer. No frame yet; styled like the Home ribbons.

@Composable
fun SessionsHeader(colors: SurfaceColors) {
    Text(
        "Sessions",
        style = TimelyTheme.type.homeHeader,
        color = colors.muted,
        modifier = Modifier.padding(start = Spacing.homeEdge, top = 8.dp, bottom = 4.dp),
    )
}

/** One past session: "Mon, Aug 24 / 3:20pm – 5:43pm", time worked, pauses, notes. Swipe left to delete it. */
@Composable
fun SessionRow(session: SessionItem, colors: SurfaceColors, onDelete: () -> Unit) {
    SwipeToDelete(onDelete = onDelete) { _ ->
        SessionRibbon(
            bold = session.date,
            light = session.range,
            worked = session.worked,
            details = session.pauses,
            notes = session.notes,
            colors = colors,
        )
    }
}
