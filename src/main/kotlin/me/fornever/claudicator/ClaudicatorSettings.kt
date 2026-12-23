/*
 * SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>
 *
 * SPDX-License-Identifier: MIT
 */

package me.fornever.claudicator

import com.intellij.openapi.components.RoamingType
import com.intellij.openapi.components.SerializablePersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service
import com.intellij.util.xmlb.annotations.OptionTag
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

internal enum class PercentPlacement { LEFT, RIGHT, HIDDEN }

internal val REFRESH_INTERVAL_MINUTES = 1..24 * 60

// Read-only properties are only persisted when annotated.
internal data class ClaudicatorSettingsState(
    @JvmField @OptionTag val sessionPercentPlacement: PercentPlacement = PercentPlacement.LEFT,
    @JvmField @OptionTag val sessionPercentPrefix: String = "h:",
    @JvmField @OptionTag val weekPercentPlacement: PercentPlacement = PercentPlacement.RIGHT,
    @JvmField @OptionTag val weekPercentPrefix: String = "w:",
    @JvmField @OptionTag val refreshIntervalMinutes: Int = 5,
    /** Empty means looking up in the `PATH`. */
    @JvmField @OptionTag val claudePath: String = ""
) {
    val executable: String
        get() = claudePath.trim().ifEmpty { DEFAULT_EXECUTABLE_NAME }

    val refreshInterval: Duration
        get() = refreshIntervalMinutes.coerceIn(REFRESH_INTERVAL_MINUTES).minutes
}

// The settings contain a path on the local machine, thus no roaming.
@Service(Service.Level.APP)
@State(name = "Claudicator", storages = [Storage("claudicator.xml", roamingType = RoamingType.DISABLED)])
internal class ClaudicatorSettings :
    SerializablePersistentStateComponent<ClaudicatorSettingsState>(ClaudicatorSettingsState()) {

    companion object {
        fun getInstance(): ClaudicatorSettings = service()
    }

    private val mutableStates = MutableStateFlow(state)
    val states: StateFlow<ClaudicatorSettingsState> = mutableStates.asStateFlow()

    override fun loadState(state: ClaudicatorSettingsState) {
        super.loadState(state)
        mutableStates.value = state
    }

    fun update(newState: ClaudicatorSettingsState) {
        mutableStates.value = updateState { newState }
    }
}
