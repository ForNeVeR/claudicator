/*
 * SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>
 *
 * SPDX-License-Identifier: MIT
 */

package me.fornever.claudicator

import com.intellij.ide.HelpTooltip
import com.intellij.openapi.application.EDT
import com.intellij.openapi.wm.CustomStatusBarWidget
import com.intellij.ui.ClickListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.awt.event.MouseEvent
import javax.swing.JComponent

internal class UsageWidget(private val service: UsageService, scope: CoroutineScope) : CustomStatusBarWidget {

    // The widget may be created on a background thread, while the component should not be.
    private val panel by lazy(LazyThreadSafetyMode.NONE) {
        UsagePanel().also {
            object : ClickListener() {
                override fun onClick(event: MouseEvent, clickCount: Int): Boolean {
                    HelpTooltip.hide(it) // it shows the old data
                    service.refresh()
                    return true
                }
            }.installOn(it)
        }
    }

    // The passed scope belongs to the project and not to the widget, so the job has to be canceled explicitly.
    private val updateJob: Job = scope.launch(Dispatchers.EDT) {
        combine(service.state, ClaudicatorSettings.getInstance().states, UsageState::toPresentation)
            .distinctUntilChanged()
            .collect { panel.show(it) }
    }

    override fun ID(): String = USAGE_WIDGET_ID

    override fun getComponent(): JComponent = panel

    override fun dispose() {
        updateJob.cancel()
    }
}
