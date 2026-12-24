/*
 * SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>
 *
 * SPDX-License-Identifier: MIT
 */

package me.fornever.claudicator

import com.intellij.DynamicBundle
import com.intellij.ide.nls.NlsMessages
import com.intellij.openapi.util.NlsSafe
import com.intellij.openapi.util.text.HtmlBuilder
import com.intellij.openapi.util.text.HtmlChunk
import com.intellij.util.text.DateFormatUtil
import org.jetbrains.annotations.Nls
import java.text.NumberFormat
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

internal enum class RemainingLevel {
    NORMAL, WARNING, CRITICAL;

    companion object {
        fun of(remainingPercent: Double): RemainingLevel = when {
            remainingPercent <= 10 -> CRITICAL
            remainingPercent <= 25 -> WARNING
            else -> NORMAL
        }
    }
}

/** What to draw in the status bar. */
internal sealed interface UsagePresentation {
    val state: UsageState

    data class Message(
        @Nls val text: String,
        val isError: Boolean,
        override val state: UsageState
    ) : UsagePresentation

    data class Bars(
        val session: Limit,
        val week: Limit,
        val leftLabels: List<Limit>,
        val rightLabels: List<Limit>,
        override val state: UsageState
    ) : UsagePresentation

    data class Hidden(override val state: UsageState) : UsagePresentation

    data class Limit(
        val remainingPercent: Int,
        @Nls val text: String,
        val level: RemainingLevel
    )
}

internal fun UsageState.toPresentation(settings: ClaudicatorSettingsState): UsagePresentation = when (this) {
    UsageState.Loading ->
        UsagePresentation.Message(ClaudicatorBundle.message("widget.loading"), isError = false, state = this)

    is UsageState.Failed ->
        UsagePresentation.Message(ClaudicatorBundle.message("widget.error"), isError = true, state = this)

    UsageState.NotApplicable -> UsagePresentation.Hidden(state = this)

    is UsageState.Loaded -> {
        val session = report.session.toPresentation(settings.sessionPercentPrefix)
        val week = report.week.toPresentation(settings.weekPercentPrefix)
        fun labels(placement: PercentPlacement) = listOfNotNull(
            session.takeIf { settings.sessionPercentPlacement == placement },
            week.takeIf { settings.weekPercentPlacement == placement }
        )
        UsagePresentation.Bars(
            session,
            week,
            leftLabels = labels(PercentPlacement.LEFT),
            rightLabels = labels(PercentPlacement.RIGHT),
            state = this
        )
    }
}

/**
 * Paragraphs of the tooltip, each consisting of several lines.
 *
 * Only uses the already loaded data, so it's safe to call this on every mouse movement.
 */
internal fun UsageState.tooltip(now: Instant): List<List<@Nls String>> = when (this) {
    UsageState.Loading, UsageState.NotApplicable -> emptyList()
    is UsageState.Failed -> listOf(listOf(error.message), listOf(ClaudicatorBundle.message("widget.tooltip.retry")))
    is UsageState.Loaded -> listOf(
        report.session.describe(ClaudicatorBundle.message("limit.session"), now),
        report.week.describe(ClaudicatorBundle.message("limit.week"), now),
        listOf(describeUpdateTime(loadedAt, now), ClaudicatorBundle.message("widget.tooltip.refresh"))
    )
}

internal fun UsageState.tooltipDescription(now: Instant): HtmlChunk? {
    val paragraphs = tooltip(now).map { lines ->
        HtmlBuilder().appendWithSeparators(HtmlChunk.br(), lines.map(HtmlChunk::text)).toFragment()
    }
    if (paragraphs.isEmpty()) return null
    return HtmlBuilder().appendWithSeparators(HtmlChunk.p(), paragraphs).toFragment()
}

private fun UsageLimit?.toPresentation(@NlsSafe prefix: String): UsagePresentation.Limit {
    val rounded = this?.remainingPercent?.roundToInt()
    val percent = rounded?.let { formatPercent(it.toDouble()) } ?: ClaudicatorBundle.message("limit.unknown")
    return UsagePresentation.Limit(
        remainingPercent = rounded ?: 0,
        text = if (prefix.isEmpty()) percent else ClaudicatorBundle.message("widget.label", prefix, percent),
        level = if (this == null) RemainingLevel.NORMAL else RemainingLevel.of(remainingPercent)
    )
}

private fun UsageLimit?.describe(@Nls name: String, now: Instant): List<@Nls String> {
    if (this == null) return listOf(ClaudicatorBundle.message("widget.tooltip.not-reported", name))
    return listOf(ClaudicatorBundle.message("widget.tooltip.limit", name, formatPercent(remainingPercent))) +
        resetsAt?.let { describeResetTime(it, now) }.orEmpty()
}

private fun describeResetTime(resetsAt: Instant, now: Instant): List<@Nls String> {
    val timeLeft = Duration.between(now, resetsAt)
    return listOf(
        when {
            timeLeft <= Duration.ZERO -> ClaudicatorBundle.message("widget.tooltip.reset-passed")
            timeLeft < Duration.ofMinutes(1) -> ClaudicatorBundle.message("widget.tooltip.resets-soon")
            else -> ClaudicatorBundle.message("widget.tooltip.resets-in", formatMinutes(timeLeft))
        },
        // On a separate line, since the tooltip width is limited.
        ClaudicatorBundle.message("widget.tooltip.reset-time", DateFormatUtil.formatDateTime(resetsAt.toEpochMilli()))
    )
}

private fun describeUpdateTime(loadedAt: Instant, now: Instant): @Nls String {
    val age = Duration.between(loadedAt, now)
    return if (age < Duration.ofMinutes(1)) ClaudicatorBundle.message("widget.tooltip.updated-now")
    else ClaudicatorBundle.message("widget.tooltip.updated", formatMinutes(age))
}

private val UsageError.message: @Nls String
    get() = when (this) {
        is UsageError.ExecutableNotFound -> ClaudicatorBundle.message("error.executable-not-found", nameOrPath)
        is UsageError.CannotStart -> ClaudicatorBundle.message("error.cannot-start", message)
        is UsageError.NonZeroExitCode ->
            if (errorOutput.isEmpty()) ClaudicatorBundle.message("error.exit-code", exitCode.toString())
            else ClaudicatorBundle.message("error.exit-code-with-output", exitCode.toString(), errorOutput.take(500))
        UsageError.Timeout -> ClaudicatorBundle.message("error.timeout")
        UsageError.UntrustedProject -> ClaudicatorBundle.message("error.untrusted-project")
        UsageError.NoLimits -> ClaudicatorBundle.message("error.no-limits")
        UsageError.CommandNotSupported -> ClaudicatorBundle.message("error.command-not-supported")
    }

/** Up to two time units, with the seconds omitted. */
private fun formatMinutes(duration: Duration): @Nls String =
    NlsMessages.formatDurationApproximate(duration.truncatedTo(ChronoUnit.MINUTES).toMillis())

private fun formatPercent(percent: Double): @Nls String =
    NumberFormat.getPercentInstance(DynamicBundle.getLocale())
        .apply { maximumFractionDigits = 2 }
        .format(percent / 100.0)
