package com.labteto.dshmobile.ui.screens.main

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SheetSubagentsTest {

    @Test
    fun `tapping a collapsed subagent opens its transcript`() {
        val opened = mutableListOf<String>()
        var closed = 0

        toggleSubagentSelection(
            id = "child-1",
            openChildId = null,
            onOpen = { opened += it },
            onClose = { closed++ },
        )

        assertEquals(listOf("child-1"), opened)
        assertEquals(0, closed)
    }

    @Test
    fun `tapping the currently expanded subagent collapses it`() {
        val opened = mutableListOf<String>()
        var closed = 0

        toggleSubagentSelection(
            id = "child-1",
            openChildId = "child-1",
            onOpen = { opened += it },
            onClose = { closed++ },
        )

        assertTrue(opened.isEmpty())
        assertEquals(1, closed)
    }

    @Test
    fun `tapping a different subagent while one is open switches to the tapped child`() {
        val opened = mutableListOf<String>()
        var closed = 0

        toggleSubagentSelection(
            id = "child-2",
            openChildId = "child-1",
            onOpen = { opened += it },
            onClose = { closed++ },
        )

        assertEquals(listOf("child-2"), opened)
        assertEquals(0, closed)
    }

    @Test
    fun `tapping an entry without an id does nothing`() {
        val opened = mutableListOf<String>()
        var closed = 0

        toggleSubagentSelection(
            id = null,
            openChildId = "child-1",
            onOpen = { opened += it },
            onClose = { closed++ },
        )

        assertTrue(opened.isEmpty())
        assertEquals(0, closed)
    }
}
