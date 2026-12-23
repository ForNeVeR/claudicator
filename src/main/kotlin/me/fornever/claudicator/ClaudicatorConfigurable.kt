/*
 * SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>
 *
 * SPDX-License-Identifier: MIT
 */

package me.fornever.claudicator

import com.intellij.openapi.application.EDT
import com.intellij.openapi.fileChooser.FileChooserDescriptorFactory
import com.intellij.openapi.options.BoundConfigurable
import com.intellij.openapi.ui.DialogPanel
import com.intellij.openapi.util.NlsContexts
import com.intellij.ui.components.JBTextField
import com.intellij.ui.dsl.builder.AlignX
import com.intellij.ui.dsl.builder.COLUMNS_TINY
import com.intellij.ui.dsl.builder.Panel
import com.intellij.ui.dsl.builder.bindIntValue
import com.intellij.ui.dsl.builder.bindItem
import com.intellij.ui.dsl.builder.bindText
import com.intellij.ui.dsl.builder.columns
import com.intellij.ui.dsl.builder.panel
import com.intellij.ui.dsl.listCellRenderer.textListCellRenderer
import com.intellij.util.ui.launchOnShow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.reflect.KMutableProperty0

internal class ClaudicatorConfigurable : BoundConfigurable(ClaudicatorBundle.message("settings.title")) {

    private val settings = ClaudicatorSettings.getInstance()

    private var sessionPercentPlacement = settings.state.sessionPercentPlacement
    private var sessionPercentPrefix = settings.state.sessionPercentPrefix
    private var weekPercentPlacement = settings.state.weekPercentPlacement
    private var weekPercentPrefix = settings.state.weekPercentPrefix
    private var refreshIntervalMinutes = settings.state.refreshIntervalMinutes
    private var claudePath = settings.state.claudePath

    override fun createPanel(): DialogPanel = panel {
        percentRow(ClaudicatorBundle.message("settings.session-percent"), ::sessionPercentPlacement, ::sessionPercentPrefix)
        percentRow(ClaudicatorBundle.message("settings.week-percent"), ::weekPercentPlacement, ::weekPercentPrefix)
        row(ClaudicatorBundle.message("settings.refresh-interval")) {
            spinner(REFRESH_INTERVAL_MINUTES).bindIntValue(::refreshIntervalMinutes)
            label(ClaudicatorBundle.message("settings.refresh-interval.minutes"))
        }
        row(ClaudicatorBundle.message("settings.claude-path")) {
            val descriptor = FileChooserDescriptorFactory.singleFile()
                .withTitle(ClaudicatorBundle.message("settings.claude-path.chooser-title"))
            textFieldWithBrowseButton(descriptor)
                .align(AlignX.FILL)
                .bindText(::claudePath)
                .comment(ClaudicatorBundle.message("settings.claude-path.comment"))
                .applyToComponent { (textField as JBTextField).showDetectedPath() }
        }
    }

    override fun apply() {
        super.apply()
        settings.update(
            ClaudicatorSettingsState(
                sessionPercentPlacement,
                sessionPercentPrefix.trim(),
                weekPercentPlacement,
                weekPercentPrefix.trim(),
                refreshIntervalMinutes,
                claudePath.trim()
            )
        )
    }

    private fun Panel.percentRow(
        @NlsContexts.Label text: String,
        placement: KMutableProperty0<PercentPlacement>,
        prefix: KMutableProperty0<String>
    ) {
        row(text) {
            comboBox(PercentPlacement.entries, textListCellRenderer("") { it.displayName })
                .bindItem(placement::get) { it?.let(placement::set) }
            textField()
                .label(ClaudicatorBundle.message("settings.percent-prefix"))
                .columns(COLUMNS_TINY)
                .bindText(prefix)
        }
    }

    private fun JBTextField.showDetectedPath() {
        launchOnShow("claudicator: detect the Claude executable") {
            val path = withContext(Dispatchers.IO) { findExecutableInPath(DEFAULT_EXECUTABLE_NAME) }
            withContext(Dispatchers.EDT) {
                emptyText.text = path?.toString() ?: ClaudicatorBundle.message("settings.claude-path.not-detected")
            }
        }
    }
}

private val PercentPlacement.displayName: String
    get() = when (this) {
        PercentPlacement.LEFT -> ClaudicatorBundle.message("settings.percent-placement.left")
        PercentPlacement.RIGHT -> ClaudicatorBundle.message("settings.percent-placement.right")
        PercentPlacement.HIDDEN -> ClaudicatorBundle.message("settings.percent-placement.hidden")
    }
