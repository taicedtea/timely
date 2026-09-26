package com.taicedtea.timely.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.taicedtea.timely.resources.Res
import com.taicedtea.timely.resources.geist
import com.taicedtea.timely.resources.geist_mono
import org.jetbrains.compose.resources.Font

/** The type scale, measured from the 402pt-wide Figma frames. */
@Immutable
data class TimelyType(
    val wordmark: TextStyle,     // "Timely"
    val display: TextStyle,      // Client name title on Client Detail
    val homeHeader: TextStyle,   // "Recent", "Clients"
    val header: TextStyle,       // "Jobs"
    val listLarge: TextStyle,    // Client names on the Home list (pre-ribbon frames)
    val ribbon: TextStyle,       // Text on Home ribbons
    val ribbonJob: TextStyle,    // " / iOS App": the job half of a Recent ribbon
    val panelLabel: TextStyle,   // "Resume Totim / ios App"
    val listMedium: TextStyle,   // Recent "Client / Job", panel label
    val jobTitle: TextStyle,     // Job row name
    val stat: TextStyle,         // "234 hrs"
    val meta: TextStyle,         // "08/24/2026 03:20pm"
    val body: TextStyle,         // Job description, text fields
    val clock: TextStyle,        // "00:00:00"
    val clockUnit: TextStyle,    // "hr  m  s" under the clock
    val timerTitle: TextStyle,   // Client name on the Timer
    val timerSubtitle: TextStyle,// Job name on the Timer
    val hold: TextStyle,         // "Hold to end"
    val button: TextStyle,       // "END", "SUBMIT", "ADD"
)

@Composable
fun rememberTimelyType(): TimelyType {
    val geist = FontFamily(
        Font(Res.font.geist, FontWeight.Normal),
        Font(Res.font.geist, FontWeight.Medium),
        Font(Res.font.geist, FontWeight.SemiBold),
        Font(Res.font.geist, FontWeight.Bold),
    )
    val geistMono = FontFamily(
        Font(Res.font.geist_mono, FontWeight.Normal),
        Font(Res.font.geist_mono, FontWeight.Bold),
    )

    fun style(size: Int, weight: FontWeight, family: FontFamily = geist) =
        TextStyle(fontFamily = family, fontSize = size.sp, fontWeight = weight)

    return TimelyType(
        wordmark = style(20, FontWeight.Bold),
        display = style(48, FontWeight.Bold),
        homeHeader = style(38, FontWeight.Bold),
        header = style(36, FontWeight.Bold),
        listLarge = style(28, FontWeight.Bold),
        ribbon = style(24, FontWeight.Bold),
        ribbonJob = style(17, FontWeight.Normal),
        panelLabel = style(24, FontWeight.Bold),
        listMedium = style(24, FontWeight.Bold),
        jobTitle = style(28, FontWeight.Medium),
        stat = style(18, FontWeight.SemiBold),
        meta = style(17, FontWeight.SemiBold),
        body = style(16, FontWeight.Normal),
        clock = style(60, FontWeight.Bold, geistMono),
        clockUnit = style(22, FontWeight.Bold),
        timerTitle = style(56, FontWeight.Bold),
        timerSubtitle = style(18, FontWeight.Medium),
        hold = style(26, FontWeight.Bold),
        button = style(28, FontWeight.Bold),
    )
}
