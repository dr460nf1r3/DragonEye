package org.dr460nf1r3.dragoneye.feature.dashboards.open

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.dashboard.DeviceZone
import org.dr460nf1r3.dragoneye.core.diagram.PanelFiles
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.dashboards.navigation.DashboardKey
import java.time.Clock
import javax.inject.Inject

internal class DashboardConnections
    @Inject
    constructor(
        private val open: OpenDashboards,
        private val loader: DashboardLoader,
        private val stars: StarredDashboards,
        private val clock: Clock,
        private val device: DeviceZone,
        private val sources: DashboardSources,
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
            dashboard.choices.onEach(saved::writeChoices).launchIn(scope)
            return DashboardConnection(
                dashboard = dashboard,
                clock = clock,
                device = device,
                scope = scope,
                stars = { profile -> stars.changes(profile).map { it[uid] } },
                load = { attempts -> loader.load(uid, dashboard, attempts) },
            )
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

        /** Null if the server took the star. */
        suspend fun setStarred(
            uid: String,
            profile: Profile,
            isStarred: Boolean,
        ): StackError? = stars.set(profile, uid, isStarred)

        fun close(uid: String) = open.close(uid)
    }
