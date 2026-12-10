package com.labteto.dshmobile.distribution.tips

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TipJarTest {
    private class FakeBilling : TipBilling {
        override var onOutcome: ((PurchaseOutcome) -> Unit)? = null
        var canConnect = true
        var catalog: List<TipProduct>? = listOf(
            TipProduct("tip_large", "Large", "$9.99"),
            TipProduct("tip_small", "Small", "$1.99"),
            TipProduct("tip_medium", "Medium", "$4.99"),
        )
        var owned: List<TipPurchase>? = emptyList()
        var consumeWorks = true
        var launchWorks = true
        val consumed = mutableListOf<String>()
        val launched = mutableListOf<String>()
        var ended = 0
        var connects = 0

        override suspend fun connect(): Boolean { connects++; return canConnect }
        override suspend fun products(ids: List<String>) = catalog
        override suspend fun launch(host: Any, productId: String): Boolean {
            launched += productId
            return launchWorks
        }
        override suspend fun purchases() = owned
        override suspend fun consume(token: String): Boolean {
            if (consumeWorks) consumed += token
            return consumeWorks
        }
        override fun end() { ended++ }
    }

    private fun TestScope.jar(billing: FakeBilling) = TipJar(billing, this)

    private fun purchase(token: String, state: TipPurchaseState, id: String = "tip_small") =
        TipPurchase(listOf(id), token, state)

    @Test
    fun loadedShowsThePlayPricesInTipOrder() = runTest(StandardTestDispatcher()) {
        val billing = FakeBilling()
        val jar = jar(billing)
        jar.acquire()
        advanceUntilIdle()
        val state = jar.state.value
        assertEquals(TipPhase.Ready, state.phase)
        assertEquals(listOf("tip_small", "tip_medium", "tip_large"), state.products.map { it.id })
        assertEquals(listOf("$1.99", "$4.99", "$9.99"), state.products.map { it.price })
        assertNull(state.notice)
    }

    @Test
    fun noConnectionIsUnavailable() = runTest(StandardTestDispatcher()) {
        val billing = FakeBilling().apply { canConnect = false }
        val jar = jar(billing)
        jar.acquire()
        advanceUntilIdle()
        assertEquals(TipPhase.Unavailable, jar.state.value.phase)
    }

    @Test
    fun productsNotCreatedYetAreUnavailable() = runTest(StandardTestDispatcher()) {
        val missing = FakeBilling().apply { catalog = emptyList() }
        val jar1 = jar(missing)
        jar1.acquire()
        advanceUntilIdle()
        assertEquals(TipPhase.Unavailable, jar1.state.value.phase)

        val failed = FakeBilling().apply { catalog = null }
        val jar2 = jar(failed)
        jar2.acquire()
        advanceUntilIdle()
        assertEquals(TipPhase.Unavailable, jar2.state.value.phase)
    }

    @Test
    fun purchasedIsConsumedThenThanked() = runTest(StandardTestDispatcher()) {
        val billing = FakeBilling()
        val jar = jar(billing)
        jar.acquire()
        advanceUntilIdle()
        jar.buy(Any(), "tip_medium")
        advanceUntilIdle()
        assertEquals(listOf("tip_medium"), billing.launched)
        assertEquals(true, jar.state.value.busy)

        billing.onOutcome!!.invoke(PurchaseOutcome.Ok(listOf(purchase("tok-1", TipPurchaseState.Purchased, "tip_medium"))))
        advanceUntilIdle()
        assertEquals(listOf("tok-1"), billing.consumed)
        assertEquals(TipNotice.Thanks, jar.state.value.notice)
        assertFalse(jar.state.value.busy)
    }

    @Test
    fun aPurchaseReportedTwiceIsConsumedOnce() = runTest(StandardTestDispatcher()) {
        val billing = FakeBilling().apply { owned = listOf(purchase("tok-1", TipPurchaseState.Purchased)) }
        val jar = jar(billing)
        jar.acquire()
        advanceUntilIdle()
        assertEquals(listOf("tok-1"), billing.consumed)
        // Play now reports it as consumed; if it still listed it, the consume would simply run again.
        billing.owned = emptyList()
        billing.onOutcome!!.invoke(PurchaseOutcome.Ok(emptyList()))
        advanceUntilIdle()
        assertEquals(listOf("tok-1"), billing.consumed)
    }

    @Test
    fun pendingSaysSoAndIsConsumedWhenItClears() = runTest(StandardTestDispatcher()) {
        val billing = FakeBilling()
        val jar = jar(billing)
        jar.acquire()
        advanceUntilIdle()
        jar.buy(Any(), "tip_small")
        advanceUntilIdle()
        billing.onOutcome!!.invoke(PurchaseOutcome.Ok(listOf(purchase("tok-2", TipPurchaseState.Pending))))
        advanceUntilIdle()
        assertEquals(TipNotice.Pending, jar.state.value.notice)
        assertEquals(emptyList<String>(), billing.consumed)

        // Later the payment clears: the next time the jar is opened it is settled and thanked.
        jar.release()
        billing.owned = listOf(purchase("tok-2", TipPurchaseState.Purchased))
        jar.acquire()
        advanceUntilIdle()
        assertEquals(listOf("tok-2"), billing.consumed)
        assertEquals(TipNotice.Thanks, jar.state.value.notice)
    }

    @Test
    fun canceledSaysNothing() = runTest(StandardTestDispatcher()) {
        val billing = FakeBilling()
        val jar = jar(billing)
        jar.acquire()
        advanceUntilIdle()
        jar.buy(Any(), "tip_small")
        advanceUntilIdle()
        billing.onOutcome!!.invoke(PurchaseOutcome.Canceled)
        advanceUntilIdle()
        assertNull(jar.state.value.notice)
        assertFalse(jar.state.value.busy)
        assertEquals(TipPhase.Ready, jar.state.value.phase)
    }

    @Test
    fun aFailedPurchaseAndAFailedLaunchGiveTheCalmLine() = runTest(StandardTestDispatcher()) {
        val billing = FakeBilling()
        val jar = jar(billing)
        jar.acquire()
        advanceUntilIdle()
        billing.launchWorks = false
        jar.buy(Any(), "tip_small")
        advanceUntilIdle()
        assertEquals(TipNotice.Unavailable, jar.state.value.notice)
        assertFalse(jar.state.value.busy)

        billing.launchWorks = true
        jar.buy(Any(), "tip_small")
        advanceUntilIdle()
        billing.onOutcome!!.invoke(PurchaseOutcome.Failed)
        advanceUntilIdle()
        assertEquals(TipNotice.Unavailable, jar.state.value.notice)
        assertFalse(jar.state.value.busy)
    }

    @Test
    fun aFailedConsumeIsRetriedAtTheNextSync() = runTest(StandardTestDispatcher()) {
        val billing = FakeBilling().apply {
            owned = listOf(purchase("tok-3", TipPurchaseState.Purchased))
            consumeWorks = false
        }
        val jar = jar(billing)
        jar.acquire()
        advanceUntilIdle()
        assertNull(jar.state.value.notice)
        jar.release()
        billing.consumeWorks = true
        jar.acquire()
        advanceUntilIdle()
        assertEquals(listOf("tok-3"), billing.consumed)
        assertEquals(TipNotice.Thanks, jar.state.value.notice)
    }

    @Test
    fun otherProductsAreLeftAlone() = runTest(StandardTestDispatcher()) {
        val billing = FakeBilling().apply { owned = listOf(purchase("tok-9", TipPurchaseState.Purchased, "something_else")) }
        val jar = jar(billing)
        jar.acquire()
        advanceUntilIdle()
        assertEquals(emptyList<String>(), billing.consumed)
    }

    @Test
    fun theConnectionClosesWithTheLastHolderAndBackgroundSyncSettlesSilently() = runTest(StandardTestDispatcher()) {
        val billing = FakeBilling().apply { owned = listOf(purchase("tok-4", TipPurchaseState.Purchased)) }
        val jar = jar(billing)
        jar.syncInBackground()
        advanceUntilIdle()
        assertEquals(listOf("tok-4"), billing.consumed)
        assertEquals(1, billing.ended)
        assertNull(billing.onOutcome)

        jar.acquire()
        jar.acquire()
        advanceUntilIdle()
        jar.release()
        assertEquals(1, billing.ended)
        jar.release()
        assertEquals(2, billing.ended)
    }
}
