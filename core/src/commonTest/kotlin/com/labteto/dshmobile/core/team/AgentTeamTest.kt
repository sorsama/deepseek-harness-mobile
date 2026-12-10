package com.labteto.dshmobile.core.team

import com.labteto.dshmobile.core.wire.dto.SubagentListEntry
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The `agentTeam` projection as harness 0.2.1-rc.2 publishes it. Payloads are the wire views the
 * harness's own tests assert, in `packages/experimental/agent-team/tests/projection-events.spec.ts`:
 * the "projects durable roster and non-deleted task views" case (two members, an in-progress task
 * and a blocked one), the live-registry case (a fresh Lead with no tasks) and the failure case.
 */
class AgentTeamTest {

    /** projection-events.spec.ts: the view after member, claim, blocked task and a deleted task-3. */
    private val boardView = """
        {"members":[
          {"id":"root","name":"lead","role":"lead","phase":"active"},
          {"id":"child-a","name":"worker-a","role":"teammate","phase":"active"}
        ],
        "tasks":[
          {"id":"task-1","revision":2,"subject":"subject","description":"description","status":"in_progress",
           "blockedBy":[],"writeScopes":["src"],"ownerName":"worker-a","ready":false,"writeScopeWarnings":[]},
          {"id":"task-2","revision":1,"subject":"subject","description":"description","status":"pending",
           "blockedBy":["task-1"],"writeScopes":["src/web"],"ready":false,
           "writeScopeWarnings":["write scopes overlap with task-1"]}
        ]}
    """.trimIndent()

    /** projection-events.spec.ts: `sessionProjections.snapshot(lead).values['agentTeam']` for a new Lead. */
    private val freshLead = """{"members":[{"id":"lead-1","name":"lead","role":"lead","phase":"active"}],"tasks":[]}"""

    private fun parse(text: String): AgentTeam = assertNotNull(parseAgentTeam(Json.parseToJsonElement(text)))

    @Test
    fun theHarnessBoardViewDecodesEveryField() {
        val team = parse(boardView)
        assertEquals(listOf("lead", "worker-a"), team.members.map { it.name })
        assertEquals(TeamRole.LEAD, team.members[0].role)
        assertEquals(TeamRole.TEAMMATE, team.members[1].role)
        assertEquals(TeamMemberPhase.ACTIVE, team.members[1].phase)
        val claimed = team.tasks[0]
        assertEquals("task-1", claimed.id)
        assertEquals(2L, claimed.revision)
        assertEquals(TeamTaskStatus.IN_PROGRESS, claimed.status)
        assertEquals("worker-a", claimed.ownerName)
        assertEquals(listOf("src"), claimed.writeScopes)
        val blocked = team.tasks[1]
        assertNull(blocked.ownerName)
        assertFalse(blocked.ready)
        assertEquals(listOf("task-1"), blocked.blockedBy)
        assertEquals(listOf("write scopes overlap with task-1"), blocked.writeScopeWarnings)
        assertNull(team.failure)
        assertTrue(team.hasContent)
    }

    @Test
    fun aFreshLeadHasOnlyItselfAndNoContent() {
        val team = parse(freshLead)
        assertEquals(1, team.members.size)
        assertTrue(team.teammates.isEmpty())
        assertFalse(team.hasContent)
        assertEquals(0, teamOpenTaskCount(team))
    }

    @Test
    fun anAbsentOrNonObjectValueMeansNoTeam() {
        assertNull(parseAgentTeam(null))
        assertNull(parseAgentTeam(JsonNull))
        assertNull(parseAgentTeam(JsonPrimitive("agentTeam")))
    }

    @Test
    fun aFailureIsKeptBesideTheLastValidState() {
        // projection-events.spec.ts "publishes the failure with the last valid roster and tasks".
        val team = parse(
            """{"members":[{"id":"root","name":"lead","role":"lead","phase":"active"},
               {"id":"child-a","name":"worker-a","role":"teammate","phase":"provisioning"}],
               "tasks":[{"id":"task-1","revision":1,"subject":"subject","description":"description",
               "status":"pending","blockedBy":[],"writeScopes":[],"ready":true,"writeScopeWarnings":[]}],
               "failure":"unsupported Agent Teams event version 1"}""",
        )
        assertEquals("unsupported Agent Teams event version 1", team.failure)
        assertEquals(2, team.members.size)
        assertEquals(1, team.tasks.size)
    }

    @Test
    fun unknownWordsAndBrokenRowsDoNotSinkTheView() {
        val team = parse(
            """{"members":[{"name":"no-id"},{"id":"m2","name":"x","role":"observer","phase":"sleeping"}],
               "tasks":[{"subject":"no id"},{"id":"t9","status":"archived","subject":"later"},
               {"id":"t3","status":"deleted"}]}""",
        )
        assertEquals(listOf("m2"), team.members.map { it.id })
        assertEquals(TeamRole.UNKNOWN, team.members[0].role)
        assertEquals(TeamMemberPhase.UNKNOWN, team.members[0].phase)
        assertEquals(TeamMemberStatus.INACTIVE, teamMemberStatus(team.members[0], running = true))
        // Deleted tombstones are left out, as the host's own view does.
        assertEquals(listOf("t9"), team.tasks.map { it.id })
        assertEquals(TeamTaskGroup.OTHER, teamTaskGroup(team.tasks[0]))
    }

    @Test
    fun memberStatusFollowsTheWebPanel() {
        val active = TeamMember("c", "worker", TeamRole.TEAMMATE, TeamMemberPhase.ACTIVE)
        assertEquals(TeamMemberStatus.RUNNING, teamMemberStatus(active, running = true))
        assertEquals(TeamMemberStatus.INACTIVE, teamMemberStatus(active, running = false))
        val provisioning = active.copy(phase = TeamMemberPhase.PROVISIONING)
        assertEquals(TeamMemberStatus.PROVISIONING, teamMemberStatus(provisioning, running = true))
        val failed = active.copy(phase = TeamMemberPhase.FAILED, error = "provider failed")
        assertEquals(TeamMemberStatus.FAILED, teamMemberStatus(failed, running = false))
    }

    @Test
    fun rosterRowsMarkTheLeadAsCurrentAndOnlyOpenCatalogTeammates() {
        val team = parse(boardView).let {
            it.copy(
                members = it.members + TeamMember("child-b", "worker-b", TeamRole.TEAMMATE, TeamMemberPhase.PROVISIONING) +
                    TeamMember("child-c", "worker-c", TeamRole.TEAMMATE, TeamMemberPhase.ACTIVE),
            )
        }
        // roster.ts records a teammate's description as its subagentCatalog label; child-c is
        // active but not (yet) in the catalog, so there is no address to open it by.
        val rows = teamMemberRows(
            team,
            currentSessionId = "root",
            running = { it == "child-a" },
            continuableLabels = mapOf("child-a" to "Review the diff", "child-b" to "Write tests"),
        )
        val (lead, a, b, c) = rows
        assertTrue(lead.isCurrent)
        assertFalse(lead.openable)
        assertEquals(TeamMemberStatus.RUNNING, a.status)
        assertTrue(a.openable)
        assertEquals("Review the diff", a.description)
        assertEquals(1, a.openTasks)
        assertEquals(TeamMemberStatus.PROVISIONING, b.status)
        assertFalse(b.openable)
        assertFalse(c.openable)
        assertNull(c.description)
    }

    @Test
    fun aLabelThatOnlyRepeatsTheNameIsNotADescription() {
        val team = parse(boardView)
        val rows = teamMemberRows(team, "root", { false }, mapOf("child-a" to "worker-a"))
        assertNull(rows[1].description)
    }

    @Test
    fun theBoardGroupsByStateInWorkOrder() {
        val task = TeamTask("x", 1, "s", "d", TeamTaskStatus.PENDING)
        val board = listOf(
            task.copy(id = "done-1", status = TeamTaskStatus.COMPLETED),
            task.copy(id = "blocked-1", blockedBy = listOf("work-1")),
            task.copy(id = "ready-1", ready = true),
            task.copy(id = "work-1", status = TeamTaskStatus.IN_PROGRESS),
            task.copy(id = "ready-2", ready = true),
        )
        val sections = groupTeamTasks(board)
        assertEquals(
            listOf(TeamTaskGroup.IN_PROGRESS, TeamTaskGroup.READY, TeamTaskGroup.BLOCKED, TeamTaskGroup.COMPLETED),
            sections.map { it.group },
        )
        // Board order is kept inside a section.
        assertEquals(listOf("ready-1", "ready-2"), sections[1].tasks.map { it.id })
        assertTrue(teamTaskSectionStartsCollapsed(TeamTaskGroup.COMPLETED))
        assertFalse(teamTaskSectionStartsCollapsed(TeamTaskGroup.BLOCKED))
        assertEquals(4, teamOpenTaskCount(AgentTeam(emptyList(), board)))
    }

    @Test
    fun anEmptyBoardHasNoSections() {
        assertTrue(groupTeamTasks(emptyList()).isEmpty())
    }

    @Test
    fun aBlockedTaskSaysWhatItWaitsOn() {
        val team = parse(boardView)
        val blocked = team.tasks[1]
        val waiting = teamTaskWaitingOn(blocked, team.tasks)
        assertEquals(listOf(TeamTaskBlocker("task-1", "subject", done = false)), waiting)
        // An in-progress task is not waiting, whatever its list says.
        assertTrue(teamTaskWaitingOn(team.tasks[0], team.tasks).isEmpty())
    }

    @Test
    fun aDeletedDependencyStillCountsAsNotDone() {
        // task-view.ts `taskReady`: a blocker must be found and completed; a tombstone is neither.
        val task = TeamTask("t2", 1, "s", "d", TeamTaskStatus.PENDING, blockedBy = listOf("gone", "t1"))
        val board = listOf(task, TeamTask("t1", 3, "first", "d", TeamTaskStatus.COMPLETED))
        assertEquals(
            listOf(TeamTaskBlocker("gone", null, done = false), TeamTaskBlocker("t1", "first", done = true)),
            teamTaskBlockers(task, board),
        )
        assertEquals(listOf("gone"), teamTaskWaitingOn(task, board).map { it.id })
    }

    @Test
    fun theHostOverlapWarningNamesItsTask() {
        // task-view.ts `projectTaskView`: warnings.add(`write scopes overlap with ${other.id}`).
        assertEquals("task-1", teamWriteOverlapTaskId("write scopes overlap with task-1"))
        assertNull(teamWriteOverlapTaskId("something else entirely"))
    }

    @Test
    fun theOwnerIsFoundByRosterName() {
        val team = parse(boardView)
        assertEquals("child-a", teamTaskOwner(team, team.tasks[0])?.id)
        assertNull(teamTaskOwner(team, team.tasks[1]))
        val leadOwned = team.tasks[0].copy(ownerName = "lead")
        assertEquals(TeamRole.LEAD, teamTaskOwner(team, leadOwned)?.role)
    }

    // ---- harness 0.2.2-rc.2 and later: `{enabled, tasks, failure?}`, roster from the catalog ----

    /**
     * `teamProjectionView` as `packages/team/agent-team/tests/projection-events.spec.ts` asserts it
     * at 0.2.2-rc.5: every session publishes the key, off until the mode is switched on.
     */
    private val modeOff = """{"enabled":false,"tasks":[]}"""

    /** The same view with the mode on: a task the Lead owns, one a teammate owns, one unclaimed. */
    private val modeOn = """
        {"enabled":true,"tasks":[
          {"id":"task-1","revision":2,"subject":"plan","description":"d","status":"in_progress",
           "blockedBy":[],"writeScopes":[],"ownerId":"root","ready":false,"writeScopeWarnings":[]},
          {"id":"task-2","revision":2,"subject":"review","description":"d","status":"in_progress",
           "blockedBy":[],"writeScopes":["src"],"ownerId":"sess-reviewer","ownerName":"reviewer","ready":false,"writeScopeWarnings":[]},
          {"id":"task-3","revision":1,"subject":"ship","description":"d","status":"pending",
           "blockedBy":["task-2"],"writeScopes":[],"ready":false,"writeScopeWarnings":[]}
        ]}
    """.trimIndent()

    private val catalogChildren = listOf(
        SubagentListEntry.ChildContinuable(id = "sess-reviewer", activity = "running", hasChildren = false, label = "Review the diff", name = "reviewer"),
        SubagentListEntry.ChildExternal(id = "sess-external", activity = "inactive", label = "External work", name = "agent-1"),
        // Neither has a name: a one-shot child never does, and a row written before names has none.
        SubagentListEntry.ChildOneShot(id = "sess-once", activity = "inactive", hasChildren = false, label = "Count the files"),
        SubagentListEntry.ChildContinuable(id = "sess-old", activity = "inactive", hasChildren = false, label = "Before names"),
    )

    @Test
    fun aSessionWithTeamModeOffHasNoTeam() {
        // Before rc.2 an ordinary session had no key at all; now it has this, and it means the same.
        assertNull(parseAgentTeam(Json.parseToJsonElement(modeOff)))
        // A failure kept from before the mode was switched off does not bring the entry back.
        assertNull(parseAgentTeam(Json.parseToJsonElement("""{"enabled":false,"tasks":[],"failure":"x"}""")))
    }

    @Test
    fun teamModeOnIsATeamWhoseRosterComesFromTheCatalog() {
        val bare = parse(modeOn)
        assertFalse(bare.ownRoster)
        assertTrue(bare.members.isEmpty())
        assertEquals(listOf("root", "sess-reviewer", null), bare.tasks.map { it.ownerId })
        assertEquals(listOf(null, "reviewer", null), bare.tasks.map { it.ownerName })

        val team = bare.withCatalogRoster("root", catalogChildren)
        assertEquals(listOf("root", "sess-reviewer", "sess-external"), team.members.map { it.id })
        assertEquals(listOf(TEAM_LEAD_NAME, "reviewer", "agent-1"), team.members.map { it.name })
        assertEquals(TeamRole.LEAD, team.members[0].role)
        assertTrue(team.teammates.all { it.role == TeamRole.TEAMMATE && it.phase == TeamMemberPhase.ACTIVE })
        assertEquals(bare.tasks, team.tasks)
    }

    @Test
    fun anOlderProjectionKeepsItsOwnRoster() {
        val team = parse(boardView)
        assertTrue(team.ownRoster)
        assertEquals(team, team.withCatalogRoster("root", catalogChildren))
    }

    @Test
    fun ownersAreFoundBySessionIdAndTheLeadHasNoPath() {
        val team = parse(modeOn).withCatalogRoster("root", catalogChildren)
        assertEquals(TeamRole.LEAD, teamTaskOwner(team, team.tasks[0])?.role)
        assertEquals("sess-reviewer", teamTaskOwner(team, team.tasks[1])?.id)
        assertNull(teamTaskOwner(team, team.tasks[2]))
        // An id is the whole answer where there is one: a name that matches someone else does not win.
        val mismatched = team.tasks[1].copy(ownerId = "gone", ownerName = "agent-1")
        assertNull(teamTaskOwner(team, mismatched))
        assertEquals("agent-1", teamTaskOwnerFallback(mismatched))
        assertEquals("gone", teamTaskOwnerFallback(mismatched.copy(ownerName = null)))
        assertNull(teamTaskOwnerFallback(team.tasks[2]))
    }

    @Test
    fun anOwnerPathNamesADirectTeammateByItsLastSegment() {
        val member = TeamMember("c", "checker", TeamRole.TEAMMATE, TeamMemberPhase.ACTIVE)
        val task = TeamTask("t", 1, "s", "d", TeamTaskStatus.IN_PROGRESS, ownerName = "reviewer/checker")
        assertTrue(teamMemberOwns(member, task))
        assertFalse(teamMemberOwns(member.copy(name = "reviewer"), task))
    }

    @Test
    fun catalogRosterRowsCountTasksAndOpenThroughTheCatalog() {
        val team = parse(modeOn).withCatalogRoster("root", catalogChildren)
        val rows = teamMemberRows(
            team,
            currentSessionId = "root",
            running = { it == "sess-reviewer" },
            continuableLabels = mapOf("sess-reviewer" to "Review the diff", "sess-old" to "Before names"),
        )
        assertEquals(listOf(1, 1, 0), rows.map { it.openTasks })
        assertEquals(listOf(TeamMemberStatus.INACTIVE, TeamMemberStatus.RUNNING, TeamMemberStatus.INACTIVE), rows.map { it.status })
        assertEquals(listOf(false, true, false), rows.map { it.openable })
        assertEquals("Review the diff", rows[1].description)
        assertTrue(rows[0].isCurrent)
    }
}
