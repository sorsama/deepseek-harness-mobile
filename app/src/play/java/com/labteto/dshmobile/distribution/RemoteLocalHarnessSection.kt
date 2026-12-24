package com.labteto.dshmobile.distribution

import androidx.compose.runtime.Composable
import com.labteto.dshmobile.connection.AppSettings

/** No built-in harness on Google Play. */
@Composable
@Suppress("UNUSED_PARAMETER")
fun remoteLocalHarnessSection(
    settings: AppSettings,
    port: Int,
    onLeaveLoopback: () -> Unit,
    onSetAutoStart: (Boolean) -> Unit,
): Boolean = false
