package org.dr460nf1r3.dragoneye.push

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.auth.Authentication
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.TransportTrust
import org.dr460nf1r3.dragoneye.core.auth.http.Transport
import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotStore
import org.dr460nf1r3.dragoneye.core.dashboard.model.SnapshotSummary
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.KeptContent
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.Delivery
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.notify.ProfileNotifications
import org.dr460nf1r3.dragoneye.core.surface.AlertCounts
import org.dr460nf1r3.dragoneye.core.surface.KnownDashboards
import org.dr460nf1r3.dragoneye.core.surface.SurfaceReadings
import org.dr460nf1r3.dragoneye.core.surface.SurfaceSources
import org.dr460nf1r3.dragoneye.core.surface.SurfaceState
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import org.dr460nf1r3.dragoneye.login.KeptData
import org.dr460nf1r3.dragoneye.login.SessionEnds
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAppLockSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLocalNetworkAccess
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileLogins
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSealedStorage
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSnapshotStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceDisplay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSurfaceWork
import org.dr460nf1r3.dragoneye.testing.fakes.snapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Clock
import java.time.Instant
import javax.net.ssl.X509TrustManager

private val COUNTS =
    Reading(Dated(AlertCounts(mapOf(AlertSeverity.CRITICAL to 2)), Instant.EPOCH))

private val DISK = mapOf(NotificationKey("disk") to mapOf(Fingerprint("a") to Instant.EPOCH))
private val CRITICAL = LabelMatcher(name = "severity", value = "critical")

/** The sessions as the app wires them. */
@OptIn(ExperimentalCoroutinesApi::class)
class SignOutTest {
    private val snapshots = FakeSnapshotStore()
    private val storeThatObeysCancellation =
        object : SnapshotStore by snapshots {
            override suspend fun deleteAll(profile: ProfileId) {
                currentCoroutineContext().ensureActive()
                snapshots.deleteAll(profile)
            }
        }
    private val forgotten = mutableListOf<Pair<ProfileId, ReadProblem?>>()
    private val widgets = mapOf(1 to WidgetChoice.Alerts(HOME.id))
    private val surfaces = FakeSurfaceStore(SurfaceState(widgets, alerts = mapOf(HOME.id to COUNTS)))

    @Test
    fun `a sign-out deletes the snapshots of its profile only`() =
        runTest {
            val work = ProfileId("work")
            listOf(HOME.id, work).forEach { snapshots.write(it, snapshot(uid = "node", title = "Node")) }

            signOut(backgroundScope)

            assertEquals(emptyList<SnapshotSummary>(), snapshots.list(HOME.id))
            assertEquals(1, snapshots.list(work).size)
        }

    /** A dashboard that is still open gets its last answer while the app waits for the relay. */
    @Test
    fun `a snapshot that is written during the sign-out does not stay`() =
        runTest {
            signOut(backgroundScope) { snapshots.write(HOME.id, snapshot(uid = "late", title = "Late")) }

            assertEquals(emptyList<SnapshotSummary>(), snapshots.list(HOME.id))
        }

    @Test
    fun `a user who leaves the screen while the relay does not answer leaves no snapshot`() =
        runTest {
            val leaves = CompletableDeferred<Unit>()
            val screen =
                launch {
                    signOut(backgroundScope) {
                        snapshots.write(HOME.id, snapshot(uid = "late", title = "Late"))
                        leaves.complete(Unit)
                        awaitCancellation()
                    }
                }
            leaves.await()

            screen.cancelAndJoin()

            assertEquals(emptyList<SnapshotSummary>(), snapshots.list(HOME.id))
        }

    @Test
    fun `a sign-out deletes the counts of the widgets`() =
        runTest {
            signOut(backgroundScope)

            val end = Reading<Nothing>(last = null, problem = ReadProblem.SIGNED_OUT)
            assertEquals(SurfaceState(widgets, alerts = mapOf(HOME.id to end)), surfaces.state.first())
        }

    /** The watch keeps the names of the alerts, and it also has them while it is not connected. */
    @Test
    fun `a sign-out removes the content on the watch, before the login ends and after it`() =
        runTest {
            var before = 0
            signOut(backgroundScope) { before = forgotten.size }

            val end = HOME.id to ReadProblem.SIGNED_OUT
            assertEquals(1, before)
            assertEquals(listOf(end, end), forgotten)
        }

    @Test
    fun `a sign-out deletes what names an alert and keeps the choices of the user`() =
        runTest {
            val bench = PushBench(backgroundScope)
            val choices = ProfileNotifications(receivers = setOf("phone"), matchers = listOf(CRITICAL))
            bench.store.updateState(HOME.id) {
                choices.copy(
                    shown = DISK,
                    silences = mapOf(SilenceId("one") to Instant.EPOCH),
                )
            }

            bench.display.showUnreadable(HOME, StackError.Unreachable, Delivery.SOUND)

            signOut(backgroundScope, bench)

            assertNull(bench.display.unreadable)
            assertEquals(choices, bench.store.state(HOME.id).first())
        }

    /** The server can end it, and then nobody touches _Sign out_. The user must still see why an alert is missing. */
    @Test
    fun `the end of a session deletes what names an alert and keeps the note that the app cannot read it`() =
        runTest {
            val bench = PushBench(backgroundScope)
            bench.login.setState(HOME.id, DRAGON)
            snapshots.write(HOME.id, snapshot(uid = "node", title = "Node"))
            bench.store.updateState(HOME.id) { it.copy(shown = DISK) }
            backgroundScope.launch { SessionEnds(bench.profiles, bench.login, keptData(bench)).follow() }
            runCurrent()
            assertEquals(
                DISK,
                bench.store
                    .state(HOME.id)
                    .first()
                    .shown,
            )
            bench.display.showUnreadable(HOME, StackError.SignedOut, Delivery.SOUND)

            bench.login.setState(HOME.id, SessionState.SignedOut)
            runCurrent()

            assertEquals(ProfileNotifications(), bench.store.state(HOME.id).first())
            assertEquals(StackError.SignedOut to Delivery.SOUND, bench.display.unreadable)
            assertEquals("the same user usually signs in again", 1, snapshots.list(HOME.id).size)
        }

    private fun keptData(bench: PushBench): KeptData {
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
            snapshots = storeThatObeysCancellation,
            readings = readings,
            dashboards = KnownDashboards(),
            contents = setOf(KeptContent { profile, problem -> forgotten += profile to problem }),
            notifications = bench.shown,
        )
    }

    private suspend fun signOut(
        scope: CoroutineScope,
        bench: PushBench = PushBench(scope),
        meanwhile: suspend () -> Unit = {},
    ) {
        val profiles =
            object : ProfileStore by bench.profiles {
                override val profiles: Flow<List<Profile>> = bench.profiles.profiles.onStart { meanwhile() }
            }
        val transport = Transport(OkHttpClient(), NoServer, FakeLocalNetworkAccess())
        val authentication =
            Authentication(
                transport = transport,
                storage = FakeSealedStorage(),
                clock = Clock.systemUTC(),
                logger = FakeLogger(),
            )
        val sessions =
            PushModule.sessions(
                authentication = authentication,
                profiles = profiles,
                keptData = keptData(bench),
                exit = RelayExit(bench.registrar, scope),
            )
        sessions.signOut(HOME.id)
    }

    /** A sign-out without a login sends nothing. */
    private object NoServer : TransportTrust {
        override fun trustManager(includesUserStore: Boolean): X509TrustManager = error("There is no server")
    }
}
