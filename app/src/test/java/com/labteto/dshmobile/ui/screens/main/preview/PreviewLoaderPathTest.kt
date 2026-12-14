package com.labteto.dshmobile.ui.screens.main.preview

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewLoaderPathTest {

    @Test
    fun `resolves relative path under subdirectory workingDirectory relative to workspace root first`() {
        val candidates = workingDirectoryFallbackPaths(
            requestedPath = "art/xxx.png",
            workspaceRoot = "/workspace",
            effectiveCwd = "/workspace/workdir",
        )
        assertEquals(
            listOf("workdir/art/xxx.png", "/workspace/workdir/art/xxx.png"),
            candidates,
        )
    }

    @Test
    fun `supports Windows drive paths and backslashes`() {
        val candidates = workingDirectoryFallbackPaths(
            requestedPath = "art\\xxx.png",
            workspaceRoot = "C:\\Users\\me\\workspace",
            effectiveCwd = "C:\\Users\\me\\workspace\\sub\\dir",
        )
        assertEquals(
            listOf("sub/dir/art/xxx.png", "C:/Users/me/workspace/sub/dir/art/xxx.png"),
            candidates,
        )
    }

    @Test
    fun `supports external worktree outside workspace root`() {
        val candidates = workingDirectoryFallbackPaths(
            requestedPath = "art/xxx.png",
            workspaceRoot = "/workspace/main",
            effectiveCwd = "/worktrees/feature-a",
        )
        assertEquals(listOf("/worktrees/feature-a/art/xxx.png"), candidates)
    }

    @Test
    fun `does not rewrite already-absolute paths or when effectiveCwd equals workspaceRoot`() {
        assertTrue(
            workingDirectoryFallbackPaths("/workspace/art/xxx.png", "/workspace", "/workspace/sub").isEmpty(),
        )
        assertTrue(
            workingDirectoryFallbackPaths("C:/workspace/art/xxx.png", "C:/workspace", "C:/workspace/sub").isEmpty(),
        )
        assertTrue(
            workingDirectoryFallbackPaths("art/xxx.png", "/workspace", "/workspace").isEmpty(),
        )
    }

    @Test
    fun `does not prefix a link that already carries the working directory`() {
        assertTrue(
            workingDirectoryFallbackPaths("workdir/art/xxx.png", "/workspace", "/workspace/workdir").isEmpty(),
        )
        assertTrue(
            workingDirectoryFallbackPaths("workdir", "/workspace", "/workspace/workdir").isEmpty(),
        )
    }

    @Test
    fun `handles Windows drive root case-insensitively`() {
        val candidates = workingDirectoryFallbackPaths(
            requestedPath = "art/xxx.png",
            workspaceRoot = "C:\\",
            effectiveCwd = "c:\\sub",
        )
        assertEquals(
            listOf("sub/art/xxx.png", "c:/sub/art/xxx.png"),
            candidates,
        )
    }
}
