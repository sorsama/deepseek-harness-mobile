package com.labteto.dshmobile.ui.screens.main

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.labteto.dshmobile.data.SessionRow
import com.labteto.dshmobile.shared.resources.Res
import com.labteto.dshmobile.shared.resources.chatlist_needs_action
import com.labteto.dshmobile.shared.resources.ux_b_collapsed
import com.labteto.dshmobile.shared.resources.ux_b_expanded
import com.labteto.dshmobile.ui.components.FeatherIcons
import com.labteto.dshmobile.ui.components.MascotMark
import com.labteto.dshmobile.ui.components.MascotState
import com.labteto.dshmobile.ui.components.clickable
import com.labteto.dshmobile.ui.theme.DsAnimations
import com.labteto.dshmobile.ui.theme.DsShapes
import com.labteto.dshmobile.ui.theme.DsSizes
import com.labteto.dshmobile.ui.theme.DsTheme
import com.labteto.dshmobile.ui.theme.DsType
import org.jetbrains.compose.resources.stringResource

/**
 * How tall a drawer must be, in dp at the normal text size, to keep its header and the needs-you card
 * in the column above the list.
 *
 * The title row, the filters and the start bar take about 230dp, and the card is about 140dp tall with a
 * question and 250dp with a command. A phone's portrait drawer has room for all of that and a list; a
 * phone on its side (360 to 400dp tall) has room for the header and nothing else, so a card there left
 * no session rows at all (the list is the last thing the column measures).
 */
internal val ShortDrawerHeight = 500.dp

/**
 * Whether the drawer is too short to keep its header in the column above the list. A short drawer
 * pins only the brand row (the gear and the harness), makes the title row, the filters, the search field
 * and the needs-you card (as a [NeedsYouStrip], which opens the card on request) the list's own first
 * items, so they scroll away, and trims a few spacers.
 *
 * Judged on [height] as the person sees it, so [fontScale] counts: the header and the card are text, and
 * at 200% a 900dp drawer has no more room than a 450dp one at the normal size. A text size below the
 * normal one does not make a drawer any taller.
 */
internal fun drawerIsShort(height: Dp, fontScale: Float): Boolean =
    height / fontScale.coerceAtLeast(1f) < ShortDrawerHeight

/**
 * The needs-you card of a drawer that is too short for it ([drawerIsShort]): one line of mascot, label
 * and the session's title, 48dp tall whatever the card would have held.
 *
 * It is the card's handle. The whole strip is one button that opens the card ([open] is whether it is)
 * and the chevron turns to say so. The title is the only part of the session the strip repeats; the
 * command and the two decisions are on the card, where there is room to read the command before
 * approving it. See [NeedsYouCard], which takes the whole drawer while it is open.
 */
@Composable
fun NeedsYouStrip(session: SessionRow, open: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val colors = DsTheme.colors
    val state = stringResource(if (open) Res.string.ux_b_expanded else Res.string.ux_b_collapsed)
    val rotation by animateFloatAsState(
        targetValue = if (open) 90f else 0f,
        animationSpec = DsAnimations.chevron,
        label = "needsYouStrip",
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = DsShapes.block,
        color = colors.bgLayer1,
        border = BorderStroke(1.dp, colors.warnSecondary),
    ) {
        Row(
            modifier = Modifier
                .clickable(role = Role.Button, onClick = onToggle)
                .semantics(mergeDescendants = true) { stateDescription = state }
                .heightIn(min = DsSizes.touchTarget)
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MascotMark(state = MascotState.NeedsYou, size = 24.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(Res.string.chatlist_needs_action).uppercase(),
                    style = DsType.label12,
                    color = colors.warnLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    displaySessionTitle(session),
                    style = DsType.std14Strong,
                    color = colors.labelPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                FeatherIcons.ChevronRight,
                contentDescription = null,
                tint = colors.labelTertiary,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer { rotationZ = rotation },
            )
        }
    }
}

/**
 * Lays [this] out and keeps it composed, but places nothing while [hidden]: it draws nothing, takes no
 * touch and is not in the accessibility tree, and keeps all of its state (the list's scroll position, a
 * held row, the pull to refresh).
 *
 * The short drawer uses it to give the whole drawer to the opened needs-you card without throwing the
 * list away behind it.
 */
internal fun Modifier.notPlacedWhen(hidden: Boolean): Modifier =
    if (!hidden) {
        this
    } else {
        layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) {}
        }
    }
