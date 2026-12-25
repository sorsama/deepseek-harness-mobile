package com.labteto.dshmobile.ui.screens.harnesssettings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.labteto.dshmobile.R
import com.labteto.dshmobile.core.account.AccountController
import com.labteto.dshmobile.models.AccountMonitor
import com.labteto.dshmobile.models.AccountTarget
import com.labteto.dshmobile.ui.LocalSessionStore
import com.labteto.dshmobile.ui.screens.main.FeaturePage
import com.labteto.dshmobile.ui.screens.models.Notice
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** Hands the app-root Account host and in-app harness controls their shared [AccountMonitor]. */
@HiltViewModel
class AccountHostViewModel @Inject constructor(val monitor: AccountMonitor) : ViewModel()

/**
 * The single place the DeepSeek Account screen is hosted at the app root, above every route,
 * BuiltInOverlays, and ModelsScreenHost — so a browser sign-in started from the Connect card,
 * setup wizard, control page, Models screen, or chat survives route transitions underneath it.
 */
@Composable
fun AccountScreenHost(viewModel: AccountHostViewModel = hiltViewModel()) {
    val monitor = viewModel.monitor
    val request by monitor.request.collectAsStateWithLifecycle()
    val shown = request ?: return
    val store = LocalSessionStore.current

    key(shown) {
        val scope = rememberCoroutineScope()
        var target by remember { mutableStateOf<AccountTarget?>(null) }
        var controller by remember { mutableStateOf<AccountController?>(null) }
        var unreachable by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            val resolved = monitor.resolveTarget(shown)
            if (resolved == null) {
                unreachable = true
            } else {
                target = resolved
                controller = AccountController(
                    resolved.port,
                    scope,
                    onSignInChanged = monitor::onSignInChanged,
                ).also { it.load() }
            }
        }

        val activeTarget = target
        val activeController = controller

        LaunchedEffect(activeController, activeTarget?.observeConnectedEvents) {
            if (activeController == null || activeTarget?.observeConnectedEvents != true) return@LaunchedEffect
            store.hostEvents.collect { (event, _) ->
                if (event == "deepseek-account/session-expired") activeController.onSessionExpired()
            }
        }

        when {
            unreachable -> FeaturePage(
                title = stringResource(R.string.acct_title),
                subtitle = stringResource(R.string.acct_summary),
                onClose = monitor::closed,
            ) {
                Notice(stringResource(R.string.common_offline), warning = true)
            }
            activeTarget != null && activeController != null -> AccountPageScreen(
                controller = activeController,
                route = activeTarget.route,
                autoStart = activeTarget.autoStart,
                onClose = monitor::closed,
            )
            else -> FeaturePage(
                title = stringResource(R.string.acct_title),
                subtitle = stringResource(R.string.acct_summary),
                onClose = monitor::closed,
            ) {
                AccountSkeleton()
            }
        }
    }
}
