package com.labteto.dshmobile.distribution

import android.content.Intent
import com.labteto.dshmobile.distribution.tips.TipJar
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The Google Play distribution starts one thing of its own: settling tips. A tip paid with a slow
 * method is pending when the app closes and has to be consumed once it clears, or Play refunds it.
 */
@Singleton
class DistributionStartup @Inject constructor(private val tipJar: TipJar) {
    fun start() = tipJar.syncInBackground()
}

/** No intent means anything to this distribution. */
@Suppress("UNUSED_PARAMETER")
fun handleDistributionIntent(intent: Intent?) = Unit
