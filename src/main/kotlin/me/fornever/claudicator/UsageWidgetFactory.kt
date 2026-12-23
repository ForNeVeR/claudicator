/*
 * SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>
 *
 * SPDX-License-Identifier: MIT
 */

package me.fornever.claudicator

import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.wm.StatusBarWidget
import com.intellij.openapi.wm.StatusBarWidgetFactory
import kotlinx.coroutines.CoroutineScope

/** Should be the same as in the `plugin.xml`. */
internal const val USAGE_WIDGET_ID = "me.fornever.claudicator.usage"

internal class UsageWidgetFactory : StatusBarWidgetFactory {
    override fun getId(): String = USAGE_WIDGET_ID

    override fun getDisplayName(): String = ClaudicatorBundle.message("widget.name")

    override fun createWidget(project: Project, scope: CoroutineScope): StatusBarWidget =
        UsageWidget(project.service<UsageService>(), scope)
}
