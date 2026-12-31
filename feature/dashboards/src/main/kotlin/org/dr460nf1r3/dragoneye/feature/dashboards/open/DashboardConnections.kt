package org.dr460nf1r3.dragoneye.feature.dashboards.open

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.hasLineVariables
import org.dr460nf1r3.dragoneye.core.diagram.PanelFiles
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.SharedFile
import org.dr460nf1r3.dragoneye.core.model.StackError
import javax.inject.Inject

internal class DashboardConnections
    @Inject
    constructor(
        private val open: OpenDashboards,
        private val loader: DashboardLoader,
        private val stars: StarredDashboards,
        private val variables: VariableControls,
        private val device: ScreenDevice,
        private val sources: DashboardSources,
    ) {
        /**
         * Connects a screen of the dashboard or of one of its panels, which must call [close] at its end. The [start]
         * is what the link to the screen says. Keeps the choices of the user in [saved].
         */
        fun open(
            uid: String,
            start: DashboardStart,
            saved: SavedStateHandle,
            scope: CoroutineScope,
        ): DashboardConnection {
            open.enter(uid, start, saved)
            val dashboard = open.find(uid, saved)
            dashboard.choices.onEach { saved.writeChoices(dashboard.storable(it)) }.launchIn(scope)
            return DashboardConnection(
                dashboard = dashboard,
                device = device,
                scope = scope,
                stars = { profile -> stars.changes(profile).map { it[uid] } },
                load = { asks -> loader.load(uid, dashboard, asks) },
            )
        }

        fun variables(
            connection: DashboardConnection,
            scope: CoroutineScope,
        ): VariableControl = variables.controlOf(connection, scope)

        // Android writes the saved state outside the app, and a value can be a part of a log line.
        private fun OpenDashboard.storable(choices: DashboardChoices): DashboardChoices =
            if (shown?.run { resolved.dashboard.hasLineVariables } == true) {
                choices.copy(selection = VariableSelection())
            } else {
                choices
            }

        /** The news panels of the dashboard can ask the [host] from now on. */
        fun permitFeed(
            host: String,
            connection: DashboardConnection,
            scope: CoroutineScope,
        ) {
            val profile = connection.dashboard.loaded?.profile ?: return
            scope.launch {
                sources.permitFeed(profile, host)
                connection.refresh()
            }
        }

        fun filesOf(dashboard: OpenDashboard): PanelFiles = sources.filesOf(dashboard)

        suspend fun save(
            dashboard: OpenDashboard,
            file: SharedFile,
        ): Outcome<String> = sources.save(dashboard, file)

        /** Null if the server took the star. */
        suspend fun setStarred(
            uid: String,
            profile: Profile,
            isStarred: Boolean,
        ): StackError? = stars.set(profile, uid, isStarred)

        fun close(uid: String) = open.close(uid)
    }
