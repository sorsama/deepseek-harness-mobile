package com.labteto.dshmobile.ui.theme

import com.labteto.dshmobile.testing.assertEquals
import com.labteto.dshmobile.testing.assertTrue
import kotlin.test.Test

class SeasonalComposerEffectsTest {

    @Test
    fun winterFrostGeometry_isDeterministic_andHasValidRevealBounds() {
        val a = buildWinterFrostGeometry(width = 960f, height = 280f, density = 3f)
        val b = buildWinterFrostGeometry(width = 960f, height = 280f, density = 3f)
        assertEquals(a, b)
        assertTrue("expected dendritic frost segments", a.segments.size >= 30)
        assertTrue("expected micro rime grains", a.grains.size >= 100)
        a.segments.forEach { seg ->
            assertTrue("revealStart in [0,1)", seg.revealStart in 0f..1f)
            assertTrue("revealEnd > revealStart", seg.revealEnd > seg.revealStart && seg.revealEnd <= 1f)
            assertTrue("positive stroke width", seg.widthPx > 0f)
            // Keep the middle text area of the composer unobstructed by corner frost.
            assertTrue("segment stays outside center text zone", seg.x2 <= 960f * 0.18f || seg.x2 >= 960f * 0.74f)
        }
        a.grains.forEach { grain ->
            assertTrue("grain x in bounds", grain.x in 0f..960f)
            assertTrue("grain y in bounds", grain.y in 0f..280f)
            assertTrue("grain revealAt in [0,1]", grain.revealAt in 0f..1f)
            assertTrue("grain stays outside center text zone", grain.x <= 960f * 0.18f || grain.x >= 960f * 0.78f)
        }
    }

    @Test
    fun snowRidgePoints_sitAboveTopEdge_andTaperAtCorners() {
        val pts = buildSnowRidgePoints(width = 960f, insetX = 40f, maxThicknessPx = 10f)
        assertTrue("ridge should have points", pts.size >= 10)
        assertEquals(0f, pts.first().y)
        assertEquals(0f, pts.last().y)
        assertTrue("middle of ridge should rise above top edge", pts[pts.size / 2].y < -1f)
        pts.forEach { pt ->
            assertTrue("x stays inside corner insets", pt.x in 40f..920f)
            assertTrue("y stays on or above top edge", pt.y <= 0f)
        }
    }

    @Test
    fun halloweenAndLunarGeometries_areDeterministic_andSafeForZeroSize() {
        val webA = buildHalloweenWebGeometry(width = 960f, height = 280f, density = 3f)
        val webB = buildHalloweenWebGeometry(width = 960f, height = 280f, density = 3f)
        assertEquals(webA, webB)
        assertTrue("expected cobweb strands", webA.strands.size >= 20)
        assertTrue("expected cobweb dewdrops", webA.dewdrops.isNotEmpty())

        val lunarA = buildLunarGeometry(width = 960f, height = 280f, density = 3f)
        val lunarB = buildLunarGeometry(width = 960f, height = 280f, density = 3f)
        assertEquals(lunarA, lunarB)
        assertTrue("expected gold flecks", lunarA.flecks.size >= 50)
        assertTrue("expected corner filigree lines", lunarA.lines.size >= 6)

        assertTrue("zero-size frost is empty", buildWinterFrostGeometry(0f, 0f, 3f).segments.isEmpty())
        assertTrue("zero-size web is empty", buildHalloweenWebGeometry(0f, 0f, 3f).strands.isEmpty())
        assertTrue("zero-size lunar is empty", buildLunarGeometry(0f, 0f, 3f).flecks.isEmpty())
    }

    @Test
    fun ambientParticles_areEmptyForNone_andUseSeamlessIntegerCycles() {
        assertTrue("None has zero particles", buildAmbientParticles(SeasonalTheme.None).isEmpty())
        listOf(SeasonalTheme.Winter, SeasonalTheme.Halloween, SeasonalTheme.LunarNewYear).forEach { theme ->
            val particles = buildAmbientParticles(theme)
            assertTrue("${theme.key} has particles", particles.size in 14..30)
            particles.forEach { p ->
                assertTrue("xFraction in (0,1)", p.xFraction in 0f..1f)
                assertTrue("speedCycles is positive integer", p.speedCycles >= 1)
                assertTrue("sizeDp is restrained", p.sizeDp in 0.5f..2.5f)
            }
        }
    }
}
