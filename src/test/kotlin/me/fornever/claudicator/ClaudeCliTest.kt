/*
 * SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>
 *
 * SPDX-License-Identifier: MIT
 */

package me.fornever.claudicator

import com.intellij.openapi.util.SystemInfo
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/** Uses a script that pretends to be the Claude CLI. */
class ClaudeCliTest {

    @TempDir
    lateinit var directory: Path

    @BeforeEach
    fun setUp() {
        directory.resolve("usage.jsonl").writeText(usageOutput)
    }

    @Test
    fun `usage is loaded from the executable`(): Unit = runBlocking {
        val executable = fakeClaude(
            windows = """
                echo %* > arguments.txt
                type usage.jsonl
            """,
            unix = """
                echo "${'$'}@" > arguments.txt
                cat usage.jsonl
            """
        )

        val state = assertIs<UsageState.Loaded>(loadUsage(executable.toString(), directory))
        assertEquals(usageReport, state.report)
        assertEquals(
            "-p /usage --output-format stream-json --verbose --no-session-persistence --safe-mode",
            directory.resolve("arguments.txt").readText().trim().replace("\"", "")
        )
    }

    @Test
    fun `non-zero exit code is an error`(): Unit = runBlocking {
        val executable = fakeClaude(
            windows = """
                echo Not logged in>&2
                exit /b 3
            """,
            unix = """
                echo "Not logged in" >&2
                exit 3
            """
        )

        val expected = UsageState.Failed(UsageError.NonZeroExitCode(3, "Not logged in"))
        assertEquals(expected, loadUsage(executable.toString(), directory))
    }

    @Test
    fun `hanging process is terminated by timeout`(): Unit = runBlocking {
        val executable = fakeClaude(
            windows = "ping -n 30 127.0.0.1",
            unix = "sleep 30"
        )

        val start = TimeSource.Monotonic.markNow()
        val state = loadUsage(executable.toString(), directory, timeout = 500.milliseconds)
        assertEquals(UsageState.Failed(UsageError.Timeout), state)
        assertTrue(start.elapsedNow() < 15.seconds, "The process should have been terminated.")
    }

    @Test
    fun `missing executable is an error`(): Unit = runBlocking {
        val path = directory.resolve("nonexistent").toString()
        assertEquals(UsageState.Failed(UsageError.ExecutableNotFound(path)), loadUsage(path, directory))
    }

    private fun fakeClaude(windows: String, unix: String): Path =
        if (SystemInfo.isWindows) {
            directory.resolve("claude.cmd").also {
                it.writeText("@echo off\n${windows.trimIndent()}\n".replace("\n", "\r\n"))
            }
        } else {
            directory.resolve("claude").also {
                it.writeText("#!/bin/sh\n${unix.trimIndent()}\n")
                check(it.toFile().setExecutable(true))
            }
        }
}
