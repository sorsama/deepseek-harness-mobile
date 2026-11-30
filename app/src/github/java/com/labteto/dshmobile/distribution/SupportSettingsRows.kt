package com.labteto.dshmobile.distribution

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import com.labteto.dshmobile.R
import com.labteto.dshmobile.ui.components.DsRowItem

private const val SPONSOR_URL = "https://github.com/sponsors/sorsama"

/**
 * Settings, About: a link to GitHub Sponsors, the only way money reaches the project from this
 * distribution. No billing here; the Google Play distribution has a tip jar in the same place.
 */
@Composable
fun SupportSettingsRows() {
    val uriHandler = LocalUriHandler.current
    DsRowItem(
        title = stringResource(R.string.support_sponsor_row),
        showChevron = true,
        onClick = { runCatching { uriHandler.openUri(SPONSOR_URL) } },
    )
}
