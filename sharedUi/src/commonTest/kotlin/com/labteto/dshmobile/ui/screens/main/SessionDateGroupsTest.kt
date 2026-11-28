package com.labteto.dshmobile.ui.screens.main

import com.labteto.dshmobile.data.SessionRow
import com.labteto.dshmobile.data.WorkspaceRow
import com.labteto.dshmobile.data.moveByStep
import com.labteto.dshmobile.testing.assertEquals
import com.labteto.dshmobile.testing.assertFalse
import com.labteto.dshmobile.testing.assertTrue
import kotlin.test.Test

/**
 * The date headings over the drawer's list. The bug: in Manual order a heading opened whenever the day
 * changed between two neighbours, and that order does not follow the dates, so one list read "Today",
 * "Nov 26", "Today". These tests build the list the way the drawer does (the blocks end to end) and pin
 * the fix: only the newest-first order has headings, and in it each day is named once.
 */
class SessionDateGroupsTest {

    /** A calendar day is a number here: the epoch's day count, which is what the platform calendars return too. */
    private val dayMs = 86_400_000L
    private fun dayOf(epochMs: Long): Long = epochMs / dayMs

    private val today = 100L
    private val yesterday = 99L
    private val nov26 = 97L
    private val nov25 = 96L

    /** A session last updated in the middle of [day]. */
    private fun session(id: String, day: Long) = SessionRow(
        sessionId = id,
        title = id,
        running = false,
        blank = false,
        parentSessionId = null,
        origin = null,
        cwd = null,
        agentPreset = null,
        updatedAt = day * dayMs + dayMs / 2,
        pendingInteraction = null,
    )

    private fun workspace(id: String, vararg sessions: String) = WorkspaceRow(
        workspaceId = id,
        path = "/work/$id",
        title = id,
        sessionIds = sessions.toList(),
    )

    private fun daysOf(rows: List<SessionRow>) = rows.map { dayOf(it.updatedAt) }

    /** What the drawer did before the fix: a heading every time the day differs from the row above. */
    private fun headingsBeforeTheFix(days: List<Long>): List<Long> =
        days.filterIndexed { index, day -> index == 0 || days[index - 1] != day }

    /** The rows in the order Manual shows them: every project's sessions, then the ones in no project. */
    private fun manualRows(rows: List<SessionRow>, vararg workspaces: WorkspaceRow): List<SessionRow> =
        flattenBlocks(buildSessionBlocks(rows, workspaces.toList(), emptySet(), emptyList()))

    /** The rows in the order Last updated shows them. */
    private fun newestFirst(rows: List<SessionRow>): List<SessionRow> = rows.sortedByDescending(SessionRow::updatedAt)

    // ---- the bug, as it was --------------------------------------------------------------------

    @Test
    fun `two projects in manual order used to open today twice`() {
        val rows = listOf(
            session("a1", today), session("a2", nov26),
            session("b1", today), session("b2", nov26),
        )
        val days = daysOf(manualRows(rows, workspace("A", "a1", "a2"), workspace("B", "b1", "b2")))

        // Each project starts again at its newest session, so the days run Today Nov 26 Today Nov 26 ...
        assertEquals(listOf(today, nov26, today, nov26), days)
        // ... and a heading at every change named each of them twice.
        assertEquals(listOf(today, nov26, today, nov26), headingsBeforeTheFix(days))
        assertEquals(2, headingsBeforeTheFix(days).count { it == today })
    }

    @Test
    fun `a session moved between two of the same day used to split that day`() {
        val rows = listOf(session("t1", today), session("t2", today), session("old", nov26))
        val order = moveByStep(listOf("t1", "t2", "old"), "old", -1)
        assertEquals(listOf("t1", "old", "t2"), order)
        val byId = rows.associateBy { it.sessionId }
        val days = daysOf(order!!.map { byId.getValue(it) })

        assertEquals(listOf(today, nov26, today), headingsBeforeTheFix(days))
        // Now the move stays exactly where the reader put it, with no headings to split.
        assertEquals(emptyList<DayGroup>(), dayGroups(SORT_MANUAL, days))
    }

    // ---- the fix -------------------------------------------------------------------------------

    @Test
    fun `manual order across projects has no date headings`() {
        val rows = listOf(
            session("a1", today), session("a2", nov26),
            session("b1", today), session("b2", nov26),
        )
        val days = daysOf(manualRows(rows, workspace("A", "a1", "a2"), workspace("B", "b1", "b2")))
        assertEquals(emptyList<DayGroup>(), dayGroups(SORT_MANUAL, days))
    }

    @Test
    fun `manual order has no headings even when it happens to be in date order`() {
        // Showing them only when the order is lucky would make them come and go as chats get new
        // messages, with no move from the reader at all.
        assertEquals(emptyList<DayGroup>(), dayGroups(SORT_MANUAL, listOf(today, today, yesterday, nov26)))
    }

    @Test
    fun `the sort a phone saved before this build falls back to manual and has no headings`() {
        val sort = normalizeSessionSort("something-new")
        assertEquals(SORT_MANUAL, sort)
        assertEquals(emptyList<DayGroup>(), dayGroups(sort, listOf(today, nov26)))
    }

    @Test
    fun `by project has no date headings because its project headers group the rows`() {
        assertEquals(emptyList<DayGroup>(), dayGroups(SORT_PROJECT, listOf(today, nov26, today)))
    }

    @Test
    fun `newest first names each day once at its first row`() {
        val rows = listOf(
            session("a1", today), session("a2", nov26),
            session("b1", today), session("b2", yesterday), session("b3", nov25),
        )
        val days = daysOf(newestFirst(rows))
        assertEquals(listOf(today, today, yesterday, nov26, nov25), days)

        val groups = dayGroups(SORT_UPDATED, days)
        assertEquals(listOf(today, yesterday, nov26, nov25), groups.map { it.day })
        assertEquals(listOf(0, 2, 3, 4), groups.map { it.firstRow })
    }

    @Test
    fun `newest first over two projects does not repeat a day either`() {
        // The same four rows that repeated in manual order.
        val rows = listOf(
            session("a1", today), session("a2", nov26),
            session("b1", today), session("b2", nov26),
        )
        val groups = dayGroups(SORT_UPDATED, daysOf(newestFirst(rows)))
        assertEquals(listOf(today, nov26), groups.map { it.day })
        assertEquals(listOf(0, 2), groups.map { it.firstRow })
    }

    @Test
    fun `a filtered newest first list is still one heading per day`() {
        // Running or Needs you keep the order and drop rows; what is left is still in day order.
        val filtered = newestFirst(listOf(session("a", today), session("b", nov26), session("c", nov26)))
            .filter { it.sessionId != "a" }
        val groups = dayGroups(SORT_UPDATED, daysOf(filtered))
        assertEquals(listOf(nov26), groups.map { it.day })
        assertEquals(listOf(0), groups.map { it.firstRow })
    }

    @Test
    fun `no rows means no headings`() {
        assertEquals(emptyList<DayGroup>(), dayGroups(SORT_UPDATED, emptyList()))
        assertEquals(emptyList<DayGroup>(), dayGroups(SORT_MANUAL, emptyList()))
    }

    @Test
    fun `rows that are not in day order never get a repeated heading`() {
        // Not something the drawer hands in for newest first, but a heading over another day's rows,
        // or a second one for a day already named, is exactly the bug: so there are none.
        assertEquals(emptyList<DayGroup>(), dayGroups(SORT_UPDATED, listOf(today, nov26, today)))
    }

    @Test
    fun `no arrangement of rows in any order names a day twice or labels another day's row`() {
        val days = listOf(today, today, yesterday, nov26, nov25)
        val sorts = listOf(SORT_MANUAL, SORT_UPDATED, SORT_PROJECT)
        var checked = 0
        permutations(days).forEach { arrangement ->
            for (sort in sorts) {
                val groups = dayGroups(sort, arrangement)
                val named = groups.map { it.day }
                assertEquals("a day repeats for $arrangement in $sort", named.toSet().size, named.size)
                // Every row sits under a heading of its own day, or there are no headings.
                if (groups.isNotEmpty()) {
                    arrangement.forEachIndexed { row, day ->
                        val heading = groups.last { it.firstRow <= row }
                        assertEquals("row $row of $arrangement in $sort", day, heading.day)
                    }
                }
                checked++
            }
        }
        // Five rows in every order (120 of them, repeated days counted apart) under each of the sorts.
        assertEquals(120 * sorts.size, checked)
    }

    // ---- what ends the Pinned group ------------------------------------------------------------

    @Test
    fun `the rest of the list needs its own heading under pinned when there are no dates`() {
        assertTrue(needsRestHeading(pinnedShown = true, groups = emptyList(), rows = 3))
    }

    @Test
    fun `a date heading already ends the pinned group`() {
        assertFalse(needsRestHeading(pinnedShown = true, groups = listOf(DayGroup(today, 0)), rows = 3))
    }

    @Test
    fun `without a pinned group the list starts with its first row`() {
        assertFalse(needsRestHeading(pinnedShown = false, groups = emptyList(), rows = 3))
    }

    @Test
    fun `nothing under pinned means no heading for it`() {
        assertFalse(needsRestHeading(pinnedShown = true, groups = emptyList(), rows = 0))
    }

    /** Every ordering of [items] (a small list: the count grows as its factorial). */
    private fun <T> permutations(items: List<T>): List<List<T>> {
        if (items.size <= 1) return listOf(items)
        return items.indices.flatMap { at ->
            val rest = items.filterIndexed { index, _ -> index != at }
            permutations(rest).map { listOf(items[at]) + it }
        }
    }
}
