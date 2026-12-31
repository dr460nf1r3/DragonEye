package org.dr460nf1r3.dragoneye.surface.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import org.dr460nf1r3.dragoneye.core.variableview.VariableEvent
import org.dr460nf1r3.dragoneye.core.variableview.VariableLookup
import org.dr460nf1r3.dragoneye.surface.setup.SetupState.Content
import org.dr460nf1r3.dragoneye.surface.setup.SetupState.Step
import javax.inject.Inject

/**
 * Asks for the profile, and for a widget with a panel also for the dashboard, the panel and the values of its
 * variables. A tap on a row is the answer, and the last answer saves the choice. A step without a choice is left out.
 */
internal class WidgetSetupViewModel
    @Inject
    constructor(
        private val profiles: ProfileStore,
        private val lock: AppLockSettings,
        private val catalog: DashboardCatalog,
        private val panels: PanelSetup,
        private val widgets: ChosenWidgets,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(SetupState())
        private var request: SetupRequest? = null
        private var available: List<Profile> = emptyList()
        private var profile: Profile? = null
        private var dashboard: String? = null
        private var loading: Job? = null

        val state: StateFlow<SetupState> = mutableState.asStateFlow()
        val lookup: VariableLookup = panels.lookup

        /** A rotation calls it again, and the answers stay. */
        fun start(request: SetupRequest) {
            if (this.request == request) return
            this.request = request
            load(Step.PROFILE) { showProfiles(request) }
        }

        fun choose(id: String) {
            when (state.value.step) {
                Step.PROFILE -> {
                    available.find { it.id.value == id }?.let { load(Step.PROFILE) { enter(it) } }
                }

                Step.DASHBOARD -> {
                    dashboard = id
                    load(Step.PANEL) { contentOf(Step.PANEL) }
                }

                Step.PANEL,
                Step.VARIABLES,
                -> {
                    if (state.value.isChoosable(id)) {
                        val variables = panels.variablesOf(PanelKey(id))
                        if (variables == null) save() else load(Step.VARIABLES, variables) { variables }
                    }
                }
            }
        }

        fun change(event: VariableEvent) {
            load(Step.VARIABLES, panels.change(event)) { panels.load() }
        }

        /** The widget gets the values that the user sees. */
        fun save() {
            load(state.value.step) { widgets.finish(checkNotNull(request), panels.choice()) }
        }

        fun goBack() {
            Step.entries.getOrNull(state.value.step.ordinal - 1)?.let { step -> load(step) { contentOf(step) } }
        }

        fun retry() {
            val step = state.value.step
            load(step) { contentOf(step) }
        }

        private fun load(
            step: Step,
            meanwhile: Content = Content.Loading,
            read: suspend () -> Content,
        ) {
            loading?.cancel()
            loading =
                viewModelScope.launch {
                    show(step, meanwhile)
                    val content = read()
                    show(state.value.step, content)
                }
        }

        private suspend fun show(
            step: Step,
            content: Content,
        ) {
            val first = if (available.size > 1) Step.PROFILE else Step.DASHBOARD
            val isHidden = request?.hasPanel == true && lock.enabled.first()
            mutableState.update {
                SetupState(
                    step = step,
                    content = content,
                    isBackPossible = step > first,
                    isValueHidden = isHidden,
                    hasCharts = request?.kind == SetupRequest.Kind.CHART,
                )
            }
        }

        private suspend fun showProfiles(
            request: SetupRequest,
            isSkipping: Boolean = true,
        ): Content {
            available =
                profiles.profiles.first().filter {
                    request.hasPanel || it.alertmanagerUid != null
                }
            val single = available.singleOrNull()?.takeIf { isSkipping }
            return if (single == null) {
                Content
                    .Choices(available.map { SetupChoice(id = it.id.value, title = it.name, detail = it.grafanaUrl) })
            } else {
                enter(single)
            }
        }

        private suspend fun enter(chosen: Profile): Content {
            profile = chosen
            return if (request?.hasPanel == true) {
                show(Step.DASHBOARD, Content.Loading)
                contentOf(Step.DASHBOARD)
            } else {
                widgets.finish(checkNotNull(request), WidgetChoice.Alerts(chosen.id))
            }
        }

        private suspend fun contentOf(step: Step): Content =
            when (step) {
                Step.PROFILE -> {
                    showProfiles(checkNotNull(request), isSkipping = false)
                }

                Step.DASHBOARD -> {
                    catalog.choicesOf(checkNotNull(profile))
                }

                Step.PANEL -> {
                    val kind = checkNotNull(request).kind
                    panels.panelsOf(kind, checkNotNull(profile), checkNotNull(dashboard))
                }

                Step.VARIABLES -> {
                    panels.load()
                }
            }
    }

internal suspend fun ChosenWidgets.finish(
    request: SetupRequest,
    choice: WidgetChoice,
): Content {
    save(request.widget, choice)
    return Content.Done
}

internal suspend fun DashboardCatalog.choicesOf(profile: Profile): Content =
    when (val answer = search(profile, text = "")) {
        is Outcome.Failure -> {
            Content.Failed(answer.error)
        }

        is Outcome.Success -> {
            val sorted = answer.value.sortedWith(compareBy({ !it.isStarred }, { it.title.lowercase() }))
            Content.Choices(
                sorted.map {
                    SetupChoice(id = it.uid, title = it.title, detail = it.folder, isStarred = it.isStarred)
                },
            )
        }
    }
