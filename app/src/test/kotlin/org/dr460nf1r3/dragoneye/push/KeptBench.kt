package org.dr460nf1r3.dragoneye.push

import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotStore
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.KeptContent
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.surface.AlertCounts
import org.dr460nf1r3.dragoneye.core.surface.KnownDashboards
import org.dr460nf1r3.dragoneye.core.surface.SurfaceReadings
import org.dr460nf1r3.dragoneye.core.surface.SurfaceSources
import org.dr460nf1r3.dragoneye.core.surface.SurfaceState
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import org.dr460nf1r3.dragoneye.login.KeptDashboardData
import org.dr460nf1r3.dragoneye.login.KeptData
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeChoiceStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileLogins
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeQueryLogStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSnapshotStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceWork
import java.time.Clock
import java.time.Instant

internal val WIDGETS = mapOf(1 to WidgetChoice.Alerts(HOME.id))
internal val DISK = mapOf(NotificationKey("disk") to mapOf(Fingerprint("a") to Instant.EPOCH))
private val COUNTS = Reading(Dated(AlertCounts(mapOf(AlertSeverity.CRITICAL to 2)), Instant.EPOCH))

/** What the phone keeps of [HOME], with counts of a widget. */
internal class KeptBench {
    val snapshots = FakeSnapshotStore()
    val choices = FakeChoiceStore()
    val queries = FakeQueryLogStore()
    val surfaces = FakeSurfaceStore(SurfaceState(WIDGETS, alerts = mapOf(HOME.id to COUNTS)))

    /** What the watch was told, with the reason that it shows. */
    val forgotten = mutableListOf<Pair<ProfileId, ReadProblem?>>()

    fun keptData(
        bench: PushBench,
        store: SnapshotStore = snapshots,
    ): KeptData {
        val sources =
            SurfaceSources(
                store = surfaces,
                profiles = FakeProfileStore(HOME),
                lock = FakeAppLockSettings(),
                logins = FakeProfileLogins(),
            )
        val readings =
            SurfaceReadings(
                sources = sources,
                display = FakeSurfaceDisplay(),
                work = FakeSurfaceWork(),
                clock = Clock.systemUTC(),
            )
        return KeptData(
            dashboardData = KeptDashboardData(snapshots = store, choices = choices),
            readings = readings,
            dashboards = KnownDashboards(),
            contents = setOf(KeptContent { profile, problem -> forgotten += profile to problem }),
            queries = queries,
            notifications = bench.shown,
        )
    }
}
