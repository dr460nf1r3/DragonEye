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
import org.dr460nf1r3.dragoneye.core.dashboard.PanelReader
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import org.dr460nf1r3.dragoneye.surface.setup.SetupState.Content
import org.dr460nf1r3.dragoneye.surface.setup.SetupState.Step
import javax.inject.Inject

/**
 * Asks for the profile, and for a stat widget also for the dashboard and the panel. A tap on a row is the answer, and
 * the last answer saves the choice. A step with one profile is left out.
 */
internal class WidgetSetupViewModel
    @Inject
    constructor(
        private val profiles: ProfileStore,
        private val lock: AppLockSettings,
        private val catalog: DashboardCatalog,
        private val panels: PanelReader,
        private val widgets: ChosenWidgets,
    ) : ViewModel() {
        private val mutableState = MutableStateFlow(SetupState())
        private var request: SetupRequest? = null
        private var available: List<Profile> = emptyList()
        private var profile: Profile? = null
        private var dashboard: String? = null
        private var loading: Job? = null

        val state: StateFlow<SetupState> = mutableState.asStateFlow()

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
                    load(Step.PANEL) { showPanels(id) }
                }

                Step.PANEL -> {
                    if (state.value.isChoosable(id)) {
                        load(Step.PANEL) {
                            finish(WidgetChoice.Stat(checkNotNull(profile).id, checkNotNull(dashboard), PanelKey(id)))
                        }
                    }
                }
            }
        }

        fun goBack() {
            when (state.value.step) {
                Step.PROFILE -> Unit
                Step.DASHBOARD -> request?.let { load(Step.PROFILE) { showProfiles(it, isSkipping = false) } }
                Step.PANEL -> load(Step.DASHBOARD) { showDashboards() }
            }
        }

        fun retry() {
            val open = dashboard
            when (state.value.step) {
                Step.PROFILE -> Unit
                Step.DASHBOARD -> load(Step.DASHBOARD) { showDashboards() }
                Step.PANEL -> if (open != null) load(Step.PANEL) { showPanels(open) }
            }
        }

        private fun load(
            step: Step,
            read: suspend () -> Content,
        ) {
            loading?.cancel()
            loading =
                viewModelScope.launch {
                    show(step, Content.Loading)
                    val content = read()
                    show(state.value.step, content)
                }
        }

        private suspend fun show(
            step: Step,
            content: Content,
        ) {
            val first = if (available.size > 1) Step.PROFILE else Step.DASHBOARD
            val isHidden = request?.kind == SetupRequest.Kind.STAT && lock.enabled.first()
            mutableState.update {
                SetupState(step = step, content = content, isBackPossible = step > first, isValueHidden = isHidden)
            }
        }

        private suspend fun showProfiles(
            request: SetupRequest,
            isSkipping: Boolean = true,
        ): Content {
            available =
                profiles.profiles.first().filter {
                    request.kind == SetupRequest.Kind.STAT || it.alertmanagerUid != null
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
            return if (request?.kind == SetupRequest.Kind.STAT) {
                show(Step.DASHBOARD, Content.Loading)
                showDashboards()
            } else {
                finish(WidgetChoice.Alerts(chosen.id))
            }
        }

        private suspend fun showDashboards(): Content =
            when (val answer = catalog.search(checkNotNull(profile), text = "")) {
                is Outcome.Failure -> {
                    Content.Failed(answer.error)
                }

                is Outcome.Success -> {
                    val sorted = answer.value.sortedWith(compareBy({ !it.isStarred }, { it.title.lowercase() }))
                    Content
                        .Choices(
                            sorted.map {
                                SetupChoice(id = it.uid, title = it.title, detail = it.folder, isStarred = it.isStarred)
                            },
                        )
                }
            }

        private suspend fun showPanels(uid: String): Content {
            dashboard = uid
            return when (val answer = panels.panels(checkNotNull(profile), uid)) {
                is Outcome.Failure -> {
                    Content.Failed(answer.error)
                }

                is Outcome.Success -> {
                    val stats = answer.value.filter { it.panel.content is PanelContent.Stat }
                    Content
                        .Choices(
                            stats.map { (panel, hasPossibleLogLines) ->
                                SetupChoice(
                                    id = panel.key.value,
                                    title = panel.title,
                                    detail = panel.description,
                                    hasPossibleLogLines = hasPossibleLogLines,
                                )
                            },
                        )
                }
            }
        }

        private suspend fun finish(choice: WidgetChoice): Content {
            widgets.save(checkNotNull(request).widget, choice)
            return Content.Done
        }
    }
