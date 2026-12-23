/*
 * SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>
 *
 * SPDX-License-Identifier: MIT
 */

package me.fornever.claudicator

import com.intellij.openapi.util.SystemInfo
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.createFile
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ExecutableLookupTest {

    @TempDir
    lateinit var directory: Path

    @Test
    fun `absolute path is returned as is`() {
        val file = directory.resolve("claude").createFile()
        assertEquals(file, findExecutableInPath(file.toString()))
        assertNull(findExecutableInPath(directory.resolve("nonexistent").toString()))
    }

    @Test
    fun `relative path is not accepted`() {
        assertNull(findExecutableInPath("bin/claude"))
        assertNull(findExecutableInPath(""))
    }

    @Test
    fun `executable is found by base name on Windows`() {
        assumeTrue(SystemInfo.isWindows)
        val file = directory.resolve("claude.exe").createFile()
        val found = findInWindowsPathWithoutFollowingLinks("claude", directory.toString())
        assertEquals(file.toString().lowercase(), found.toString().lowercase())
    }
}
