package com.labteto.dshmobile.distribution

import android.content.Intent
import com.labteto.dshmobile.runtime.RuntimeUpdates
import com.labteto.dshmobile.runtime.workspace.ProjectOperations
import com.labteto.dshmobile.ui.screens.runtime.OpenRuntimeControls
import javax.inject.Inject
import javax.inject.Singleton

/** What the GitHub distribution starts with the process: harness updates, and the projects root. */
@Singleton
class DistributionStartup @Inject constructor(
    // Harness updates: the daily check, the notifications and automatic installs.
    private val runtimeUpdates: RuntimeUpdates,
    // Projects of the built-in harness: the Files app's root follows the install.
    private val projects: ProjectOperations,
) {
    fun start() {
        runtimeUpdates.start()
        projects.start()
    }
}

/** A harness update notification was tapped: the activity is asked to open its control page. */
fun handleDistributionIntent(intent: Intent?) = OpenRuntimeControls.from(intent)
