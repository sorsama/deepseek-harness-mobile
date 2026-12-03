package com.labteto.dshmobile.ios

import com.labteto.dshmobile.core.wire.DefaultNetworkWatch
import kotlin.concurrent.Volatile
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import platform.Network.nw_interface_get_name
import platform.Network.nw_interface_get_type
import platform.Network.nw_interface_type_cellular
import platform.Network.nw_interface_type_loopback
import platform.Network.nw_interface_type_other
import platform.Network.nw_interface_type_wifi
import platform.Network.nw_interface_type_wired
import platform.Network.nw_path_enumerate_interfaces
import platform.Network.nw_path_get_status
import platform.Network.nw_path_monitor_cancel
import platform.Network.nw_path_monitor_create
import platform.Network.nw_path_monitor_set_queue
import platform.Network.nw_path_monitor_set_update_handler
import platform.Network.nw_path_monitor_start
import platform.Network.nw_path_status_satisfied
import platform.darwin.dispatch_queue_create

/**
 * Feeds [DefaultNetworkWatch] from the system's path monitor: the iOS counterpart of the Android
 * `registerDefaultNetworkCallback` in `ConnectionManager`.
 *
 * `NWPathMonitor` reports the state of the whole device's connectivity every time it changes, and
 * the first report is the current state, which the watch treats as the starting state and not a
 * change. Each report is boiled down to one key naming the interface traffic would leave on (the
 * first one the path lists, which is the preferred one), such as `en0/wifi` or `pdp_ip0/cellular`:
 *
 * - A path that is satisfied and has an interface is `watch.onAvailable(key)`. The watch ignores a
 *   key it already has, so the path gaining a second interface or changing its cost flags is not a
 *   change, and Wi-Fi to mobile data (or back) is.
 * - A path that is not satisfied, or that lists no interface, is `watch.onLost(previous key)`, when
 *   there was one. The next satisfied path then counts as a change even if it is the same interface,
 *   which is right: a socket opened before the loss does not survive it.
 *
 * Everything runs on one serial dispatch queue the monitor owns, which is the one-call-at-a-time
 * delivery [DefaultNetworkWatch] requires, and also guards [lastKey].
 *
 * One instance watches until [stop]; after that it reports nothing and cannot be started again.
 */
@OptIn(ExperimentalForeignApi::class)
internal class IosDefaultNetwork(private val watch: DefaultNetworkWatch) {
    private val monitor = nw_path_monitor_create()
    private var lastKey: String? = null

    @Volatile
    private var stopped = false

    /** Start reporting. Does nothing the second time. */
    fun start() {
        if (stopped) return
        val queue = dispatch_queue_create("com.labteto.dshmobile.default-network", null)
        nw_path_monitor_set_queue(monitor, queue)
        nw_path_monitor_set_update_handler(monitor) { path ->
            if (stopped || path == null) return@nw_path_monitor_set_update_handler
            val key = if (nw_path_get_status(path) == nw_path_status_satisfied) primaryInterface(path) else null
            val previous = lastKey
            lastKey = key
            when {
                key != null -> watch.onAvailable(key)
                previous != null -> watch.onLost(previous)
            }
        }
        nw_path_monitor_start(monitor)
    }

    /** Stop reporting and drop a change the watch was about to act on. */
    fun stop() {
        if (stopped) return
        stopped = true
        nw_path_monitor_cancel(monitor)
        watch.cancel()
    }

    /** `name/type` of the first interface [path] lists, or null when it lists none. */
    private fun primaryInterface(path: platform.Network.nw_path_t): String? {
        var key: String? = null
        nw_path_enumerate_interfaces(path) { iface ->
            val name = nw_interface_get_name(iface)?.toKString().orEmpty()
            key = "$name/${typeName(nw_interface_get_type(iface))}"
            // The first one is the preferred one: stop here.
            false
        }
        return key
    }

    private fun typeName(type: UInt): String = when (type) {
        nw_interface_type_wifi -> "wifi"
        nw_interface_type_cellular -> "cellular"
        nw_interface_type_wired -> "wired"
        nw_interface_type_loopback -> "loopback"
        nw_interface_type_other -> "other"
        else -> "type$type"
    }
}
