/*
 * SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>
 *
 * SPDX-License-Identifier: MIT
 */

package me.fornever.claudicator

import com.intellij.ide.HelpTooltip
import com.intellij.openapi.util.text.HtmlChunk
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.panels.HorizontalLayout
import com.intellij.util.ui.JBDimension
import com.intellij.util.ui.JBUI
import org.jetbrains.annotations.Nls
import java.awt.Color
import java.awt.Font
import java.awt.GridLayout
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import java.time.Instant
import javax.accessibility.AccessibleContext
import javax.swing.JPanel
import javax.swing.JProgressBar
import javax.swing.SwingConstants

/** Two thin progress bars (one above another) with optional labels on the sides, or a message. */
internal class UsagePanel : JPanel(HorizontalLayout(6, SwingConstants.CENTER)) {

    private val sessionBar = LimitBar()
    private val weekBar = LimitBar()
    private val bars = JPanel(GridLayout(2, 1, 0, JBUI.scale(3))).apply {
        isOpaque = false
        add(sessionBar)
        add(weekBar)
    }

    private var state: UsageState = UsageState.Loading

    private val tooltip = HelpTooltip().setTitle(HtmlChunk.text(ClaudicatorBundle.message("widget.tooltip.title")).bold())

    init {
        isOpaque = false

        // The description contains the relative time, so it has to be updated before the tooltip is shown.
        val tooltipUpdater = object : MouseAdapter() {
            override fun mouseEntered(e: MouseEvent) = updateTooltip()
            override fun mouseMoved(e: MouseEvent) = updateTooltip()
        }
        addMouseListener(tooltipUpdater)
        addMouseMotionListener(tooltipUpdater)
        tooltip.installOn(this)
    }

    fun show(presentation: UsagePresentation) {
        removeAll()
        when (presentation) {
            is UsagePresentation.Message -> {
                val color = if (presentation.isError) JBUI.CurrentTheme.Label.errorForeground() else normalColor
                add(StatusBarLabel(presentation.text, color))
            }
            is UsagePresentation.Bars -> {
                sessionBar.value = presentation.session.remainingPercent
                weekBar.value = presentation.week.remainingPercent

                presentation.leftLabels.forEach { add(it.createLabel()) }
                add(bars)
                presentation.rightLabels.forEach { add(it.createLabel()) }
            }
            is UsagePresentation.Hidden -> {}
        }

        state = presentation.state
        updateTooltip()
        isVisible = presentation !is UsagePresentation.Hidden
        revalidate()
        repaint()
    }

    /** Only uses the already loaded data. */
    private fun updateTooltip() {
        tooltip.setDescription(state.tooltipDescription(Instant.now()))
    }

    override fun getAccessibleContext(): AccessibleContext {
        if (accessibleContext == null) {
            accessibleContext = object : AccessibleJPanel() {
                override fun getAccessibleName(): String = ClaudicatorBundle.message("widget.name")
                override fun getAccessibleDescription(): String =
                    state.tooltip(Instant.now()).flatten().joinToString("\n")
            }
        }
        return accessibleContext
    }

    private fun UsagePresentation.Limit.createLabel() = StatusBarLabel(text, level.color)
}

private val normalColor: Color
    get() = JBUI.CurrentTheme.StatusBar.Widget.FOREGROUND

private val RemainingLevel.color: Color
    get() = when (this) {
        RemainingLevel.NORMAL -> normalColor
        RemainingLevel.WARNING -> JBUI.CurrentTheme.Label.warningForeground()
        RemainingLevel.CRITICAL -> JBUI.CurrentTheme.Label.errorForeground()
    }

private class LimitBar : JProgressBar(0, 100) {
    init {
        isOpaque = false
        preferredSize = JBDimension(60, 4)
    }
}

private class StatusBarLabel(@Nls text: String, color: Color) : JBLabel(text) {
    init {
        foreground = color
        border = JBUI.Borders.emptyRight(1) // otherwise, the last character may be clipped on scaled displays
    }

    override fun getFont(): Font = JBUI.CurrentTheme.StatusBar.font()
}
