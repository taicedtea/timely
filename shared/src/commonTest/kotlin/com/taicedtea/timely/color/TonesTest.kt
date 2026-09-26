package com.taicedtea.timely.color

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TonesTest {
    @Test
    fun lightSurfacesGetInkAndDarkOnesGetPaper() {
        assertEquals(Ink, surfaceTones("#FFB186").text)
        assertEquals(Paper, surfaceTones("#3F5470").text)
        assertTrue(surfaceTones("#FFB186").isLight)
    }

    @Test
    fun softenedTextStaysReadableOnEveryPreset() {
        (LightPastels + DarkPastels).forEach { hex ->
            val tones = surfaceTones(hex)
            val muted = blend(tones.text, tones.background, tones.mutedAlpha)
            assertTrue(contrast(muted, tones.background) >= MinTextContrast, "muted text on $hex")
        }
    }

    @Test
    fun whiteWashLabelIsReadable() {
        listOf("#FFB186", "#3F5470", "#808080").forEach { hex ->
            val (alpha, label) = whiteWash(hex)
            val washed = blend(Rgb(255, 255, 255), hex.toRgbOrPaper(), alpha)
            assertTrue(contrast(label, washed) >= MinTextContrast, "Done label on $hex")
        }
    }

    @Test
    fun appTonesFlipBetweenDayAndNight() {
        assertEquals(Paper, appTones(isDay = true).background)
        assertEquals(Ink, appTones(isDay = false).background)
    }

    @Test
    fun badHexFallsBackToPaper() {
        assertEquals(Paper, "nope".toRgbOrPaper())
    }
}
