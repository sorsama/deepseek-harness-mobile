package com.labteto.dshmobile.core.wire

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

/** When a default-network report should restart the harness connection, and how often. */
class DefaultNetworkWatchTest {

    @Test
    fun theFirstReportIsTheStartingStateNotAChange() = runTest {
        var kicks = 0
        val watch = DefaultNetworkWatch(backgroundScope, debounceMs = 400) { kicks++ }
        watch.onAvailable("wifi-1")
        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(0, kicks)
    }

    @Test
    fun aNewDefaultNetworkReconnectsOnceTheDebounceHasPassed() = runTest {
        var kicks = 0
        val watch = DefaultNetworkWatch(backgroundScope, debounceMs = 400) { kicks++ }
        watch.onAvailable("wifi-1")
        watch.onLost("wifi-1")
        watch.onAvailable("cell-1")
        advanceTimeBy(399)
        runCurrent()
        assertEquals(0, kicks, "not before the debounce")
        advanceTimeBy(2)
        runCurrent()
        assertEquals(1, kicks)
    }

    @Test
    fun theSameNetworkReportedAgainChangesNothing() = runTest {
        var kicks = 0
        val watch = DefaultNetworkWatch(backgroundScope, debounceMs = 400) { kicks++ }
        watch.onAvailable("wifi-1")
        watch.onAvailable("wifi-1")
        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(0, kicks)
    }

    @Test
    fun aFlappingSwitchCostsOneReconnect() = runTest {
        var kicks = 0
        val watch = DefaultNetworkWatch(backgroundScope, debounceMs = 400) { kicks++ }
        watch.onAvailable("wifi-1")
        watch.onAvailable("cell-1")
        advanceTimeBy(100)
        watch.onAvailable("wifi-2")
        advanceTimeBy(100)
        watch.onAvailable("cell-1")
        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(1, kicks)
    }

    @Test
    fun aNetworkThatComesBackAfterALossIsAChange() = runTest {
        var kicks = 0
        val watch = DefaultNetworkWatch(backgroundScope, debounceMs = 400) { kicks++ }
        watch.onAvailable("wifi-1")
        watch.onLost("wifi-1")
        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(0, kicks, "a loss alone has nothing to reconnect to")
        watch.onAvailable("wifi-1")
        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(1, kicks)
    }

    @Test
    fun theChangeIsStampedWhenItWasReportedNotWhenTheDebounceEnded() = runTest {
        val stamps = mutableListOf<Long>()
        val watch = DefaultNetworkWatch(backgroundScope, debounceMs = 400, clock = { testScheduler.currentTime }) { stamps.add(it) }
        watch.onAvailable("wifi-1")
        advanceTimeBy(1_000)
        watch.onAvailable("cell-1")
        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(listOf(1_000L), stamps)
    }

    @Test
    fun cancelDropsAPendingReconnect() = runTest {
        var kicks = 0
        val watch = DefaultNetworkWatch(backgroundScope, debounceMs = 400) { kicks++ }
        watch.onAvailable("wifi-1")
        watch.onAvailable("cell-1")
        watch.cancel()
        advanceTimeBy(1_000)
        runCurrent()
        assertEquals(0, kicks)
    }
}
