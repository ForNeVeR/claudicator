/*
 * SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>
 *
 * SPDX-License-Identifier: MIT
 */

package me.fornever.claudicator

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
class UsagePollerTest {

    private val parameters = MutableStateFlow(PollingParameters("claude", 5.minutes))
    private val loaded = UsageState.Loaded(usageReport, loadedAt)

    private var result: UsageState = loaded
    private val requests = mutableListOf<PollingParameters>()
    private val states = mutableListOf<UsageState>()

    private val poller = UsagePoller(parameters) {
        requests.add(it)
        result
    }

    private fun TestScope.startPolling() {
        backgroundScope.launch { poller.states.collect(states::add) }
        runCurrent()
    }

    @Test
    fun `usage is refreshed by interval`() = runTest {
        startPolling()
        assertEquals(1, requests.size)

        advanceTimeBy(4.minutes)
        assertEquals(1, requests.size)

        advanceTimeBy(1.minutes)
        runCurrent()
        assertEquals(2, requests.size)
    }

    @Test
    fun `manual refresh restarts the interval`() = runTest {
        startPolling()
        advanceTimeBy(4.minutes)
        poller.refresh()
        runCurrent()
        assertEquals(2, requests.size)

        advanceTimeBy(4.minutes)
        assertEquals(2, requests.size)
    }

    @Test
    fun `changed parameters are applied immediately`() = runTest {
        startPolling()
        val newParameters = PollingParameters("other-claude", 1.minutes)
        parameters.value = newParameters
        runCurrent()
        assertEquals(newParameters, requests.last())

        advanceTimeBy(1.minutes)
        runCurrent()
        assertEquals(3, requests.size)
    }

    @Test
    fun `polling is paused if the command is not supported`() = runTest {
        val failed = UsageState.Failed(UsageError.CommandNotSupported)
        result = failed
        startPolling()
        advanceTimeBy(24.hours)
        assertEquals(1, requests.size)

        result = loaded
        poller.refresh()
        runCurrent()
        assertEquals(listOf(failed, UsageState.Loading, loaded), states)

        advanceTimeBy(5.minutes)
        runCurrent()
        assertEquals(3, requests.size)
    }

    @Test
    fun `polling continues after other errors`() = runTest {
        val failed = UsageState.Failed(UsageError.Timeout)
        result = failed
        startPolling()

        result = loaded
        advanceTimeBy(5.minutes)
        runCurrent()
        assertEquals(listOf(failed, loaded), states)
    }

    @Test
    fun `polling continues if the account has no limits`() = runTest {
        result = UsageState.NotApplicable
        startPolling()

        result = loaded
        advanceTimeBy(5.minutes)
        runCurrent()
        assertEquals(listOf(UsageState.NotApplicable, loaded), states)
    }
}
