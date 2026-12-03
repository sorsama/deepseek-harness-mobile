package com.labteto.dshmobile.core.wire

/**
 * How often the client pings the mux, and so how long a dead link can go unnoticed (one to two
 * intervals: a ping still unanswered at the next tick ends the socket).
 *
 * The harness pings every 2 s and drops a client after two missed pongs, but those pings are
 * answered inside the platform's WebSocket stack and never reach application code, so the client
 * cannot use them as a read deadline. When a network switch leaves the socket half-open (no reset
 * ever arrives), the app's general 20 s interval meant 20 to 40 s of a frozen transcript before the
 * reconnect. A ping every 5 s costs a few bytes on a link the harness already pings twice as often.
 *
 * Shared by the OkHttp mux (`WsChannel`) and the Darwin one (`DarwinMuxSocket`).
 */
const val MUX_PING_INTERVAL_MS = 5_000L

/**
 * The decision half of a client ping: has the last ping been answered by the time the next one is due?
 *
 * It holds no clock and no socket. A caller runs [tick] once per interval and [pongReceived] when the
 * platform reports an answer, and both must come one at a time (the Darwin socket calls them from its
 * serial delegate queue).
 *
 * Rules:
 * - A tick with nothing outstanding sends a new ping, numbered, and remembers it.
 * - A tick that finds the previous ping still unanswered reports the link dead. Once dead, every
 *   further tick reports dead and never pings again.
 * - A pong clears the outstanding ping only when it answers the current one. A late pong for an older
 *   ping (the platform can deliver one after a newer ping went out) proves nothing about the link now.
 */
class MuxLiveness {
    private var nextSeq = 0L
    private var outstanding = NONE
    private var dead = false

    /** What a tick decided. */
    sealed interface Verdict {
        /** Send a ping and report its answer with [pongReceived] using [seq]. */
        class Ping(val seq: Long) : Verdict

        /** The previous ping was never answered: the link is gone. */
        object Dead : Verdict
    }

    /** One interval has passed. */
    fun tick(): Verdict {
        if (dead || outstanding != NONE) {
            dead = true
            return Verdict.Dead
        }
        nextSeq += 1
        outstanding = nextSeq
        return Verdict.Ping(nextSeq)
    }

    /** The platform reported an answer to ping [seq]. Only the current ping's answer counts. */
    fun pongReceived(seq: Long) {
        if (!dead && seq == outstanding) outstanding = NONE
    }

    private companion object {
        const val NONE = -1L
    }
}
