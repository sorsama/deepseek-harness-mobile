package com.labteto.dshmobile.distribution

import android.content.Context
import com.labteto.dshmobile.distribution.tips.PlayTipBilling
import com.labteto.dshmobile.distribution.tips.TipBilling
import com.labteto.dshmobile.ui.screens.connect.BuiltInHarness
import com.labteto.dshmobile.ui.screens.connect.NoBuiltInHarness
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * The Google Play distribution: no built-in harness (its state is always Unsupported, which is what
 * a phone that cannot run it already shows) and nothing to check in the background.
 */
@Module
@InstallIn(SingletonComponent::class)
object DistributionModule {
    @Provides
    fun builtInHarness(): BuiltInHarness = NoBuiltInHarness

    @Provides
    @Singleton
    fun tipBilling(@ApplicationContext context: Context): TipBilling = PlayTipBilling(context)

    @Provides
    fun backgroundChecks(): BackgroundChecks = object : BackgroundChecks {
        override suspend fun runIfDue() = Unit
    }
}
