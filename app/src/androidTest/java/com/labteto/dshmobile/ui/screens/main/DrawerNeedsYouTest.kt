package com.labteto.dshmobile.ui.screens.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.labteto.dshmobile.data.SessionRow
import com.labteto.dshmobile.ui.theme.DshTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * The needs-you card of a drawer too short to keep it whole.
 *
 * On a landscape phone the card and the drawer's own header took the drawer's whole height and the
 * session list under them was measured at nothing. A short drawer now shows a one-line strip; tapping it
 * opens the card in place of the whole drawer, where the card is never taller than the space it is given,
 * its buttons are never cut, and the title and the command between them scroll; its header closes it
 * again. The words are English, which is what the run uses (`Res` of :sharedUi is not readable from
 * this module).
 */
class DrawerNeedsYouTest {

    @get:Rule val compose = createComposeRule()

    private val session = SessionRow(
        sessionId = "s1",
        title = "Fix the mobile menu",
        running = true,
        blank = false,
        parentSessionId = null,
        origin = null,
        cwd = null,
        agentPreset = null,
        updatedAt = 0L,
        pendingInteraction = "approval",
    )

    private val shortCommand = "echo kernel-ok && echo node-ok && echo git-ok"
    private val longCommand = "cd build && rm -rf cache dist coverage && npm ci --prefer-offline && npm run lint -- --max-warnings 0 " +
        "&& npm run test -- --coverage --runInBand && npm run build && tar czf ../release-bundle.tgz dist && echo done"

    private fun show(fontScale: Float = 1f, content: @Composable () -> Unit) {
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                DshTheme { content() }
            }
        }
    }

    // ---- The strip ----

    @Test
    fun theStripIsOneShortLineAtTheNormalTextSize() {
        show { Box(Modifier.width(268.dp)) { NeedsYouStrip(session, open = false, onToggle = {}, modifier = Modifier.testTag("strip")) } }
        val strip = compose.onNodeWithTag("strip").getUnclippedBoundsInRoot()
        assertTrue("the strip is a touch target or more (${(strip.bottom - strip.top)})", (strip.bottom - strip.top) >= 47.5.dp)
        assertTrue("the strip is about one line, not a card (${(strip.bottom - strip.top)})", (strip.bottom - strip.top) <= 60.dp)
        compose.onNodeWithText("Fix the mobile menu").assertIsDisplayed()
        compose.onNodeWithText("NEEDS YOU").assertIsDisplayed()
    }

    @Test
    fun theStripStaysAFractionOfTheCardAtDoubleTextToo() {
        show(fontScale = 2f) { Box(Modifier.width(268.dp)) { NeedsYouStrip(session, open = false, onToggle = {}, modifier = Modifier.testTag("strip")) } }
        val strip = compose.onNodeWithTag("strip").getUnclippedBoundsInRoot()
        assertTrue("two lines of double text are still under 115dp (${(strip.bottom - strip.top)})", (strip.bottom - strip.top) <= 115.dp)
    }

    @Test
    fun tappingTheStripReportsOneToggle() {
        var toggles = 0
        show { Box(Modifier.width(268.dp)) { NeedsYouStrip(session, open = false, onToggle = { toggles++ }, modifier = Modifier.testTag("strip")) } }
        compose.onNodeWithTag("strip").performClick()
        assertEquals(1, toggles)
    }

    // ---- The card in the space the short drawer gives it ----

    private fun card(command: String?, onApprove: (() -> Unit)? = {}) = @Composable {
        NeedsYouCard(
            session = session,
            approvalTool = "pwsh",
            approvalReason = command,
            onReview = {},
            onApprove = onApprove,
            bounded = true,
            onCollapse = {},
        )
    }

    private fun assertInside(space: String, text: String) {
        val box = compose.onNodeWithTag(space).getUnclippedBoundsInRoot()
        val node = compose.onNodeWithText(text).getUnclippedBoundsInRoot()
        assertTrue("$text starts inside the space (top ${node.top} of ${box.top})", node.top >= box.top - 0.5.dp)
        assertTrue("$text ends inside the space (bottom ${node.bottom} of ${box.bottom})", node.bottom <= box.bottom + 0.5.dp)
    }

    @Test
    fun aCardInALowSpaceKeepsBothButtonsInsideIt() {
        show { Box(Modifier.width(268.dp).height(170.dp).testTag("space")) { card(shortCommand)() } }
        assertInside("space", "Review")
        assertInside("space", "Approve")
    }

    @Test
    fun aLongCommandInALowSpaceStillKeepsReviewInsideIt() {
        show { Box(Modifier.width(268.dp).height(170.dp).testTag("space")) { card(longCommand)() } }
        assertInside("space", "Review")
        // The card scrolls what is between the header and the buttons, and offers no one-tap approval.
        compose.onNode(hasScrollAction()).assertExists()
        compose.onNodeWithText("Approve").assertDoesNotExist()
    }

    @Test
    fun largerTextInALowSpaceStillKeepsTheButtonsInside() {
        show(fontScale = 1.5f) { Box(Modifier.width(268.dp).height(220.dp).testTag("space")) { card(shortCommand)() } }
        assertInside("space", "Review")
        assertInside("space", "Approve")
    }

    @Test
    fun aCardInARoomySpaceNeedsNoScroll() {
        show { Box(Modifier.width(268.dp).height(500.dp).testTag("space")) { card(shortCommand)() } }
        assertInside("space", "Review")
        assertInside("space", "Approve")
        compose.onNodeWithText("Fix the mobile menu").assertIsDisplayed()
    }

    // ---- The opened card ----

    @Test
    fun theHeaderOfAnOpenedCardClosesItAndTheButtonsDoNot() {
        var closed = 0
        var reviewed = 0
        show {
            Box(Modifier.width(268.dp).height(300.dp)) {
                NeedsYouCard(
                    session = session,
                    approvalTool = "pwsh",
                    approvalReason = shortCommand,
                    onReview = { reviewed++ },
                    onApprove = {},
                    bounded = true,
                    onCollapse = { closed++ },
                )
            }
        }
        compose.onNodeWithText("Review").performClick()
        assertEquals("Review opens the session and leaves the card alone", 0, closed)
        assertEquals(1, reviewed)
        compose.onNodeWithText("NEEDS YOU").performClick()
        assertEquals("the header closes the card", 1, closed)
    }

    @Test
    fun theHeaderOfAnOpenedCardIsATouchTarget() {
        show { Box(Modifier.width(268.dp).height(300.dp).testTag("space")) { card(shortCommand)() } }
        val header = compose.onNodeWithText("NEEDS YOU").getUnclippedBoundsInRoot()
        assertTrue("the header is at least 48dp tall (${header.bottom - header.top})", header.bottom - header.top >= 47.5.dp)
    }
}
