/*
 * SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>
 *
 * SPDX-License-Identifier: MIT
 */

package me.fornever.claudicator

import com.intellij.testFramework.common.timeoutRunBlocking
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds

class UsagePollerTest {

    private val loaded = UsageState.Loaded(usageReport, loadedAt)

    @Test
    fun `usage is refreshed by interval`() = testPolling(shortInterval, loaded) {
        repeat(3) { assertEquals(loaded, states.receive()) }
    }

    @Test
    fun `usage is refreshed by request`() = testPolling(longInterval, loaded) {
        assertEquals(loaded, states.receive())

        poller.refresh()
        assertEquals(loaded, states.receive())
    }

    @Test
    fun `changed parameters are applied immediately`() = testPolling(longInterval, loaded) {
        assertEquals(loaded, states.receive())

        val newParameters = PollingParameters("other-claude", longInterval)
        parameters.value = newParameters
        assertEquals(loaded, states.receive())
        assertEquals(newParameters, requests.last())
    }

    @Test
    fun `polling is paused if the command is not supported`() {
        val failed = UsageState.Failed(UsageError.CommandNotSupported)
        testPolling(shortInterval, failed, loaded) {
            assertEquals(failed, states.receive())
            assertNull(withTimeoutOrNull(shortInterval * 20) { states.receive() })

            poller.refresh()
            assertEquals(UsageState.Loading, states.receive())
            repeat(2) { assertEquals(loaded, states.receive()) }
        }
    }

    @Test
    fun `polling continues after other errors`() {
        val failed = UsageState.Failed(UsageError.Timeout)
        testPolling(shortInterval, failed, loaded) {
            assertEquals(failed, states.receive())
            assertEquals(loaded, states.receive())
        }
    }

    @Test
    fun `polling continues if the account has no limits`() = testPolling(shortInterval, UsageState.NotApplicable, loaded) {
        assertEquals(UsageState.NotApplicable, states.receive())
        assertEquals(loaded, states.receive())
    }
}

private val shortInterval = 10.milliseconds

/** Never passes during a test. */
private val longInterval = 1.hours

/** Every request takes the next one of the [results], and the last one is then repeated. */
private class PollingContext(interval: Duration, private val results: List<UsageState>) {
    val parameters = MutableStateFlow(PollingParameters("claude", interval))
    val requests = mutableListOf<PollingParameters>()
    val states = Channel<UsageState>(Channel.UNLIMITED)

    val poller = UsagePoller(parameters) {
        requests.add(it)
        results[minOf(requests.size, results.size) - 1]
    }
}

private fun testPolling(
    interval: Duration,
    vararg results: UsageState,
    test: suspend PollingContext.() -> Unit
): Unit = timeoutRunBlocking {
    val context = PollingContext(interval, results.toList())
    val polling = launch { context.poller.states.collect(context.states::send) }
    context.test()
    polling.cancel()
}
