package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.PanelReader
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.ListedPanel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelList
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelReading
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedDashboard
import org.dr460nf1r3.dragoneye.core.dashboard.model.TimeWindow
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then

class FakePanelReader : PanelReader {
    var error: StackError? = null

    /** The readings of each dashboard. */
    val dashboards = mutableMapOf<String, List<PanelReading>>()

    val refused = mutableMapOf<PanelKey, ListedPanel.Refusal>()

    /** The variables behind a panel. */
    val variables = mutableMapOf<PanelKey, Set<VariableKey>>()

    /** What the variables have with a selection. */
    var resolution: (VariableSelection) -> ResolvedDashboard = { snapshot(uid = "nodes", title = "Nodes").resolved }

    /** Runs before each answer, for example to delay it. */
    var whileReading: suspend () -> Unit = {}

    /** The selection of each question. */
    val selections = mutableListOf<VariableSelection>()

    /** The window of each question. */
    val windows = mutableListOf<TimeWindow?>()

    override suspend fun panels(
        profile: Profile,
        uid: String,
        selection: VariableSelection,
        window: TimeWindow?,
    ): Outcome<PanelList> =
        error.orElse {
            record(selection, window)
            whileReading()
            val listed =
                dashboards[uid].orEmpty().map { reading ->
                    val key = reading.panel.key
                    ListedPanel(reading.panel, refused[key], variables[key].orEmpty())
                }
            PanelList(DashboardView(profile, resolution(selection), widths = emptyMap()), listed)
        }

    override suspend fun read(
        profile: Profile,
        uid: String,
        panel: PanelKey,
        selection: VariableSelection,
        window: TimeWindow?,
    ): Outcome<PanelReading?> =
        error.orElse { record(selection, window) }.then {
            val found = dashboards[uid]?.find { reading -> reading.panel.key == panel }
            if (found == null) {
                Outcome.Failure(StackError.NotFound)
            } else {
                Outcome.Success(found.takeUnless { refused[panel] == ListedPanel.Refusal.CONFIDENTIAL })
            }
        }

    private fun record(
        selection: VariableSelection,
        window: TimeWindow?,
    ) {
        selections += selection
        windows += window
    }
}
