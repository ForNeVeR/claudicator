/*
 * SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>
 *
 * SPDX-License-Identifier: MIT
 */

package me.fornever.claudicator

import tools.jackson.core.JacksonException
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.time.DateTimeException
import java.time.Instant
import java.time.OffsetDateTime

private val mapper = JsonMapper()

/** Parses the output of `claude -p "/usage" --output-format stream-json`: a set of JSON objects, one per line. */
internal fun parseUsageOutput(output: String, loadedAt: Instant): UsageState {
    val messages = output.lineSequence().mapNotNull(::parseJsonLine).toList()
    val usageReport = messages.map { it.path("usage_report") }.lastOrNull { it.isObject }
    if (usageReport == null) {
        // For accounts without limits, the CLI executes the command but only prints the session cost.
        val isExecuted = messages.any { it.path("local_command").asString("") == "usage" }
        return if (isExecuted) UsageState.NotApplicable else UsageState.Failed(UsageError.CommandNotSupported)
    }

    val limits = usageReport.path("rate_limits").path("limits").associateBy { it.path("kind").asString("") }
    val report = UsageReport(
        session = limits["session"]?.let(::parseLimit),
        week = limits["weekly_all"]?.let(::parseLimit)
    )
    return if (report.session == null && report.week == null) UsageState.Failed(UsageError.NoLimits)
    else UsageState.Loaded(report, loadedAt)
}

private fun parseJsonLine(line: String): JsonNode? =
    if (line.isBlank()) null
    else try {
        mapper.readTree(line)
    } catch (_: JacksonException) {
        null // the CLI may print additional non-JSON messages
    }

private fun parseLimit(node: JsonNode): UsageLimit? {
    val percent = node.path("percent").takeIf { it.isNumber } ?: return null
    return UsageLimit(percent.asDouble(), parseInstant(node.path("resets_at").asString("")))
}

private fun parseInstant(text: String): Instant? =
    try {
        OffsetDateTime.parse(text).toInstant()
    } catch (_: DateTimeException) {
        null
    }
