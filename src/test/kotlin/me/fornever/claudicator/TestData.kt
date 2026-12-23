/*
 * SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>
 *
 * SPDX-License-Identifier: MIT
 */

package me.fornever.claudicator

import java.time.Instant

internal val usageOutput: String = readResource("/usage.jsonl")

/** Corresponds to [usageOutput]. */
internal val usageReport = UsageReport(
    session = UsageLimit(usedPercent = 12.0, Instant.parse("2026-12-24T02:20:00Z")),
    week = UsageLimit(usedPercent = 80.0, Instant.parse("2026-12-27T05:00:00Z"))
)

internal val loadedAt: Instant = Instant.parse("2026-12-23T22:05:30Z")

private fun readResource(path: String): String =
    checkNotNull(UsageReport::class.java.getResource(path)) { "Resource not found: $path" }.readText()
