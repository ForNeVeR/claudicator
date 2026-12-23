/*
 * SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>
 *
 * SPDX-License-Identifier: MIT
 */

package me.fornever.claudicator

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class UsageParserTest {

    @Test
    fun `limits are read from the CLI output`() {
        assertEquals(UsageState.Loaded(usageReport, loadedAt), parseUsageOutput(usageOutput, loadedAt))
    }

    @Test
    fun `non-JSON lines are ignored`() {
        assertEquals(UsageState.Loaded(usageReport, loadedAt), parseUsageOutput("Some warning\r\n\r\n$usageOutput", loadedAt))
    }

    @Test
    fun `missing limit is reported as absent`() {
        val output = report("""{"kind":"weekly_all","percent":4.6,"resets_at":null}""")
        val expected = UsageReport(session = null, week = UsageLimit(usedPercent = 4.6, resetsAt = null))
        assertEquals(UsageState.Loaded(expected, loadedAt), parseUsageOutput(output, loadedAt))
    }

    @Test
    fun `report without limits is an error`() {
        val expected = UsageState.Failed(UsageError.NoLimits)
        assertEquals(expected, parseUsageOutput(report(""), loadedAt))
        assertEquals(expected, parseUsageOutput("""{"type":"assistant","usage_report":{"rate_limits":null}}""", loadedAt))
    }

    @Test
    fun `answer from a model is not a usage report`() {
        val expected = UsageState.Failed(UsageError.CommandNotSupported)
        assertEquals(expected, parseUsageOutput("""{"type":"result","result":"I cannot run /usage for you"}""", loadedAt))
        assertEquals(expected, parseUsageOutput("", loadedAt))
    }

    @Test
    fun `account without limits is not an error`() {
        val output = """
            {"type":"assistant","local_command_run":{"command":"usage","args":""}}
            {"type":"result","is_error":false,"result":"Estimated cost: $0.0000","local_command":"usage"}
        """.trimIndent()
        assertEquals(UsageState.NotApplicable, parseUsageOutput(output, loadedAt))
    }

    private fun report(limits: String) =
        """{"type":"assistant","usage_report":{"rate_limits":{"limits":[$limits]}}}"""
}
