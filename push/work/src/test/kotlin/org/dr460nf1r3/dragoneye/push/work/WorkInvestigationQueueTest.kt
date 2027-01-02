package org.dr460nf1r3.dragoneye.push.work

import androidx.work.NetworkType
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.InvestigationEnd.Again
import org.dr460nf1r3.dragoneye.core.notify.NotificationKey
import org.dr460nf1r3.dragoneye.core.notify.PushChoice
import org.dr460nf1r3.dragoneye.testing.fakes.groupOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(application = WorkApplication::class)
class WorkInvestigationQueueTest {
    @get:Rule
    val work = WorkRule()
    private val graph get() = work.graph
    private val run get() = graph.investigations
    private val queue by lazy { WorkInvestigationQueue(work.manager) }
    private val home = WITH_RELAY.id
    private val disk = NotificationKey("disk")
    private val cpu = NotificationKey("cpu")

    @Before
    fun saveProfile() {
        runTest { graph.profiles.save(WITH_RELAY) }
    }

    @Test
    fun `waits for a network and runs one time after a verdict`() =
        runTest {
            queue.investigate(home, disk)
            assertEquals(emptyList<Any>(), run.attempts)
            assertEquals(NetworkType.CONNECTED, open().single().constraints.requiredNetworkType)

            work.connect(open().single())

            assertEquals(listOf(ScriptedRun.Attempt(WITH_RELAY, disk, isLast = false)), run.attempts)
            assertEquals(emptyList<WorkInfo>(), open())
        }

    @Test
    fun `a fault that can go away has three attempts, after 30 and 60 seconds`() =
        runTest {
            run.ends += List(3) { Again() }
            queue.investigate(home, disk)

            val waits = List(2) { waitAfterAttempt() }
            assertEquals(listOf(30L, 60L).map(Duration::ofSeconds), waits)
            assertNextAttemptIsLast()
        }

    @Test
    fun `a server that wants a longer wait gets it, and the attempts go on`() =
        runTest {
            run.ends += listOf(Again(Duration.ofSeconds(90)), Again(), Again())
            queue.investigate(home, disk)
            assertEquals(Duration.ofSeconds(90), waitAfterAttempt())

            work.connect(open().single())
            assertEquals("The wait of the server is not over", 1, run.attempts.size)
            work.passDelay(open().single())
            assertEquals(Duration.ofSeconds(60), work.waitOf(open().single()))
            assertNextAttemptIsLast()
        }

    @Test
    fun `a server that wants a shorter wait does not get the attempts earlier`() =
        runTest {
            run.ends += Again(Duration.ofSeconds(5))
            queue.investigate(home, disk)

            assertEquals(Duration.ofSeconds(30), waitAfterAttempt())
        }

    @Test
    fun `a second call replaces the work of its group and not of another group or profile`() =
        runTest {
            val office = WITH_RELAY.copy(id = ProfileId("office"))
            graph.profiles.save(office)
            queue.investigate(home, disk)
            val first = open().single().id
            queue.investigate(home, cpu)
            queue.investigate(office.id, disk)
            queue.investigate(home, disk)

            val works = listOf(open(), open(group = cpu), open(office.id)).map { it.single() }
            assertTrue(works.none { it.id == first })
            works.forEach(work::connect)

            val done = run.attempts.map { it.profile.id to it.group }
            assertEquals(listOf(home to disk, home to cpu, office.id to disk), done)
        }

    @Test
    fun `a cancelled investigation does not run`() =
        runTest {
            queue.investigate(home, disk)
            queue.investigate(home, cpu)

            queue.cancel(home, disk)

            assertEquals(emptyList<WorkInfo>(), open())
            assertEquals(1, open(group = cpu).size)
        }

    /** The alert can end while the attempt ends, and WorkManager stops a cancelled worker a moment later. */
    @Test
    fun `a cancelled attempt does not add another one`() =
        runTest {
            queue.investigate(home, disk)
            queue.cancel(home, disk)

            queue.repeat(profile = home, group = disk, attempt = 2, wait = Duration.ofSeconds(90))

            assertEquals(emptyList<WorkInfo>(), open())
        }

    @Test
    fun `a profile that is gone or without notifications ends the work`() =
        runTest {
            val gone = ProfileId("gone")
            graph.store.updateState(home) { it.copy(choice = PushChoice.OFF) }
            queue.investigate(home, disk)
            queue.investigate(gone, disk)

            work.connect(open().single())
            work.connect(open(gone).single())

            assertEquals(emptyList<Any>(), run.attempts)
            assertEquals(emptyList<WorkInfo>(), open() + open(gone))
        }

    @Test
    fun `a refresh does not wait for an investigation`() =
        runTest {
            graph.alerts.groups += groupOf("Disk")
            val answer = CompletableDeferred<Unit>()
            run.during = answer::await
            queue.investigate(home, disk)
            work.connect(open().single())
            assertEquals(listOf(WorkInfo.State.RUNNING), investigations().map { it.state })

            graph.queue().refresh(home, scopeOf("Disk"))
            work.connect(work.named("refresh-home").single())
            assertEquals(listOf(listOf("Disk")), graph.shown)

            answer.complete(Unit)
            assertEquals(listOf(WorkInfo.State.SUCCEEDED), investigations().map { it.state })
        }

    @Test
    fun `is expedited while the quota permits it`() {
        val spec = WorkInvestigationQueue.requestOf(home, disk).workSpec

        assertTrue(spec.expedited)
        assertEquals(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST, spec.outOfQuotaPolicy)
    }

    private suspend fun waitAfterAttempt(): Duration {
        work.connect(open().single())
        return work.waitOf(open().single())
    }

    private suspend fun assertNextAttemptIsLast() {
        work.connect(open().single())
        assertEquals(listOf(false, false, true), run.attempts.map { it.isLast })
        assertEquals(emptyList<WorkInfo>(), open())
    }

    private suspend fun investigations(
        profile: ProfileId = home,
        group: NotificationKey = disk,
    ) = work.named("investigation-${profile.value}-${group.value}")

    private suspend fun open(
        profile: ProfileId = home,
        group: NotificationKey = disk,
    ) = investigations(profile, group).filterNot { it.state.isFinished }
}
