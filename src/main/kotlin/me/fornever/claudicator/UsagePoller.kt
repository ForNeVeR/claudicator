/*
 * SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>
 *
 * SPDX-License-Identifier: MIT
 */

package me.fornever.claudicator

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration

internal data class PollingParameters(
    val executable: String,
    val interval: Duration
)

/** Loads the usage periodically, when the [parameters] change, and by a [request][refresh]. */
internal class UsagePoller(
    private val parameters: Flow<PollingParameters>,
    private val load: suspend (PollingParameters) -> UsageState
) {
    private val refreshRequests = Channel<Unit>(Channel.CONFLATED)

    fun refresh() {
        refreshRequests.trySend(Unit)
    }

    val states: Flow<UsageState> = channelFlow {
        parameters.distinctUntilChanged().collectLatest { parameters ->
            while (true) {
                val state = load(parameters)
                send(state)

                val isRequested = if (state.allowsAutomaticRefresh) {
                    withTimeoutOrNull(parameters.interval) { refreshRequests.receive() } != null
                } else {
                    refreshRequests.receive()
                    true
                }
                if (isRequested && state is UsageState.Failed) {
                    send(UsageState.Loading)
                }
            }
        }
    }
}

private val UsageState.allowsAutomaticRefresh: Boolean
    get() = this != UsageState.Failed(UsageError.CommandNotSupported)
