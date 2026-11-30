package com.labteto.dshmobile.distribution

import androidx.compose.runtime.Composable
import com.labteto.dshmobile.connection.AppSettings
import com.labteto.dshmobile.ui.screens.settings.SettingsViewModel

/** No built-in harness on Google Play: nothing to show, and the Termux card keeps its plain name. */
@Composable
@Suppress("UNUSED_PARAMETER")
fun BuiltInSettingsSection(viewModel: SettingsViewModel, settings: AppSettings): Boolean = false

/** No updater on Google Play: Settings, About shows the version and nothing to check. */
@Composable
@Suppress("UNUSED_PARAMETER")
fun UpdateSettingsRows(settings: AppSettings, onSet: ((AppSettings) -> AppSettings) -> Unit) = Unit
