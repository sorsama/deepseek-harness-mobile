package com.labteto.dshmobile.distribution

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.labteto.dshmobile.R
import com.labteto.dshmobile.distribution.tips.TipJar
import com.labteto.dshmobile.distribution.tips.TipNotice
import com.labteto.dshmobile.distribution.tips.TipPhase
import com.labteto.dshmobile.ui.components.DsBottomSheet
import com.labteto.dshmobile.ui.components.DsRowItem
import com.labteto.dshmobile.ui.theme.DsSpacing
import com.labteto.dshmobile.ui.theme.DsTheme
import com.labteto.dshmobile.ui.theme.DsType
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class TipJarViewModel @Inject constructor(val tipJar: TipJar) : ViewModel()

/**
 * Settings, About: one row that opens the tip sheet. Tips are the only money the app asks for, they
 * are optional and they unlock nothing. Google Play distribution only; the GitHub one links to
 * GitHub Sponsors instead.
 */
@Composable
fun SupportSettingsRows() {
    var open by remember { mutableStateOf(false) }
    DsRowItem(
        title = stringResource(R.string.support_tip_row),
        showChevron = true,
        onClick = { open = true },
    )
    if (open) TipSheet(onDismiss = { open = false })
}

@Composable
private fun TipSheet(onDismiss: () -> Unit) {
    val jar = hiltViewModel<TipJarViewModel>().tipJar
    // The connection to Play exists exactly while the sheet does.
    DisposableEffect(jar) {
        jar.acquire()
        onDispose { jar.release() }
    }
    val state by jar.state.collectAsStateWithLifecycle()
    val host = LocalContext.current.findActivity()
    val colors = DsTheme.colors
    DsBottomSheet(title = stringResource(R.string.support_tip_title), onDismiss = onDismiss) {
        Text(stringResource(R.string.support_tip_note), style = DsType.small13, color = colors.labelTertiary)
        when (state.phase) {
            TipPhase.Loading -> Text(stringResource(R.string.common_loading), style = DsType.small13, color = colors.labelTertiary)
            TipPhase.Unavailable -> Text(stringResource(R.string.support_tip_unavailable), style = DsType.std14, color = colors.labelSecondary)
            TipPhase.Ready -> Column(verticalArrangement = Arrangement.spacedBy(DsSpacing.tiny)) {
                state.products.forEach { product ->
                    DsRowItem(
                        title = product.name.ifBlank { product.price },
                        trailing = {
                            if (product.name.isNotBlank()) Text(product.price, style = DsType.std14, color = colors.labelPrimary)
                        },
                        onClick = if (state.busy || host == null) null else ({ jar.buy(host, product.id) }),
                    )
                }
            }
        }
        // A canceled purchase says nothing; the rest gets one calm line.
        state.notice?.let { notice ->
            val text = when (notice) {
                TipNotice.Thanks -> R.string.support_tip_thanks
                TipNotice.Pending -> R.string.support_tip_pending
                TipNotice.Unavailable -> R.string.support_tip_unavailable
            }
            // The phase line already says it when the whole jar is unavailable.
            if (!(notice == TipNotice.Unavailable && state.phase == TipPhase.Unavailable)) {
                Text(stringResource(text), style = DsType.std14, color = colors.labelPrimary)
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
