package com.labteto.dshmobile.ui.screens.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.labteto.dshmobile.connection.ConnectionPhase
import com.labteto.dshmobile.ui.theme.DshTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * The drawer's top row keeps the Settings gear: on screen, a 48dp target, at the end of the row, at any
 * pane width and text size.
 *
 * The docked list of a landscape phone has about 225 to 270dp of content. The wordmark and a pill that
 * took its full width (up to 168dp) were laid out first and the gear got what was left, so at a larger
 * text size it sat past the pane's edge (the gear showed as a sliver at 200 percent). The wordmark now
 * gives way first and the pill shrinks to what is left.
 */
class DrawerBrandRowTest {

    @get:Rule val compose = createComposeRule()

    private fun show(
        widthDp: Int,
        fontScale: Float = 1f,
        host: String = "10.0.2.2",
        direction: LayoutDirection = LayoutDirection.Ltr,
        settings: Boolean = true,
    ) {
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(base.density, fontScale),
                LocalLayoutDirection provides direction,
            ) {
                DshTheme {
                    Box(Modifier.width(widthDp.dp).testTag("root")) {
                        DrawerBrandRow(
                            hostName = host,
                            phase = ConnectionPhase.CONNECTED,
                            onPill = {},
                            onSettings = if (settings) ({}) else null,
                        )
                    }
                }
            }
        }
    }

    /** The gear is whole inside the pane and a 48dp target; the pill is inside it too. */
    private fun assertGearAndPillInside(widthDp: Int, scale: Float, host: String = "10.0.2.2") {
        val root = compose.onNodeWithTag("root").getUnclippedBoundsInRoot()
        val gear = compose.onNodeWithContentDescription("Settings").getUnclippedBoundsInRoot()
        assertTrue("the gear starts inside the pane at ${widthDp}dp x$scale (left ${gear.left})", gear.left >= root.left - 0.5.dp)
        assertTrue("the gear ends inside the pane at ${widthDp}dp x$scale (right ${gear.right} of ${root.right})", gear.right <= root.right + 0.5.dp)
        assertTrue("the gear is a 48dp target at ${widthDp}dp x$scale (${(gear.right - gear.left)} by ${(gear.bottom - gear.top)})", (gear.right - gear.left) >= 47.5.dp && (gear.bottom - gear.top) >= 47.5.dp)
        val pill = compose.onNodeWithText(host, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("the harness pill is inside the pane at ${widthDp}dp x$scale (right ${pill.right})", pill.right <= gear.left + 0.5.dp)
        assertTrue("the harness pill starts inside the pane at ${widthDp}dp x$scale", pill.left >= root.left - 0.5.dp)
    }

    @Test
    fun aPhoneDrawerKeepsTheWordmarkThePillAndTheGear() {
        show(widthDp = 340)
        assertGearAndPillInside(340, 1f)
        compose.onNodeWithText("DSH").assertIsDisplayed()
    }

    @Test
    fun theDockedPaneKeepsTheGearAtThirteenHundredths() {
        show(widthDp = 268, fontScale = 1.3f)
        assertGearAndPillInside(268, 1.3f)
    }

    @Test
    fun theDockedPaneKeepsTheGearAtOneAndAHalf() {
        show(widthDp = 268, fontScale = 1.5f)
        assertGearAndPillInside(268, 1.5f)
    }

    @Test
    fun theDockedPaneKeepsTheGearAtDouble() {
        show(widthDp = 268, fontScale = 2f)
        assertGearAndPillInside(268, 2f)
        // The wordmark is what gave way for it.
        compose.onAllNodesWithText("DSH").assertCountEquals(0)
    }

    @Test
    fun aSmallerPaneKeepsTheGearAtTheNormalTextSize() {
        show(widthDp = 225, fontScale = 1f)
        assertGearAndPillInside(225, 1f)
    }

    @Test
    fun aSmallerPaneKeepsTheGearAtThirteenHundredths() {
        show(widthDp = 225, fontScale = 1.3f)
        assertGearAndPillInside(225, 1.3f)
    }

    @Test
    fun theNarrowestPaneAtDoubleStillKeepsTheGear() {
        show(widthDp = 190, fontScale = 2f)
        val root = compose.onNodeWithTag("root").getUnclippedBoundsInRoot()
        val gear = compose.onNodeWithContentDescription("Settings").getUnclippedBoundsInRoot()
        assertTrue("the gear ends inside the pane (right ${gear.right} of ${root.right})", gear.right <= root.right + 0.5.dp)
        assertTrue("the gear is a 48dp target", (gear.right - gear.left) >= 47.5.dp && (gear.bottom - gear.top) >= 47.5.dp)
    }

    @Test
    fun aLongHostNameShortensItsLabelRatherThanPushOutTheGear() {
        show(widthDp = 225, fontScale = 1f, host = "deepseek-harness.example.internal")
        val root = compose.onNodeWithTag("root").getUnclippedBoundsInRoot()
        val gear = compose.onNodeWithContentDescription("Settings").getUnclippedBoundsInRoot()
        assertTrue("the gear ends inside the pane (right ${gear.right} of ${root.right})", gear.right <= root.right + 0.5.dp)
    }

    @Test
    fun inARightToLeftLanguageTheGearIsAtTheLeftEdge() {
        show(widthDp = 268, fontScale = 1.5f, direction = LayoutDirection.Rtl)
        val root = compose.onNodeWithTag("root").getUnclippedBoundsInRoot()
        val gear = compose.onNodeWithContentDescription("Settings").getUnclippedBoundsInRoot()
        assertTrue("the gear is at the left edge (left ${gear.left})", gear.left <= root.left + 0.5.dp)
        assertTrue("the gear is a 48dp target", (gear.right - gear.left) >= 47.5.dp)
    }

    @Test
    fun withNoSettingsThereIsNoGear() {
        show(widthDp = 268, settings = false)
        compose.onAllNodesWithContentDescription("Settings").assertCountEquals(0)
    }
}
