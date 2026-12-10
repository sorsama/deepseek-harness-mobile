package com.labteto.dshmobile.core.wire

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Turns the platform's default-network reports into "reconnect now" decisions for [ConnectionLoop].
 *
 * The mux socket is bound to the network it was opened on. When the phone's default network moves
 * (Wi-Fi to mobile data and back), that socket either dies at once or, if the old network lingers,
 * keeps working until the system tears the old network down about 30 s later and kills it mid-turn.
 * Reconnecting as soon as the new network is the default avoids both the backoff left over from the
 * first failure and that second, delayed drop.
 *
 * Rules:
 * - The first report is the starting state, not a change: registering a callback reports the
 *   current default straight away.
 * - A report for the network already in use changes nothing. Capability updates of one network are
 *   not reports at all; the platform adapter passes only "available" and "lost".
 * - A network that comes back after a loss is a change, even under the same id.
 * - Changes are debounced by [debounceMs], so a switch that flaps several times costs one reconnect,
 *   on whichever network won.
 *
 * Calls must arrive one at a time (Android delivers network callbacks on one thread); [onChange] runs
 * on [scope] and is given the [clock] reading taken when the change was reported (before the
 * debounce), so a caller can tell a connection opened after the change, which already rides the new
 * network, from one that predates it.
 */
class DefaultNetworkWatch(
    private val scope: CoroutineScope,
    private val debounceMs: Long = DEFAULT_DEBOUNCE_MS,
    private val clock: () -> Long = { 0L },
    private val onChange: (changedAt: Long) -> Unit,
) {
    private var seen = false
    private var current: String? = null
    private var pending: Job? = null

    /** [network] became the default network. */
    fun onAvailable(network: String) {
        if (!seen) {
            seen = true
            current = network
            return
        }
        if (network == current) return
        current = network
        val changedAt = clock()
        pending?.cancel()
        pending = scope.launch {
            delay(debounceMs)
            onChange(changedAt)
        }
    }

    /** [network] was lost. Nothing to reconnect to yet; the next [onAvailable] decides. */
    fun onLost(network: String) {
        seen = true
        if (network == current) current = null
    }

    /** Drop a pending reconnect, for when the connection itself is being stopped. */
    fun cancel() {
        pending?.cancel()
        pending = null
    }

    companion object {
        /** Long enough to fold a flapping switch into one reconnect, short enough to go unnoticed. */
        const val DEFAULT_DEBOUNCE_MS = 400L
    }
}
