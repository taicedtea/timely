package com.taicedtea.timely.color

import kotlinx.datetime.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class ColorMathTest {
    private val white = Rgb(255, 255, 255)
    private val black = Rgb(0, 0, 0)

    @Test
    fun hexRoundTrips() {
        assertEquals(Rgb(0xFF, 0xB1, 0x86), Rgb.fromHex("#ffb186"))
        assertEquals("#FFB186", Rgb(0xFF, 0xB1, 0x86).toHex())
        assertNull(Rgb.fromHex("orange"))
        assertNull(Rgb.fromHex("#FFF"))
    }

    @Test
    fun contrastMatchesWcagEndpoints() {
        assertEquals(21.0, contrast(black, white), 0.01)
        assertEquals(1.0, contrast(white, white), 0.01)
    }

    @Test
    fun frameColorsGetTheTextTheFramesUse() {
        assertEquals(Ink, readableTextOn(Rgb.fromHex("#FFB186")!!))   // Totim peach → dark text
        assertEquals(Paper, readableTextOn(Rgb.fromHex("#4C795E")!!))  // Home panel green → light text
    }

    @Test
    fun softenedTextKeepsItsAlphaWhenAlreadyReadable() {
        // 67% ink on the peach band is what the frame uses and it's readable, so it stays.
        val band = Rgb.fromHex("#FFB186")!!.band()
        assertEquals(0.67f, readableAlpha(Ink, band, 0.67f))
    }

    @Test
    fun softenedTextIsStrengthenedWhenItWouldFail() {
        val midGray = Rgb(0x80, 0x80, 0x80)
        val alpha = readableAlpha(Paper, midGray, 0.3f, minContrast = 3.0)
        assertTrue(alpha > 0.3f)
        assertTrue(contrast(blend(Paper, midGray, alpha), midGray) >= 3.0)
    }

    @Test
    fun hslProducesExpectedPrimaries() {
        assertEquals(Rgb(255, 0, 0), hslToRgb(0.0, 1.0, 0.5))
        assertEquals(Rgb(0, 255, 0), hslToRgb(120.0, 1.0, 0.5))
        assertEquals(Rgb(0, 0, 255), hslToRgb(240.0, 1.0, 0.5))
    }

    @Test
    fun dayIsSixToSixLocal() {
        val ny = TimeZone.of("America/New_York")
        assertEquals(PastelTone.Dark, pastelToneAt(Instant.parse("2026-08-24T09:59:00Z"), ny)) // 5:59am
        assertEquals(PastelTone.Light, pastelToneAt(Instant.parse("2026-08-24T10:00:00Z"), ny)) // 6:00am
        assertEquals(PastelTone.Light, pastelToneAt(Instant.parse("2026-08-24T21:59:00Z"), ny)) // 5:59pm
        assertEquals(PastelTone.Dark, pastelToneAt(Instant.parse("2026-08-24T22:00:00Z"), ny)) // 6:00pm
    }

    @Test
    fun randomPastelsMatchTheirTone() {
        val random = Random(42)
        repeat(500) {
            assertTrue(Rgb.fromHex(randomPastel(PastelTone.Light, random))!!.isLight())
            assertTrue(!Rgb.fromHex(randomPastel(PastelTone.Dark, random))!!.isLight())
        }
    }

    /** The promise: whatever color a client or job ends up with, every text style on it stays readable. */
    @Test
    fun everyPossibleColorKeepsTextReadable() {
        val random = Random(7)
        val colors = LightPastels + DarkPastels +
            List(1000) { randomPastel(PastelTone.Light, random) } +
            List(1000) { randomPastel(PastelTone.Dark, random) }

        colors.map { Rgb.fromHex(it)!! }.forEach { color ->
            listOf(color, color.band()).forEach { surface ->
                val text = readableTextOn(surface)
                assertTrue(contrast(text, surface) >= MinTextContrast, "full text on ${surface.toHex()}")
                val soft = blend(text, surface, readableAlpha(text, surface, 0.67f))
                assertTrue(contrast(soft, surface) >= MinTextContrast, "soft text on ${surface.toHex()}")
            }
        }
    }
}

class CustomColorTest {
    @Test
    fun hslRoundTrips() {
        val peach = Rgb.fromHex("#FFB186")!!
        val (h, s, l) = peach.toHsl()
        assertEquals(peach, hslToRgb(h, s, l))
    }

    @Test
    fun readableColorsAreLeftAlone() {
        val peach = Rgb.fromHex("#FFB186")!!
        assertEquals(peach, peach.ensureReadable())
    }

    @Test
    fun midTonesAreNudgedUntilTextPasses() {
        val midGray = Rgb(0x76, 0x76, 0x76)
        assertTrue(contrast(readableTextOn(midGray), midGray) < MinTextContrast)
        val fixed = midGray.ensureReadable()
        assertTrue(contrast(readableTextOn(fixed), fixed) >= MinTextContrast)
    }

    /** Any color from the wheel, once nudged, keeps every text style readable on it and on its band. */
    @Test
    fun anyWheelColorEndsUpReadable() {
        val random = Random(11)
        repeat(3000) {
            val picked = Rgb(random.nextInt(256), random.nextInt(256), random.nextInt(256)).ensureReadable()
            listOf(picked, picked.band()).forEach { surface ->
                val text = readableTextOn(surface)
                assertTrue(contrast(text, surface) >= MinTextContrast, "text on ${surface.toHex()} (from ${picked.toHex()})")
                val soft = blend(text, surface, readableAlpha(text, surface, 0.67f))
                assertTrue(contrast(soft, surface) >= MinTextContrast, "soft text on ${surface.toHex()}")
            }
        }
    }
}

class AccentTest {
    @Test
    fun accentIsDarkerOnLightColorsAndLighterOnDarkOnes() {
        val peach = Rgb.fromHex("#FFB186")!!
        val harbor = Rgb.fromHex("#3F5470")!!
        assertTrue(peach.accent().luminance() < peach.luminance())
        assertTrue(harbor.accent().luminance() > harbor.luminance())
    }

    @Test
    fun accentLabelsAreAlwaysReadable() {
        val random = Random(5)
        val colors = LightPastels + DarkPastels + List(2000) { Rgb(random.nextInt(256), random.nextInt(256), random.nextInt(256)).ensureReadable().toHex() }
        colors.map { Rgb.fromHex(it)!!.accent() }.forEach { bar ->
            assertTrue(contrast(readableTextOn(bar), bar) >= MinTextContrast, "label on ${bar.toHex()}")
        }
    }
}
