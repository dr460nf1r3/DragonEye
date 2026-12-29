package org.dr460nf1r3.dragoneye.core.dashboard.kept

import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardRefresh
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardViewer
import org.dr460nf1r3.dragoneye.core.dashboard.execution.unseenView
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.dashboard.model.variablesOf
import org.dr460nf1r3.dragoneye.core.kept.KeptStore
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import javax.inject.Inject

/** Loads a starred dashboard with the values that the user saw last, and keeps it. */
internal class LiveDashboardRefresh
    @Inject
    constructor(
        private val catalog: DashboardCatalog,
        private val viewer: DashboardViewer,
        private val kept: KeptStore,
        private val panels: UnseenPanels,
    ) : DashboardRefresh {
        override suspend fun refresh(
            profile: Profile,
            uid: String,
        ): Outcome<Unit> {
            val last = kept.read(profile, KEPT_DASHBOARD, uid)?.value
            val resolved =
                catalog.load(profile, uid).then { dashboard ->
                    viewer.resolve(
                        profile = profile,
                        dashboard = dashboard,
                        selection = last?.choices() ?: VariableSelection(),
                        window = dashboard.window,
                    )
                }
            return resolved.then { panels.fill(it.unseenView(profile), last) }
        }
    }

// A variable that has the value of the dashboard follows a later change of the dashboard.
private fun DashboardSnapshot.choices(): VariableSelection =
    VariableSelection(
        values = resolved.variables.choices(),
        sections = resolved.rows.associate { it.key to resolved.variablesOf(it).choices() }.filterValues { it.any() },
    )

private fun List<ResolvedVariable>.choices(): Map<String, VariableValue> =
    filter { it.value != it.variable.saved }.associate { it.variable.name to it.value }
