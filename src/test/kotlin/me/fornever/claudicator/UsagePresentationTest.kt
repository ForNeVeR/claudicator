/*
 * SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>
 *
 * SPDX-License-Identifier: MIT
 */

package me.fornever.claudicator

import com.intellij.testFramework.junit5.TestApplication
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@TestApplication
class UsagePresentationTest {

    private val settings = ClaudicatorSettingsState()

    @Test
    fun `level depends on the remaining percent`() {
        assertEquals(RemainingLevel.NORMAL, RemainingLevel.of(26.0))
        assertEquals(RemainingLevel.WARNING, RemainingLevel.of(25.0))
        assertEquals(RemainingLevel.WARNING, RemainingLevel.of(10.1))
        assertEquals(RemainingLevel.CRITICAL, RemainingLevel.of(10.0))
        assertEquals(RemainingLevel.CRITICAL, RemainingLevel.of(0.0))
    }

    @Test
    fun `remaining percents are shown`() {
        val bars = present(settings)
        assertEquals(UsagePresentation.Limit(88, "h: 88%", RemainingLevel.NORMAL), bars.session)
        assertEquals(UsagePresentation.Limit(20, "w: 20%", RemainingLevel.WARNING), bars.week)
    }

    @Test
    fun `labels are placed according to the settings`() {
        fun check(session: PercentPlacement, week: PercentPlacement, left: List<String>, right: List<String>) {
            val bars = present(settings.copy(sessionPercentPlacement = session, weekPercentPlacement = week))
            assertEquals(left, bars.leftLabels.map { it.text })
            assertEquals(right, bars.rightLabels.map { it.text })
        }

        check(PercentPlacement.LEFT, PercentPlacement.RIGHT, listOf("h: 88%"), listOf("w: 20%"))
        check(PercentPlacement.LEFT, PercentPlacement.LEFT, listOf("h: 88%", "w: 20%"), emptyList())
        check(PercentPlacement.RIGHT, PercentPlacement.RIGHT, emptyList(), listOf("h: 88%", "w: 20%"))
        check(PercentPlacement.HIDDEN, PercentPlacement.LEFT, listOf("w: 20%"), emptyList())
        check(PercentPlacement.HIDDEN, PercentPlacement.HIDDEN, emptyList(), emptyList())
    }

    @Test
    fun `prefixes are taken from the settings`() {
        val bars = present(settings.copy(sessionPercentPrefix = "5h", weekPercentPrefix = ""))
        assertEquals("5h 88%", bars.session.text)
        assertEquals("20%", bars.week.text)
    }

    @Test
    fun `error is shown regardless of the label settings`() {
        val hidden = settings.copy(
            sessionPercentPlacement = PercentPlacement.HIDDEN,
            weekPercentPlacement = PercentPlacement.HIDDEN
        )
        val message = assertIs<UsagePresentation.Message>(
            UsageState.Failed(UsageError.NonZeroExitCode(3, "<b>Not logged in</b>")).toPresentation(hidden)
        )
        assertEquals("Cannot load usage", message.text)
        assertEquals(true, message.isError)
        assertContains(message.state.tooltipDescription(loadedAt).toString(), "&lt;b&gt;Not logged in&lt;/b&gt;")
    }

    @Test
    fun `nothing is shown for an account without limits`() {
        assertIs<UsagePresentation.Hidden>(UsageState.NotApplicable.toPresentation(settings))
    }

    @Test
    fun `missing limit is shown as unknown`() {
        val state = UsageState.Loaded(usageReport.copy(session = null), loadedAt)
        val bars = assertIs<UsagePresentation.Bars>(state.toPresentation(settings))
        assertEquals(UsagePresentation.Limit(0, "h: –", RemainingLevel.NORMAL), bars.session)
        assertEquals(listOf("5-hour limit: not reported by Claude"), state.tooltip(loadedAt).first())
    }

    @Test
    fun `tooltip shows exact percents, time left, and data age`() {
        val report = usageReport.copy(session = usageReport.session!!.copy(usedPercent = 12.25))
        val state = UsageState.Loaded(report, loadedAt)

        val (session, week, footer) = state.tooltip(loadedAt.plusSeconds(180))
        assertEquals("5-hour limit: 87.75% remaining", session[0])
        assertEquals("Resets in 4 hr, 11 min", session[1])
        assertStartsWith("at ", session[2])
        assertEquals("Weekly limit: 20% remaining", week[0])
        assertEquals("Resets in 3 days, 7 hr", week[1])
        assertEquals(listOf("Updated 3 min ago", "Click to refresh"), footer)

        assertEquals("Updated just now", state.tooltip(loadedAt).last().first())
        assertEquals("Already reset", state.tooltip(Instant.parse("2026-12-24T02:20:00Z")).first()[1])
    }

    @Test
    fun `tooltip description is split into paragraphs`() {
        val state = UsageState.Loaded(UsageReport(session = null, week = null), loadedAt)
        assertEquals(
            "5-hour limit: not reported by Claude<p/>Weekly limit: not reported by Claude<p/>Updated just now<br/>Click to refresh",
            state.tooltipDescription(loadedAt).toString()
        )
        assertNull(UsageState.Loading.tooltipDescription(loadedAt))
        assertNull(UsageState.NotApplicable.tooltipDescription(loadedAt))
    }

    private fun assertStartsWith(prefix: String, actual: String) =
        assertTrue(actual.startsWith(prefix), "Expected to start with \"$prefix\": \"$actual\"")

    private fun present(settings: ClaudicatorSettingsState) =
        assertIs<UsagePresentation.Bars>(UsageState.Loaded(usageReport, loadedAt).toPresentation(settings))
}
