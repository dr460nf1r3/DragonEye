package org.dr460nf1r3.dragoneye.offline

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.dashboard.kept.KEPT_DASHBOARD
import org.dr460nf1r3.dragoneye.core.kept.KeptKind
import org.dr460nf1r3.dragoneye.core.kept.RefreshRun
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.contract.KEPT_TEXT
import org.dr460nf1r3.dragoneye.testing.fakes.contract.keptText
import org.dr460nf1r3.dragoneye.testing.fakes.signedInAs
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineRefreshTest {
    @Test
    fun `refreshes the starred dashboards, the oldest one first`() =
        runTest {
            val bench = OfflineBench(backgroundScope)
            bench.catalog.summaries += listOf("new", "old", "never").map { summary(it) }
            bench.catalog.summaries += summary("without a star", isStarred = false)
            bench.keep("new", ageInMinutes = 20)
            bench.keep("old", ageInMinutes = 90)

            assertEquals(run(RefreshRun.End.COMPLETE, dashboards = 3), bench.runHome())
            assertEquals(listOf("never", "old", "new"), bench.asked)
        }

    @Test
    fun `a profile without a login, a deleted one and data that nobody wants cost no request`() =
        runTest {
            val bench = OfflineBench(backgroundScope)
            bench.catalog.summaries += summary("a")
            bench.refresh.run(WORK.id)
            bench.refresh.run(ProfileId("deleted"))
            bench.store.setEnabled(false)
            bench.refresh.run(HOME.id)

            assertEquals(emptyList<String>(), bench.asked)
            assertEquals(listOf(null, null), listOf(HOME, WORK).map { bench.lastRun(it.id) })
        }

    @Test
    fun `the first problem of the server ends the run`() =
        runTest {
            val ends =
                listOf(
                    StackError.Unreachable to RefreshRun.End.UNREACHABLE,
                    StackError.SignedOut to RefreshRun.End.SIGNED_OUT,
                    StackError.Server(500, null) to RefreshRun.End.FAILED,
                )
            ends.forEach { (error, end) ->
                val bench = OfflineBench(backgroundScope)
                bench.catalog.summaries += listOf(summary("a"), summary("b"), summary("c"))
                bench.onDashboard = { if (it == "b") Outcome.Failure(error) else Outcome.Success(Unit) }

                assertEquals(run(end, dashboards = 1), bench.runHome())
                assertEquals("$error", listOf("a", "b"), bench.asked)
            }
        }

    @Test
    fun `a problem of the alerts, of the silences or of the list ends the run before the dashboards`() =
        runTest {
            val breaks =
                listOf<OfflineBench.() -> Unit>(
                    { alerts.error = StackError.Unreachable },
                    { silences.error = StackError.Unreachable },
                    { catalog.error = StackError.Unreachable },
                )
            breaks.forEach { breakIt ->
                val bench = OfflineBench(backgroundScope)
                bench.catalog.summaries += summary("a")
                bench.breakIt()

                assertEquals(run(RefreshRun.End.UNREACHABLE, dashboards = 0), bench.runHome())
                assertEquals(emptyList<String>(), bench.asked)
            }
        }

    @Test
    fun `what the user may not read or what is gone does not stop the rest`() =
        runTest {
            val bench = OfflineBench(backgroundScope)
            bench.catalog.summaries += listOf(summary("gone"), summary("b"))
            bench.silences.error = StackError.Forbidden("Viewer")
            bench.onDashboard = { if (it == "gone") Outcome.Failure(StackError.NotFound) else Outcome.Success(Unit) }

            assertEquals(run(RefreshRun.End.COMPLETE, dashboards = 1), bench.runHome())
        }

    @Test
    fun `a profile without an Alertmanager still refreshes its dashboards`() =
        runTest {
            val bench = OfflineBench(backgroundScope)
            bench.profiles.save(HOME.copy(alertmanagerUid = null))
            bench.alerts.error = StackError.Unreachable
            bench.catalog.summaries += summary("a")

            assertEquals(run(RefreshRun.End.COMPLETE, dashboards = 1), bench.runHome())
        }

    @Test
    fun `ends after two minutes and saves what it has`() =
        runTest {
            val bench = OfflineBench(backgroundScope)
            bench.catalog.summaries += List(5) { summary("$it") }
            bench.onDashboard = {
                delay(50.seconds)
                Outcome.Success(Unit)
            }

            assertEquals(run(RefreshRun.End.TIME_LIMIT, dashboards = 2), bench.runHome())
            assertEquals(2.minutes.inWholeMilliseconds, currentTime)
        }

    /** The run began for a user who is not there any more. */
    @Test
    fun `the next user does not see the last run of the user before`() =
        runTest {
            val bench = OfflineBench(backgroundScope)
            bench.catalog.summaries += summary("a")
            bench.onDashboard = {
                bench.sessions.setState(HOME.id, signedInAs("other"))
                Outcome.Success(Unit)
            }

            assertEquals(null, bench.runHome())
        }

    /** Android can end the process as soon as the work is done. */
    @Test
    fun `nothing waits for the writer at the end`() =
        runTest {
            val bench = OfflineBench(backgroundScope)
            bench.catalog.summaries += summary("a")
            bench.onDashboard = {
                bench.writer.save(HOME, keptText("first"))
                runCurrent()
                bench.writer.save(HOME, keptText("last"))
                Outcome.Success(Unit)
            }
            bench.runHome()

            assertEquals("last", bench.kept.read(HOME, KEPT_TEXT, "a")?.value)
        }

    private suspend fun OfflineBench.runHome(): RefreshRun? {
        refresh.run(HOME.id)
        return lastRun(HOME.id)
    }

    private suspend fun OfflineBench.lastRun(profile: ProfileId) = store.state(profile).first().lastRun

    // Only the header counts for the order, so the content can be of another type.
    private suspend fun OfflineBench.keep(
        uid: String,
        ageInMinutes: Long,
    ) {
        val kind = KeptKind(KEPT_DASHBOARD.name, KEPT_DASHBOARD.version, serializer<String>())
        val readAt = NOW.minusSeconds(ageInMinutes * 60)
        kept.write(HOME, keptText(text = "content", id = uid, kind = kind, readAt = readAt))
    }

    private fun run(
        end: RefreshRun.End,
        dashboards: Int,
    ) = RefreshRun(NOW, end, dashboards)
}
