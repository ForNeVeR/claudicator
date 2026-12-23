/*
 * SPDX-FileCopyrightText: 2026 Friedrich von Never <friedrich@fornever.me>
 *
 * SPDX-License-Identifier: MIT
 */

package me.fornever.claudicator

import com.intellij.ide.trustedProjects.TrustedProjects
import com.intellij.ide.trustedProjects.TrustedProjectsListener
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.intellij.openapi.diagnostic.logger
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.io.toNioPathOrNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlin.io.path.isDirectory

private val logger = logger<UsageService>()

/** Provides the Claude usage for the account used in the [project] directory. Only works while [state] is being collected. */
@Service(Service.Level.PROJECT)
internal class UsageService(private val project: Project, scope: CoroutineScope) {

    private val poller = UsagePoller(
        ClaudicatorSettings.getInstance().states.map { PollingParameters(it.executable, it.refreshInterval) },
        ::load
    )

    val state: StateFlow<UsageState> =
        poller.states.stateIn(scope, SharingStarted.WhileSubscribed(), UsageState.Loading)

    init {
        ApplicationManager.getApplication().messageBus.connect(scope)
            .subscribe(TrustedProjectsListener.TOPIC, object : TrustedProjectsListener {
                override fun onProjectTrusted(project: Project) {
                    if (project == this@UsageService.project) refresh()
                }
            })
    }

    fun refresh() {
        poller.refresh()
    }

    private suspend fun load(parameters: PollingParameters): UsageState {
        val state = doLoad(parameters)
        when (state) {
            is UsageState.Failed -> logger.warn("Cannot load the Claude usage: ${state.error}")
            UsageState.NotApplicable -> logger.info("The Claude account has no usage limits, the widget is hidden")
            UsageState.Loading, is UsageState.Loaded -> {}
        }
        return state
    }

    private suspend fun doLoad(parameters: PollingParameters): UsageState {
        // The project directory may contain configuration for the CLI, so do not run anything there without the user's consent.
        if (!TrustedProjects.isProjectTrusted(project)) return UsageState.Failed(UsageError.UntrustedProject)

        val projectDirectory = project.basePath?.toNioPathOrNull()?.takeIf { it.isDirectory() }
        return loadUsage(parameters.executable, projectDirectory)
    }
}
