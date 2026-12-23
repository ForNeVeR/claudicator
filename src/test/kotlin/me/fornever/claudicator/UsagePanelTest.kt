/*
 * SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>
 *
 * SPDX-License-Identifier: MIT
 */

package me.fornever.claudicator

import com.intellij.openapi.application.EDT
import com.intellij.testFramework.common.timeoutRunBlocking
import com.intellij.testFramework.junit5.TestApplication
import kotlinx.coroutines.Dispatchers
import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@TestApplication
class UsagePanelTest {

    @Test
    fun `panel is only visible when there is something to show`() = timeoutRunBlocking(context = Dispatchers.EDT) {
        val settings = ClaudicatorSettingsState()
        val panel = UsagePanel()

        panel.show(UsageState.NotApplicable.toPresentation(settings))
        assertFalse(panel.isVisible)
        assertNull(panel.toolTipText)

        panel.show(UsageState.Loaded(usageReport, loadedAt).toPresentation(settings))
        assertTrue(panel.isVisible)

        panel.show(UsageState.Failed(UsageError.Timeout).toPresentation(settings))
        assertTrue(panel.isVisible)
    }
}
