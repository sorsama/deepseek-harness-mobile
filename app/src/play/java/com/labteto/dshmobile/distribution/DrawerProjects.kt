package com.labteto.dshmobile.distribution

import androidx.compose.runtime.Composable
import com.labteto.dshmobile.ui.screens.main.DrawerProjects
import com.labteto.dshmobile.ui.screens.main.SessionDrawerDialogs

/** No built-in harness on Google Play, so no projects in the sessions drawer. */
@Composable
@Suppress("UNUSED_PARAMETER")
fun rememberDrawerProjects(dialogs: SessionDrawerDialogs, onClose: () -> Unit): DrawerProjects? = null
