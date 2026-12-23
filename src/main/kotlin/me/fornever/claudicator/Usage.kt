/*
 * SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>
 *
 * SPDX-License-Identifier: MIT
 */

package me.fornever.claudicator

import java.time.Instant

/** One of the Claude limits, as reported by the CLI. */
internal data class UsageLimit(
    val usedPercent: Double,
    val resetsAt: Instant?
) {
    val remainingPercent: Double
        get() = (100 - usedPercent).coerceIn(0.0, 100.0)
}

internal data class UsageReport(
    /** The 5-hour limit. */
    val session: UsageLimit?,
    /** The weekly limit for all the models. */
    val week: UsageLimit?
)

internal sealed interface UsageState {
    data object Loading : UsageState
    data class Loaded(val report: UsageReport, val loadedAt: Instant) : UsageState
    data class Failed(val error: UsageError) : UsageState

    /** The account has no usage limits (e.g., an API key is used), so there is nothing to show. */
    data object NotApplicable : UsageState
}

internal sealed interface UsageError {
    data class ExecutableNotFound(val nameOrPath: String) : UsageError
    data class CannotStart(val message: String) : UsageError
    data class NonZeroExitCode(val exitCode: Int, val errorOutput: String) : UsageError
    data object Timeout : UsageError
    data object UntrustedProject : UsageError

    /** The CLI has returned a usage report without any limits. */
    data object NoLimits : UsageError

    /**
     * The CLI has not recognized the usage command.
     *
     * It might have been sent to a model as an ordinary (billed) prompt, so it should not be repeated automatically.
     */
    data object CommandNotSupported : UsageError
}
