package com.labteto.dshmobile.ui.addons

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.labteto.dshmobile.R
import com.labteto.dshmobile.ui.components.DsSwitch
import com.labteto.dshmobile.ui.components.rememberDsHaptics
import com.labteto.dshmobile.ui.theme.DsShapes
import com.labteto.dshmobile.ui.theme.DsSpacing
import com.labteto.dshmobile.ui.theme.DsTheme
import com.labteto.dshmobile.ui.theme.DsType

/** Test tag on the Details card's switch row. */
internal const val UI_ADDONS_HERE_TAG = "ui-addons-here"

/**
 * The chat's own add-on switch, in its Details: show the add-ons in this chat, or hide them here.
 *
 * The same mark the hold menu on an add-on sets, and the way to undo it: once hidden there is
 * nothing over the chat left to hold. It is also the way for anyone who cannot hold an add-on
 * (TalkBack, a keyboard): every native control stays reachable by swiping through the chat anyway,
 * and this takes the add-ons out of the picture altogether. Nothing shows where add-ons cannot
 * appear for this host (no companion, the device switch off, no item for the phone) or no session
 * is open. Laid out like the other Details rows: icon, words, and the switch, with the whole row
 * as its target.
 */
@Composable
internal fun UiAddonsHereCard(sessionId: String?) {
    val host = LocalUiAddonsHost.current ?: return
    val offered by host.offered.collectAsStateWithLifecycle()
    // Read so the switch follows a hide from the hold menu, or from another window, at once.
    val hiddenKeys by host.hiddenKeys.collectAsStateWithLifecycle()
    if (!offered || sessionId == null) return
    val shown = remember(hiddenKeys, sessionId) { !host.hiddenIn(sessionId) }
    val colors = DsTheme.colors
    val haptics = rememberDsHaptics()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = DsShapes.block,
        color = colors.bgLayer1,
        border = BorderStroke(1.dp, colors.borderL2),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .testTag(UI_ADDONS_HERE_TAG)
                .toggleable(value = shown, role = Role.Switch) {
                    haptics.toggle(it)
                    host.setHiddenIn(sessionId, !it)
                }
                .heightIn(min = 56.dp)
                .padding(horizontal = DsSpacing.medium, vertical = DsSpacing.small),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(DsSpacing.medium),
        ) {
            Icon(Icons.Outlined.Extension, contentDescription = null, Modifier.size(20.dp), tint = colors.labelSecondary)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.ua_here_switch), style = DsType.rowTitle, color = colors.labelPrimary)
                Text(stringResource(R.string.ua_here_hint), style = DsType.small13, color = colors.labelTertiary)
            }
            DsSwitch(checked = shown, onCheckedChange = null)
        }
    }
}
