/*
 * SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>
 *
 * SPDX-License-Identifier: MIT
 */

package me.fornever.claudicator

import com.intellij.execution.ExecutionException
import com.intellij.execution.configurations.GeneralCommandLine
import com.intellij.util.io.awaitExit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.InputStream
import java.nio.file.Path
import java.time.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal const val DEFAULT_EXECUTABLE_NAME = "claude"

private val usageArguments = listOf(
    "-p", "/usage",
    "--output-format", "stream-json",
    "--verbose",
    "--no-session-persistence",
    "--safe-mode"
)

/**
 * Asks the Claude CLI for the current usage.
 *
 * @param nameOrPath either a path to the executable, or a name to look up in the `PATH`.
 * @param workingDirectory the CLI configuration (and thus the account) may depend on the working directory.
 */
internal suspend fun loadUsage(
    nameOrPath: String,
    workingDirectory: Path?,
    timeout: Duration = 60.seconds
): UsageState = withContext(Dispatchers.IO) {
    val executable = findExecutableInPath(nameOrPath)
        ?: return@withContext UsageState.Failed(UsageError.ExecutableNotFound(nameOrPath))

    val process = try {
        GeneralCommandLine(executable.toString())
            .withParameters(usageArguments)
            .withWorkingDirectory(workingDirectory)
            .withCharset(Charsets.UTF_8)
            .createProcess()
    } catch (e: ExecutionException) {
        return@withContext UsageState.Failed(UsageError.CannotStart(e.localizedMessage))
    }

    withTimeoutOrNull(timeout) { process.readUsage() } ?: UsageState.Failed(UsageError.Timeout)
}

private suspend fun Process.readUsage(): UsageState = coroutineScope {
    val output = async { inputStream.readUtf8() }
    val errorOutput = async { errorStream.readUtf8() }
    val exitCode = try {
        withContext(Dispatchers.IO) {
            outputStream.close()
        }
        awaitExit()
    } finally {
        // On cancellation, this also closes the streams and thus lets the (non-interruptible) readers finish.
        destroyTree()
    }

    if (exitCode == 0) parseUsageOutput(output.await(), Instant.now())
    else UsageState.Failed(UsageError.NonZeroExitCode(exitCode, errorOutput.await().trim()))
}

private fun InputStream.readUtf8(): String = use { it.readBytes().toString(Charsets.UTF_8) }

private fun Process.destroyTree() {
    if (!isAlive) return
    val descendants = descendants().toList()
    destroyForcibly()
    descendants.forEach(ProcessHandle::destroyForcibly)
}
