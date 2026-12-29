package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.dashboard.execution.PanelExecution
import org.dr460nf1r3.dragoneye.core.dashboard.kept.KEPT_DASHBOARD
import org.dr460nf1r3.dragoneye.core.dashboard.model.OpenDashboard
import org.dr460nf1r3.dragoneye.core.kept.FeedReading
import org.dr460nf1r3.dragoneye.core.kept.KeptAttempt
import org.dr460nf1r3.dragoneye.core.kept.KeptStore
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import java.time.Clock
import javax.inject.Inject

/**
 * Gives the kept results of a dashboard while the stack does not answer. Each opening has an attempt of its own, so its
 * memory needs no owner.
 */
internal class DashboardOpening
    @Inject
    constructor(
        private val catalog: DashboardCatalog,
        private val kept: KeptStore,
        private val clock: Clock,
        private val execution: PanelExecution,
    ) {
        fun readings(
            profile: Profile,
            uid: String,
        ): Flow<FeedReading<OpenDashboard>> =
            KeptAttempt(
                clock = clock,
                kept = { snapshotOf(it, uid) },
                read = { asked -> catalog.load(asked, uid).then { Outcome.Success(OpenDashboard.Live(it)) } },
            ).readings(profile, owner = null)

        private suspend fun snapshotOf(
            profile: Profile,
            uid: String,
        ): Dated<OpenDashboard>? =
            kept.read(profile, KEPT_DASHBOARD, uid)?.let { last ->
                execution.remember(profile, last.value)
                Dated(OpenDashboard.Snapshot(last.value), last.readAt)
            }
    }
