package com.labteto.dshmobile.core.uisync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** CSS-pixel rectangles from the page, turned into view pixels, and who gets each touch. */
class UiSyncHitRegionTest {

    private val pet = UiSyncRect("pet", x = 294.0, y = 631.0, w = 72.0, h = 73.0)
    private val treat = UiSyncRect("treat", x = 300.0, y = 760.0, w = 80.0, h = 36.0)

    @Test
    fun `rectangles scale by the page dpr into view pixels`() {
        val region = UiSyncHitRegion.of(UiSyncPageMessage.HitRects(dpr = 2.0, viewport = null, rects = listOf(pet)), fallbackScale = 3f)
        assertEquals(1, region.count)
        assertEquals(listOf(588f, 1262f, 732f, 1408f), region.bounds(0))
        assertTrue(region.contains(588f, 1262f))
        assertTrue(region.contains(731.9f, 1407.9f))
        // Half open: the right and bottom edges belong to the chat below.
        assertFalse(region.contains(732f, 1300f))
        assertFalse(region.contains(600f, 1408f))
        assertFalse(region.contains(587.9f, 1300f))
    }

    @Test
    fun `the display density stands in when the page sent no dpr`() {
        val region = UiSyncHitRegion.of(UiSyncPageMessage.HitRects(dpr = null, viewport = null, rects = listOf(pet)), fallbackScale = 2.625f)
        assertEquals(listOf(294f * 2.625f, 631f * 2.625f, 366f * 2.625f, 704f * 2.625f), region.bounds(0))
    }

    @Test
    fun `a point inside any rectangle is inside the region`() {
        val region = UiSyncHitRegion.of(listOf(pet, treat), scale = 1f)
        assertTrue(region.contains(300f, 700f))
        assertTrue(region.contains(379f, 795f))
        assertFalse(region.contains(10f, 10f))
        assertFalse(region.contains(200f, 780f))
    }

    @Test
    fun `nothing is inside an empty region or at a point that is not a number`() {
        assertTrue(UiSyncHitRegion.Empty.isEmpty)
        assertFalse(UiSyncHitRegion.Empty.contains(0f, 0f))
        val region = UiSyncHitRegion.of(listOf(pet), 1f)
        assertFalse(region.contains(Float.NaN, 650f))
        assertFalse(region.contains(300f, Float.POSITIVE_INFINITY))
    }

    @Test
    fun `an unusable scale or empty rectangles give the empty region`() {
        assertSame(UiSyncHitRegion.Empty, UiSyncHitRegion.of(listOf(pet), 0f))
        assertSame(UiSyncHitRegion.Empty, UiSyncHitRegion.of(listOf(pet), Float.NaN))
        assertSame(UiSyncHitRegion.Empty, UiSyncHitRegion.of(emptyList(), 2f))
        val flat = UiSyncRect("flat", 10.0, 10.0, 1e-9, 5.0)
        assertSame(UiSyncHitRegion.Empty, UiSyncHitRegion.of(listOf(flat), 1f))
        val huge = UiSyncRect("huge", 1e39, 0.0, 10.0, 10.0)
        assertSame(UiSyncHitRegion.Empty, UiSyncHitRegion.of(listOf(huge), 1f))
    }

    @Test
    fun `a gesture that starts on an item goes to the web view whole`() {
        val router = UiSyncTouchRouter()
        router.region = UiSyncHitRegion.of(listOf(pet), 1f)
        router.enabled = true
        assertTrue(router.onDown(300f, 650f))
        assertTrue(router.gestureToWeb)
        router.onGestureEnd()
        assertFalse(router.gestureToWeb)
    }

    @Test
    fun `a gesture that starts outside every item stays native`() {
        val router = UiSyncTouchRouter()
        router.region = UiSyncHitRegion.of(listOf(pet, treat), 1f)
        router.enabled = true
        // The composer, the transcript, the top bar: all outside the plugin items.
        assertFalse(router.onDown(100f, 780f))
        assertFalse(router.onDown(200f, 300f))
        assertFalse(router.gestureToWeb)
    }

    @Test
    fun `a layer that is not enabled takes nothing even on an item`() {
        val router = UiSyncTouchRouter()
        router.region = UiSyncHitRegion.of(listOf(pet), 1f)
        assertFalse(router.onDown(300f, 650f))
        assertFalse(router.claims(300f, 650f))
        router.enabled = true
        assertTrue(router.claims(300f, 650f))
        router.region = UiSyncHitRegion.Empty
        assertFalse(router.claims(300f, 650f))
    }

    @Test
    fun `each rectangle keeps the item it belongs to`() {
        val region = UiSyncHitRegion.of(listOf(pet, treat), scale = 1f)
        assertEquals("pet", region.item(0))
        assertEquals("treat", region.item(1))
        assertEquals("pet", region.itemAt(300f, 650f))
        assertEquals("treat", region.itemAt(379f, 795f))
        assertNull(region.itemAt(10f, 10f))
        assertNull(UiSyncHitRegion.Empty.itemAt(0f, 0f))
    }

    @Test
    fun `a dropped rectangle does not shift the item names of the rest`() {
        val flat = UiSyncRect("flat", 10.0, 10.0, 0.0, 5.0)
        val region = UiSyncHitRegion.of(listOf(flat, treat), scale = 1f)
        assertEquals(1, region.count)
        assertEquals("treat", region.item(0))
    }

    @Test
    fun `where two rectangles overlap the one listed last wins`() {
        // A plugin dialog is listed after the item that opened it.
        val dialog = UiSyncRect("dialog", x = 280.0, y = 600.0, w = 100.0, h = 200.0)
        val region = UiSyncHitRegion.of(listOf(pet, dialog), scale = 1f)
        assertEquals("dialog", region.itemAt(300f, 650f))
    }

    private fun holdRouter(): UiSyncTouchRouter = UiSyncTouchRouter().apply {
        region = UiSyncHitRegion.of(listOf(pet), 1f)
        enabled = true
        holdEnabled = true
    }

    @Test
    fun `a still finger on an item becomes a hold the app takes`() {
        val router = holdRouter()
        assertTrue(router.onDown(300f, 650f))
        assertTrue(router.holdPending)
        router.onMove(303f, 652f, slop = 8f)
        assertTrue(router.holdPending)
        assertTrue(router.onHoldTimeout())
        assertTrue(router.gestureTaken)
        assertFalse(router.holdPending)
        assertEquals("pet", router.itemAtDown())
        // Only once per gesture.
        assertFalse(router.onHoldTimeout())
        router.onGestureEnd()
        assertFalse(router.gestureTaken)
        assertFalse(router.gestureToWeb)
    }

    @Test
    fun `a finger that moves past the slop is a drag for the page and never a hold`() {
        val router = holdRouter()
        router.onDown(300f, 650f)
        router.onMove(300f, 659f, slop = 8f)
        assertFalse(router.holdPending)
        assertFalse(router.onHoldTimeout())
        assertFalse(router.gestureTaken)
        assertTrue(router.gestureToWeb)
        // Coming back to the start does not make it a hold again.
        router.onMove(300f, 650f, slop = 8f)
        assertFalse(router.onHoldTimeout())
    }

    @Test
    fun `a second finger ends any chance of a hold`() {
        val router = holdRouter()
        router.onDown(300f, 650f)
        router.onExtraPointer()
        assertFalse(router.onHoldTimeout())
        assertTrue(router.gestureToWeb)
    }

    @Test
    fun `no hold while holds are off or outside every item`() {
        val router = holdRouter()
        router.holdEnabled = false
        router.onDown(300f, 650f)
        assertFalse(router.holdPending)
        assertFalse(router.onHoldTimeout())
        router.onGestureEnd()
        router.holdEnabled = true
        // On the chat: the gesture is native, so nothing of it is the layer's to take.
        assertFalse(router.onDown(100f, 100f))
        assertFalse(router.holdPending)
        assertFalse(router.onHoldTimeout())
    }

    @Test
    fun `a hold that ends before the timer leaves the next gesture clean`() {
        val router = holdRouter()
        router.onDown(300f, 650f)
        router.onGestureEnd()
        assertFalse(router.onHoldTimeout())
        assertTrue(router.onDown(301f, 651f))
        assertTrue(router.holdPending)
    }
}
