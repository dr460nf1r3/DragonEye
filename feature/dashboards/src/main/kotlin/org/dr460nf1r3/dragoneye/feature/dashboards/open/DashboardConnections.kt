package org.dr460nf1r3.dragoneye.feature.dashboards.open

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import org.dr460nf1r3.dragoneye.core.dashboard.DeviceZone
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.dashboard.model.hasLineVariables
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import java.time.Clock
import javax.inject.Inject

internal class DashboardConnections
    @Inject
    constructor(
        private val open: OpenDashboards,
        private val loader: DashboardLoader,
        private val stars: StarredDashboards,
        private val variables: VariableControls,
        private val clock: Clock,
        private val device: DeviceZone,
    ) {
        /** Connects the screen of the dashboard itself, which must call [close] at its end. */
        fun open(
            key: DashboardKey,
            saved: SavedStateHandle,
            scope: CoroutineScope,
        ): DashboardConnection {
            open.enter(key, saved)
            return connect(key.uid, saved, scope)
        }

        /** Keeps the choices of the user in [saved]. */
        fun connect(
            uid: String,
            saved: SavedStateHandle,
            scope: CoroutineScope,
        ): DashboardConnection {
            val dashboard = open.find(uid, saved)
            dashboard.choices.onEach { saved.writeChoices(dashboard.storable(it)) }.launchIn(scope)
            return DashboardConnection(
                dashboard = dashboard,
                clock = clock,
                device = device,
                scope = scope,
                stars = { profile -> stars.changes(profile).map { it[uid] } },
                load = { attempts -> loader.load(uid, dashboard, attempts) },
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

        fun close(uid: String) = open.close(uid)
    }
