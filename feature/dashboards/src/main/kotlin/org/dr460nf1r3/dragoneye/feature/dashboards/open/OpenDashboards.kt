package org.dr460nf1r3.dragoneye.feature.dashboards.open

import androidx.lifecycle.SavedStateHandle
import dagger.hilt.android.scopes.ActivityRetainedScoped
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardStart
import javax.inject.Inject

private const val SAVED_CHOICES = "choices"

/**
 * The dashboards that are open. A dashboard and its full-screen panel are two screens with their own view models, but
 * show the same variables and the same results.
 */
@ActivityRetainedScoped
internal class OpenDashboards
    @Inject
    constructor() {
        private val open = mutableMapOf<String, OpenDashboard>()

        /** Continues with the choices in [saved] if Android ended the app since the dashboard was opened. */
        fun find(
            uid: String,
            saved: SavedStateHandle,
        ): OpenDashboard = open.getOrPut(uid) { OpenDashboard(saved.readChoices()) }

        /** The choices in [saved] are newer than the link that led to the dashboard. */
        fun enter(
            uid: String,
            start: DashboardStart,
            saved: SavedStateHandle,
        ) {
            val isNew = SAVED_CHOICES !in saved
            val dashboard = find(uid, saved)
            dashboard.visits++
            if (isNew && start != DashboardStart()) dashboard.start(start)
        }

        fun close(uid: String) {
            val dashboard = open[uid] ?: return
            dashboard.visits--
            if (dashboard.visits == 0) open -= uid
        }
    }

internal fun SavedStateHandle.readChoices(): DashboardChoices =
    get<String>(SAVED_CHOICES)?.let { Json.decodeFromString(it) } ?: DashboardChoices()

internal fun SavedStateHandle.writeChoices(choices: DashboardChoices) {
    this[SAVED_CHOICES] = Json.encodeToString(choices)
}
