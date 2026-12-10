package com.labteto.dshmobile.core.session

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * Continuing a turn that failed, from harness 0.2.2-rc.2
 * (`packages/api/session-controller/src/continuation.ts`).
 *
 * The session's `conversationContinuation` projection is the sequence number of the `turn/end` a
 * reader may ask the model to pick up from, or null. The harness sets it only for a turn the reader
 * started that ended in a failure worth repeating as it is (a rate limit, a server or transport
 * fault, a timeout, an empty or cut-off reply) and clears it when the next turn starts.
 *
 * The request is an ordinary `session/prompt` with no content at all, queued. The harness records
 * it as a `user/message` whose `source.kind` is [RETRY_SOURCE_KIND] and whose content is empty, and
 * answers `session/agent-busy` when there is nothing to continue any more. An older harness has no
 * such projection, so nothing here applies to it, and refuses an empty prompt as a bad request.
 */
const val CONVERSATION_CONTINUATION_PROJECTION: String = "conversationContinuation"

/** `source.kind` of the empty message a continue request is recorded as. */
const val RETRY_SOURCE_KIND: String = "retry"

/**
 * The failed `turn/end` the open session can be continued from right now, or null.
 *
 * The projection alone is not the answer, and the official client checks the same things before it
 * offers the action: nothing may be running, nothing may be waiting in the queue (the harness would
 * refuse, since that input is what runs next), and the session must be the reader's own. A subagent
 * child is driven by its parent.
 */
fun continuableFailureSeq(
    projections: Map<String, JsonElement>,
    running: Boolean,
    isChild: Boolean,
    queued: Int,
): Long? {
    if (running || isChild || queued > 0) return null
    val value = projections[CONVERSATION_CONTINUATION_PROJECTION] as? JsonPrimitive ?: return null
    if (value.isString) return null
    return value.longOrNull?.takeIf { it >= 0 }
}
