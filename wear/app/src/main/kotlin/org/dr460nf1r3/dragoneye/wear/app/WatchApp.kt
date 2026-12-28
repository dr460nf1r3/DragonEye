package org.dr460nf1r3.dragoneye.wear.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.navigation3.rememberSwipeDismissableSceneStrategy
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.wear.app.action.ActionReactions
import org.dr460nf1r3.dragoneye.wear.app.action.ActionScreen
import org.dr460nf1r3.dragoneye.wear.app.action.ActionState
import org.dr460nf1r3.dragoneye.wear.app.action.ActionViewModel
import org.dr460nf1r3.dragoneye.wear.app.alerts.AlertScreen
import org.dr460nf1r3.dragoneye.wear.app.alerts.AlertsReactions
import org.dr460nf1r3.dragoneye.wear.app.alerts.AlertsScreen
import org.dr460nf1r3.dragoneye.wear.app.alerts.AlertsState
import org.dr460nf1r3.dragoneye.wear.app.alerts.AlertsViewModel
import org.dr460nf1r3.dragoneye.wear.app.alerts.ProfilesScreen
import org.dr460nf1r3.dragoneye.wear.app.alerts.find
import org.dr460nf1r3.dragoneye.wear.app.look.WatchTheme
import org.dr460nf1r3.dragoneye.wear.app.place.PlacesViewModel
import org.dr460nf1r3.dragoneye.wear.app.place.WatchPlace
import java.time.Instant

@Composable
internal fun WatchApp(
    places: PlacesViewModel,
    alerts: AlertsViewModel,
    action: ActionViewModel,
) {
    val open by places.places.collectAsStateWithLifecycle()
    val state by alerts.state.collectAsStateWithLifecycle()
    val result by action.state.collectAsStateWithLifecycle()
    val doubts by action.unsure.collectAsStateWithLifecycle()
    LifecycleResumeEffect(state is AlertsState.Loading) {
        alerts.refreshOld()
        onPauseOrDispose {}
    }
    val target = state::target
    val lastResult = rememberLast(result)
    WatchTheme {
        AppScaffold {
            NavDisplay(
                backStack = if (result == null) open else open + WatchPlace.Action,
                onBack = { if (result == null) places.leave(open.last()) else action.close() },
                sceneStrategies = listOf(rememberSwipeDismissableSceneStrategy()),
                entryProvider =
                    entryProvider {
                        entry<WatchPlace.Alerts> {
                            AlertsScreen(
                                state = state,
                                reactions =
                                    AlertsReactions(
                                        onAlert = { alert -> places.open(WatchPlace.Alert(alert)) },
                                        onProfiles = { places.open(WatchPlace.Profiles) },
                                        onRefresh = alerts::refresh,
                                        onPhone = { target(null)?.let(action::open) },
                                    ),
                            )
                        }
                        entry<WatchPlace.Profiles> {
                            ProfilesScreen(state) { profile ->
                                alerts.choose(profile)
                                places.leave(WatchPlace.Profiles)
                            }
                        }
                        entry<WatchPlace.Alert> { place ->
                            AlertScreen(
                                state = state,
                                alert = state.find(place.fingerprint),
                                isUnsure = state.isUnsure(place.fingerprint, doubts),
                                reactions =
                                    AlertsReactions(
                                        onAct = { kind ->
                                            target(place.fingerprint)?.let { alert -> action.act(alert, kind) }
                                        },
                                        onPhone = { target(place.fingerprint)?.let(action::open) },
                                    ),
                            )
                        }
                        entry<WatchPlace.Action> {
                            val reactions = ActionReactions(action::undo, action::open, action::close)
                            lastResult?.let { last -> ActionScreen(last, reactions) }
                        }
                    },
            )
        }
    }
}

// The screen still shows it while it moves away.
@Composable
private fun rememberLast(state: ActionState?): ActionState? {
    var last by remember { mutableStateOf(state) }
    if (state != null) last = state
    return last
}

private fun AlertsState.find(alert: Fingerprint) = (this as? AlertsState.Shown)?.find(alert)

private fun AlertsState.target(alert: Fingerprint?) =
    (this as? AlertsState.Shown)?.run { PhoneTarget(alerts.profile, alert) }

// Newer data shows what the action did.
private fun AlertsState.isUnsure(
    alert: Fingerprint,
    doubts: Map<Fingerprint, Instant?>,
) = this is AlertsState.Shown && alert in doubts && doubts[alert] == alerts.reading.last?.readAt
