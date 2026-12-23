/*
 * SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>
 *
 * SPDX-License-Identifier: MIT
 */

package me.fornever.claudicator

import com.intellij.configurationStore.deserialize
import com.intellij.configurationStore.serialize
import com.intellij.testFramework.junit5.TestApplication
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.time.Duration.Companion.minutes

@TestApplication
class ClaudicatorSettingsTest {

    @Test
    fun `settings are persisted`() {
        val state = ClaudicatorSettingsState(
            sessionPercentPlacement = PercentPlacement.HIDDEN,
            sessionPercentPrefix = "5h",
            weekPercentPlacement = PercentPlacement.LEFT,
            weekPercentPrefix = "",
            refreshIntervalMinutes = 42,
            claudePath = "/usr/bin/claude"
        )
        val element = assertNotNull(serialize(state))
        assertEquals(state, element.deserialize(ClaudicatorSettingsState::class.java))
    }

    @Test
    fun `invalid values are corrected`() {
        val state = ClaudicatorSettingsState(refreshIntervalMinutes = 0, claudePath = " ")
        assertEquals(1.minutes, state.refreshInterval)
        assertEquals("claude", state.executable)
    }
}
