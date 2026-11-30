package com.labteto.dshmobile.distribution

import com.labteto.dshmobile.runtime.BuiltInHarnessHost
import com.labteto.dshmobile.ui.screens.connect.BuiltInHarness
import com.labteto.dshmobile.update.BackgroundUpdateCheck
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

/** The GitHub distribution: the real built-in harness and the real background update check. */
@Module
@InstallIn(SingletonComponent::class)
abstract class DistributionModule {
    @Binds
    abstract fun builtInHarness(impl: BuiltInHarnessHost): BuiltInHarness

    @Binds
    abstract fun backgroundChecks(impl: UpdateBackgroundChecks): BackgroundChecks
}

@Singleton
class UpdateBackgroundChecks @Inject constructor(
    private val update: BackgroundUpdateCheck,
) : BackgroundChecks {
    override suspend fun runIfDue() = update.runIfDue()
}
