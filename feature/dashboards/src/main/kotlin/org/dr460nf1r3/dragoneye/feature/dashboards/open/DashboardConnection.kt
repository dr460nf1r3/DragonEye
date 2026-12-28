package org.dr460nf1r3.dragoneye.feature.dashboards.open

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.dashboard.DeviceZone
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlin.time.Duration.Companion.minutes

private val RECENT = Duration.ofHours(6)

/** What the dashboard and its full-screen panel have in common: the loaded dashboard, the choices and the refresh. */
internal class DashboardConnection(
    val dashboard: OpenDashboard,
    private val clock: Clock,
    private val device: DeviceZone,
    scope: CoroutineScope,
    stars: (ProfileId) -> Flow<Boolean?>,
    load: (Flow<Int>) -> Flow<LoadedDashboard>,
) {
    private val attempts = MutableStateFlow(0)
    private val manualRefreshes = MutableStateFlow(0)

    /** Counts how many times the user asked for new results. */
    val refreshes: StateFlow<Int> = manualRefreshes.asStateFlow()

    val loaded: SharedFlow<LoadedDashboard> =
        load(attempts).shareIn(scope, SharingStarted.WhileSubscribed(), replay = 1)

    /** The star that the user changed. Null means that the dashboard still has the one that the server gave. */
    val star: Flow<Boolean?> =
        loaded
            .filterIsInstance<LoadedDashboard.Ready>()
            .map { it.profile.id }
            .distinctUntilChanged()
            .flatMapLatest(stars)
            .distinctUntilChanged()

    /** Has the changed star, because the engine only keeps a snapshot of a starred dashboard. */
    val ready: Flow<LoadedDashboard.Ready> =
        combine(loaded.filterIsInstance<LoadedDashboard.Ready>(), star) { ready, star -> ready.starred(star) }

    /** The time for the age of a snapshot. It is null while the dashboard is live. */
    val snapshotClock: Flow<Instant?> =
        loaded
            .map { (it as? LoadedDashboard.Ready)?.snapshot != null }
            .distinctUntilChanged()
            .flatMapLatest { isSnapshot -> if (isSnapshot) minutes() else flowOf(null) }

    /** The panels refresh by themselves, so their [results] end when there is no dashboard to show. */
    fun <T> whileOpen(results: Flow<T>): Flow<T> =
        loaded
            .map { it !is LoadedDashboard.Failed }
            .distinctUntilChanged()
            .flatMapLatest { isOpen -> if (isOpen) results else emptyFlow() }

    /** Asks for new results, and for the dashboard itself if the last attempt to load it failed. */
    fun refresh() {
        val current = dashboard.loaded
        if (current == null || dashboard.isOutdated) {
            dashboard.isOutdated = true
            attempts.update { it + 1 }
        } else {
            manualRefreshes.update { it + 1 }
        }
    }

    /** The user can travel while the dashboard is open, so each state asks for it again. */
    fun deviceZone(): ZoneId = device.current()

    fun recentPeriod(): TimeRange = clock.instant().let { now -> TimeRange(start = now - RECENT, end = now) }

    private fun minutes(): Flow<Instant> =
        flow {
            while (true) {
                emit(clock.instant())
                delay(1.minutes)
            }
        }
}
