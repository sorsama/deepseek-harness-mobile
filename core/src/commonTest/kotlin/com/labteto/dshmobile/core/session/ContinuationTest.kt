package com.labteto.dshmobile.core.session

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * When a failed turn can be continued. The projection's wire view is `SessionSeq | null`
 * (`packages/api/session-controller/src/continuation.ts`, harness 0.2.2-rc.5); the rest is what the
 * official composer checks before it offers the action (`ui-conversation/src/client/input/hub.ts`).
 */
class ContinuationTest {

    private fun projections(value: JsonElement?): Map<String, JsonElement> =
        if (value == null) emptyMap() else mapOf(CONVERSATION_CONTINUATION_PROJECTION to value)

    private fun seq(
        value: JsonElement?,
        running: Boolean = false,
        isChild: Boolean = false,
        queued: Int = 0,
    ): Long? = continuableFailureSeq(projections(value), running, isChild, queued)

    @Test
    fun theProjectionNamesTheFailedTurnEnd() {
        assertEquals(41L, seq(JsonPrimitive(41)))
        assertEquals(0L, seq(JsonPrimitive(0)))
    }

    @Test
    fun nullOrAbsentMeansNothingToContinue() {
        // Null is the harness saying no; absent is a harness from before the projection existed.
        assertNull(seq(JsonNull))
        assertNull(seq(null))
    }

    @Test
    fun aValueThatIsNotASequenceNumberIsIgnored() {
        assertNull(seq(JsonPrimitive("41")))
        assertNull(seq(JsonPrimitive(true)))
        assertNull(seq(JsonPrimitive(-1)))
        assertNull(seq(JsonPrimitive(1.5)))
    }

    @Test
    fun aRunningSessionAChildAndAWaitingQueueAllWithholdIt() {
        val value = JsonPrimitive(41)
        assertNull(seq(value, running = true))
        assertNull(seq(value, isChild = true))
        assertNull(seq(value, queued = 1))
    }
}
