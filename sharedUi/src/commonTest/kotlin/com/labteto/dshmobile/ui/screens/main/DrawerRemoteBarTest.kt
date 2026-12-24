package com.labteto.dshmobile.ui.screens.main

import androidx.compose.ui.unit.dp
import com.labteto.dshmobile.connection.ConnectionPhase
import com.labteto.dshmobile.connection.HostConfig
import com.labteto.dshmobile.testing.assertEquals
import com.labteto.dshmobile.testing.assertFalse
import com.labteto.dshmobile.testing.assertTrue
import com.labteto.dshmobile.ui.components.StateDotState
import kotlin.test.Test

class DrawerRemoteBarTest {

    private fun host(
        id: String,
        host: String = "192.168.1.10",
        port: Int = 3080,
        isLoopback: Boolean = false,
        relayDeviceId: String? = null,
        useTls: Boolean = false,
        lastConnectedAt: Long = 0L,
    ) = HostConfig(
        id = id,
        name = id,
        host = host,
        port = port,
        isLoopback = isLoopback,
        useTls = useTls,
        relayDeviceId = relayDeviceId,
        lastConnectedAt = lastConnectedAt,
    )

    @Test
    fun `remoteModeOf classifies local, lan and relay hosts`() {
        assertEquals(RemoteMode.Lan, remoteModeOf(null))
        assertEquals(RemoteMode.Local, remoteModeOf(host("phone", host = "127.0.0.1", isLoopback = true)))
        assertEquals(RemoteMode.Lan, remoteModeOf(host("lan", host = "192.168.1.20")))
        assertEquals(RemoteMode.Relay, remoteModeOf(host("relay", host = "relay.example", relayDeviceId = "dev-1", useTls = true)))
        // A paired relay keeps Relay priority even if reached on loopback via a tunnel.
        assertEquals(RemoteMode.Relay, remoteModeOf(host("tunnel", host = "127.0.0.1", isLoopback = true, relayDeviceId = "dev-2")))
    }

    @Test
    fun `short drawers force compact mode while tall drawers obey user preference`() {
        assertFalse(effectiveRemoteBarCompact(RemoteBarPrefs(compact = false), shortDrawer = false))
        assertTrue(effectiveRemoteBarCompact(RemoteBarPrefs(compact = true), shortDrawer = false))
        assertTrue(effectiveRemoteBarCompact(RemoteBarPrefs(compact = false), shortDrawer = true))
        assertTrue(effectiveRemoteBarCompact(RemoteBarPrefs(compact = true), shortDrawer = true))
    }

    @Test
    fun `chooseRemoteActionRowLayout steps down from full to icon reconnect to stacked`() {
        assertEquals(
            RemoteActionRowLayout.Full,
            chooseRemoteActionRowLayout(rowWidth = 320.dp, disconnectWidth = 120.dp, reconnectWidth = 115.dp, hasReconnect = true),
        )
        assertEquals(
            RemoteActionRowLayout.IconReconnect,
            chooseRemoteActionRowLayout(rowWidth = 250.dp, disconnectWidth = 120.dp, reconnectWidth = 115.dp, hasReconnect = true),
        )
        assertEquals(
            RemoteActionRowLayout.Stacked,
            chooseRemoteActionRowLayout(rowWidth = 200.dp, disconnectWidth = 120.dp, reconnectWidth = 115.dp, hasReconnect = true),
        )
        assertEquals(
            RemoteActionRowLayout.Full,
            chooseRemoteActionRowLayout(rowWidth = 260.dp, disconnectWidth = 120.dp, reconnectWidth = 115.dp, hasReconnect = true, hasCopy = false),
        )
    }

    @Test
    fun `compactRemoteShowsDisconnectLabel hides text only on narrow panes`() {
        assertTrue(compactRemoteShowsDisconnectLabel(rowWidth = 300.dp, disconnectWidth = 116.dp, hasReconnect = true))
        assertFalse(compactRemoteShowsDisconnectLabel(rowWidth = 220.dp, disconnectWidth = 116.dp, hasReconnect = true))
        assertTrue(compactRemoteShowsDisconnectLabel(rowWidth = 220.dp, disconnectWidth = 116.dp, hasReconnect = false))
    }

    @Test
    fun `orderSwitchableHosts pins active host first, sorts others by recency and deduplicates by baseUrl`() {
        val local = host("local", host = "127.0.0.1", isLoopback = true, lastConnectedAt = 100L)
        val lanOlder = host("lan-old", host = "10.0.0.5", lastConnectedAt = 200L)
        val lanNewest = host("lan-new", host = "10.0.0.9", lastConnectedAt = 500L)
        val duplicateLocal = host("local-dup", host = "127.0.0.1", isLoopback = true, lastConnectedAt = 999L)

        val ordered = orderSwitchableHosts(listOf(lanOlder, duplicateLocal, lanNewest), activeHost = local)
        assertEquals(listOf("local", "lan-new", "lan-old"), ordered.map { it.id })

        val withoutActive = orderSwitchableHosts(listOf(lanOlder, lanNewest, local), activeHost = null)
        assertEquals(listOf("lan-new", "lan-old", "local"), withoutActive.map { it.id })
    }

    @Test
    fun `connectionPhaseDot maps each connection phase`() {
        assertEquals(StateDotState.Done, connectionPhaseDot(ConnectionPhase.CONNECTED))
        assertEquals(StateDotState.Warning, connectionPhaseDot(ConnectionPhase.CONNECTING))
        assertEquals(StateDotState.Warning, connectionPhaseDot(ConnectionPhase.RECONNECTING))
        assertEquals(StateDotState.Idle, connectionPhaseDot(ConnectionPhase.DISCONNECTED))
    }
}
