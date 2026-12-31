package org.dr460nf1r3.dragoneye.surface.setup

import org.dr460nf1r3.dragoneye.core.dashboard.ChoiceStore
import org.dr460nf1r3.dragoneye.core.dashboard.PanelReader
import org.dr460nf1r3.dragoneye.core.dashboard.VariableEditor
import org.dr460nf1r3.dragoneye.core.dashboard.model.ListedPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelList
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.SectionKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.asKept
import org.dr460nf1r3.dragoneye.core.dashboard.model.checked
import org.dr460nf1r3.dragoneye.core.dashboard.model.select
import org.dr460nf1r3.dragoneye.core.dashboard.model.selectionFrom
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import org.dr460nf1r3.dragoneye.core.variableview.EditorLookup
import org.dr460nf1r3.dragoneye.core.variableview.VariableEvent
import org.dr460nf1r3.dragoneye.core.variableview.VariableLookup
import org.dr460nf1r3.dragoneye.core.variableview.VariableSource
import org.dr460nf1r3.dragoneye.core.variableview.forUser
import org.dr460nf1r3.dragoneye.surface.setup.SetupState.Content
import javax.inject.Inject

/**
 * Finds the panels of one dashboard and the variables of the panel that the user chose. It starts with the values that
 * the user has on the screen of the dashboard.
 */
internal class PanelSetup
    @Inject
    constructor(
        private val reader: PanelReader,
        private val choices: ChoiceStore,
        editor: VariableEditor,
    ) {
        private var kind = SetupRequest.Kind.STAT
        private var list: PanelList? = null
        private var chosen: ListedPanel? = null
        private var selection = VariableSelection()

        val lookup: VariableLookup = EditorLookup(editor, view = { list?.view })

        suspend fun panelsOf(
            kind: SetupRequest.Kind,
            profile: Profile,
            dashboard: String,
        ): Content {
            this.kind = kind
            chosen = null
            selection = choices.read(profile, dashboard)?.asKept() ?: VariableSelection()
            return when (val answer = reader.panels(profile, dashboard, selection)) {
                is Outcome.Failure -> {
                    Content.Failed(answer.error)
                }

                is Outcome.Success -> {
                    list = answer.value
                    selection =
                        answer.value.view.resolved
                            .checked(selection)
                    val fitting = answer.value.panels.filter { kind.shows(it.panel.content) }
                    Content.Choices(fitting.map { it.toChoice() })
                }
            }
        }

        /** Null if the panel has no variable that the user can change. */
        fun variablesOf(panel: PanelKey): Content.Variables? {
            val found = checkNotNull(list).panels.first { it.panel.key == panel }
            chosen = found
            selection = found.selectionFrom(selection)
            return variables().takeIf { it.hasVariables }
        }

        /** What the screen shows until the answer for the new value is there. */
        fun change(event: VariableEvent): Content.Variables {
            val panel = checkNotNull(chosen)
            selection =
                when (event) {
                    is VariableEvent.Choose -> {
                        val resolved = checkNotNull(list).view.resolved
                        resolved.select(selection, event.variable, event.value)
                    }

                    VariableEvent.Reset -> {
                        panel.selectionFrom(VariableSelection())
                    }

                    VariableEvent.Retry -> {
                        selection
                    }
                }
            return variables().copy(isBusy = true)
        }

        suspend fun load(): Content {
            val view = checkNotNull(list).view
            val key = checkNotNull(chosen).panel.key
            return when (val answer = reader.panels(view.profile, view.resolved.dashboard.uid, selection)) {
                is Outcome.Failure -> {
                    Content.Failed(answer.error)
                }

                is Outcome.Success -> {
                    list = answer.value
                    val found = answer.value.panels.find { it.panel.key == key }
                    if (found != null) {
                        chosen = found
                        selection = found.selectionFrom(selection)
                    }
                    variables().copy(isPanelMissing = found == null)
                }
            }
        }

        fun choice(): WidgetChoice.OfPanel {
            val view = checkNotNull(list).view
            val profile = view.profile.id
            val dashboard = view.resolved.dashboard.uid
            val panel = checkNotNull(chosen).panel.key
            return if (kind == SetupRequest.Kind.CHART) {
                WidgetChoice.Chart(profile = profile, dashboard = dashboard, panel = panel, selection = selection)
            } else {
                WidgetChoice.Stat(profile = profile, dashboard = dashboard, panel = panel, selection = selection)
            }
        }

        private fun variables(): Content.Variables {
            val panel = checkNotNull(chosen)
            val resolved = checkNotNull(list).view.resolved
            val shownIn = { section: SectionKey?, all: List<ResolvedVariable> ->
                all.forUser().filter { shown ->
                    val name = shown.variable.name
                    VariableKey(name, section) in panel.variables && name !in panel.panel.scope.values
                }
            }
            return Content.Variables(
                panel = panel.panel.title,
                source =
                    VariableSource(
                        dashboard = shownIn(null, resolved.variables),
                        sections = resolved.sections.mapValues { (section, all) -> shownIn(section, all) },
                        isChanged = selection != panel.selectionFrom(VariableSelection()),
                    ),
            )
        }
    }

internal fun SetupRequest.Kind.shows(content: PanelContent): Boolean =
    when (this) {
        SetupRequest.Kind.ALERTS -> false
        SetupRequest.Kind.STAT -> content is PanelContent.Stat
        SetupRequest.Kind.CHART -> content is PanelContent.TimeSeries
    }

internal fun ListedPanel.toChoice() =
    SetupChoice(
        id = panel.key.value,
        title = panel.title,
        detail = panel.description,
        refusal = refusal,
    )
