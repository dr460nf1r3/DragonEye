package org.dr460nf1r3.dragoneye.offline

import kotlinx.coroutines.CoroutineScope
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.UserIdentity
import org.dr460nf1r3.dragoneye.core.dashboard.DashboardRefresh
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSummary
import org.dr460nf1r3.dragoneye.core.kept.KeptWriter
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAlertSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDashboardCatalog
import org.dr460nf1r3.dragoneye.testing.fakes.FakeKeptStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeOfflineStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileOwners
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSilenceControl
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

internal val HOME = SAMPLE_PROFILE.copy(alertmanagerUid = "alerts")
internal val WORK = SAMPLE_PROFILE.copy(id = ProfileId("work"), name = "Work")
internal val DRAGON = SessionState.SignedIn(UserIdentity("dragon", displayName = null, email = null))
internal val NOW: Instant = Instant.parse("2026-12-28T12:00:00Z")

internal fun summary(
    uid: String,
    isStarred: Boolean = true,
) = DashboardSummary(uid = uid, title = uid, folder = null, tags = emptyList(), isStarred = isStarred)

/** The refresh with fakes at its borders. */
internal class OfflineBench(
    scope: CoroutineScope,
) {
    val profiles = FakeProfileStore(HOME, WORK)
    val sessions = FakeSessions().apply { setState(HOME.id, DRAGON) }
    private val owners = FakeProfileOwners(sessions, profiles)
    val store = FakeOfflineStore(profiles, owners)
    val alerts = FakeAlertSource()
    val silences = FakeSilenceControl()
    val catalog = FakeDashboardCatalog()
    val kept = FakeKeptStore()
    val writer = KeptWriter(kept, scope)

    /** The UIDs of the refreshed dashboards in their order. */
    val asked = mutableListOf<String>()
    var onDashboard: suspend (String) -> Outcome<Unit> = { Outcome.Success(Unit) }
    private val dashboards =
        DashboardRefresh { _, uid ->
            asked += uid
            onDashboard(uid)
        }
    val refresh =
        OfflineRefresh(
            profiles = profiles,
            owners = owners,
            store = store,
            sources =
                OfflineSources(
                    alerts = alerts,
                    silences = silences,
                    catalog = catalog,
                    dashboards = dashboards,
                    kept = kept,
                ),
            writer = writer,
            clock = Clock.fixed(NOW, ZoneOffset.UTC),
        )
}
