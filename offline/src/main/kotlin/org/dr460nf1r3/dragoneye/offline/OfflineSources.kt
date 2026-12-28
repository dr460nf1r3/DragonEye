package org.dr460nf1r3.dragoneye.offline

import org.dr460nf1r3.dragoneye.core.alerts.AlertSource
import org.dr460nf1r3.dragoneye.core.alerts.SilenceControl
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardCatalog
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardRefresh
import org.dr460nf1r3.dragoneye.core.dashboard.kept.KEPT_DASHBOARD
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.kept.KeptStore
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.isOfOneRequest
import java.time.Instant
import javax.inject.Inject

/** Reads what the phone keeps of a profile. The observers of each source save the answers, as they do for a screen. */
internal class OfflineSources
    @Inject
    constructor(
        private val alerts: AlertSource,
        private val silences: SilenceControl,
        private val catalog: DashboardCatalog,
        private val dashboards: DashboardRefresh,
        private val kept: KeptStore,
    ) {
        /** Gives the error that ended it, or null after the last read. */
        suspend fun read(
            profile: Profile,
            onDashboard: () -> Unit,
        ): StackError? = readAlerts(profile) ?: readDashboards(profile, onDashboard)

        private suspend fun readAlerts(profile: Profile): StackError? {
            if (profile.alertmanagerUid == null) return null
            return alerts.alerts(profile).end() ?: silences.silences(profile).end()
        }

        private suspend fun readDashboards(
            profile: Profile,
            onDashboard: () -> Unit,
        ): StackError? =
            when (val list = catalog.search(profile, "")) {
                is Outcome.Failure -> list.error
                is Outcome.Success -> readStarred(profile, list.value, onDashboard)
            }

        // The oldest one goes first, so each one gets its turn if the time is too short for all of them.
        private suspend fun readStarred(
            profile: Profile,
            all: List<DashboardSummary>,
            onDashboard: () -> Unit,
        ): StackError? {
            val times = kept.headers(profile, KEPT_DASHBOARD).associate { it.id to it.readAt }
            val starred = all.filter { it.isStarred }.sortedBy { times[it.uid] ?: Instant.MIN }
            return starred.firstNotNullOfOrNull { dashboard ->
                val answer = dashboards.refresh(profile, dashboard.uid)
                if (answer is Outcome.Success) onDashboard()
                answer.end()
            }
        }
    }

// A query that is wrong or not permitted says nothing about the server.
internal fun Outcome<*>.end(): StackError? = (this as? Outcome.Failure)?.run { error.takeUnless { it.isOfOneRequest } }
