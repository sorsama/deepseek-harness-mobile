package com.labteto.dshmobile.ui.screens.main

import androidx.compose.ui.unit.dp
import com.labteto.dshmobile.testing.assertEquals
import com.labteto.dshmobile.testing.assertFalse
import com.labteto.dshmobile.testing.assertTrue
import kotlin.test.Test

/**
 * The two rules behind the landscape drawer: when the needs-you card gives way to a strip so that the
 * session list keeps its room, and when the "DSH" wordmark gives way so that the Settings gear stays
 * on the row. Real windows in dp: a phone in portrait (about 850dp of drawer), the same phone on its
 * side (about 393dp, or 360dp on a smaller one), and the docked list's content width there (about 225
 * to 270dp).
 */
class DrawerCompactRulesTest {

    // ---- Short drawer: strip or card ----

    @Test
    fun aPhoneDrawerInPortraitKeepsTheWholeCard() {
        assertFalse(drawerIsShort(850.dp, fontScale = 1f))
        assertFalse(drawerIsShort(640.dp, fontScale = 1f))
    }

    @Test
    fun aPhoneOnItsSideGetsTheStrip() {
        assertTrue(drawerIsShort(393.dp, fontScale = 1f))
        assertTrue(drawerIsShort(360.dp, fontScale = 1f))
        assertTrue(drawerIsShort(320.dp, fontScale = 1f))
    }

    @Test
    fun theLineIsFiveHundredDpAtTheNormalTextSize() {
        assertFalse(drawerIsShort(500.dp, fontScale = 1f))
        assertTrue(drawerIsShort(499.dp, fontScale = 1f))
    }

    @Test
    fun largerTextCountsAsLessRoom() {
        // The same portrait phone: whole at 130 and 150 percent, a strip at 200 percent.
        assertFalse(drawerIsShort(850.dp, fontScale = 1.3f))
        assertFalse(drawerIsShort(850.dp, fontScale = 1.5f))
        assertTrue(drawerIsShort(850.dp, fontScale = 2f))
        // And a window that is already short stays short.
        assertTrue(drawerIsShort(393.dp, fontScale = 1.3f))
    }

    @Test
    fun smallerTextDoesNotMakeADrawerTaller() {
        assertTrue(drawerIsShort(480.dp, fontScale = 0.8f))
        assertFalse(drawerIsShort(520.dp, fontScale = 0.8f))
    }

    // ---- Brand row: wordmark or not ----

    @Test
    fun thePillWantsItsLabelPlusWhatIsDrawnAroundIt() {
        // 12dp a side, a 7dp dot, a 6dp gap, and with the caret another 6dp and 14dp.
        assertEquals(97f, harnessPillNaturalWidth(40.dp, hasCaret = true).value, 0.01f)
        assertEquals(77f, harnessPillNaturalWidth(40.dp, hasCaret = false).value, 0.01f)
    }

    @Test
    fun thePillNeverWantsMoreThanItsCapOrLessThanATouchTarget() {
        assertEquals(168f, harnessPillNaturalWidth(400.dp, hasCaret = true).value, 0.01f)
        assertEquals(48f, harnessPillNaturalWidth(0.dp, hasCaret = false).value, 0.01f)
    }

    @Test
    fun aRoomyRowKeepsTheWordmark() {
        // A phone's drawer: 268dp of content, a 102dp pill, a 42dp wordmark and the gear.
        assertTrue(brandShowsWordmark(268.dp, wordmark = 42.dp, pill = 102.dp, gap = 4.dp, actionWidth = 48.dp))
    }

    @Test
    fun aRowThatWouldSqueezeThePillDropsTheWordmark() {
        // 30 + 4 + 42 + 4 + 102 + 4 + 48 = 234dp wanted, and the docked list of a small landscape phone has 225.
        assertFalse(brandShowsWordmark(225.dp, wordmark = 42.dp, pill = 102.dp, gap = 4.dp, actionWidth = 48.dp))
        assertTrue(brandShowsWordmark(234.dp, wordmark = 42.dp, pill = 102.dp, gap = 4.dp, actionWidth = 48.dp))
    }

    @Test
    fun largeTextWithALongHostNameDropsTheWordmarkToo() {
        // At 200 percent the wordmark is 80dp and the pill hits its 168dp cap.
        assertFalse(brandShowsWordmark(268.dp, wordmark = 80.dp, pill = 168.dp, gap = 4.dp, actionWidth = 48.dp))
    }

    @Test
    fun withNoGearThereIsMoreRoomForTheWordmark() {
        // 30 + 4 + 42 + 4 + 102 = 182dp wanted with nothing to open Settings.
        assertTrue(brandShowsWordmark(190.dp, wordmark = 42.dp, pill = 102.dp, gap = 4.dp, actionWidth = 0.dp))
        assertFalse(brandShowsWordmark(190.dp, wordmark = 42.dp, pill = 102.dp, gap = 4.dp, actionWidth = 48.dp))
    }
}
