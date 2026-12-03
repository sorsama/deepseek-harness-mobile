package com.labteto.dshmobile.core.wire

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class MuxLivenessTest {

    @Test
    fun firstTickSendsAPing() {
        val liveness = MuxLiveness()
        val verdict = assertIs<MuxLiveness.Verdict.Ping>(liveness.tick())
        assertEquals(1L, verdict.seq)
    }

    @Test
    fun aTickAfterAPongPingsAgain() {
        val liveness = MuxLiveness()
        val first = assertIs<MuxLiveness.Verdict.Ping>(liveness.tick())
        liveness.pongReceived(first.seq)
        val second = assertIs<MuxLiveness.Verdict.Ping>(liveness.tick())
        assertEquals(2L, second.seq)
    }

    @Test
    fun aTickWithoutAPongReportsDead() {
        val liveness = MuxLiveness()
        liveness.tick()
        assertSame(MuxLiveness.Verdict.Dead, liveness.tick())
    }

    @Test
    fun aLatePongForAnOlderPingDoesNotCount() {
        val liveness = MuxLiveness()
        val first = assertIs<MuxLiveness.Verdict.Ping>(liveness.tick())
        liveness.pongReceived(first.seq)
        val second = assertIs<MuxLiveness.Verdict.Ping>(liveness.tick())
        // The first ping's answer arrives a second time, after the second ping went out.
        liveness.pongReceived(first.seq)
        assertSame(MuxLiveness.Verdict.Dead, liveness.tick())
        assertEquals(2L, second.seq)
    }

    @Test
    fun nothingHappensAfterDead() {
        val liveness = MuxLiveness()
        val first = assertIs<MuxLiveness.Verdict.Ping>(liveness.tick())
        assertSame(MuxLiveness.Verdict.Dead, liveness.tick())
        liveness.pongReceived(first.seq)
        assertSame(MuxLiveness.Verdict.Dead, liveness.tick())
        assertSame(MuxLiveness.Verdict.Dead, liveness.tick())
    }
}
