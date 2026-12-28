package org.dr460nf1r3.dragoneye.push.work

import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkInfo
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.PushChoice
import org.dr460nf1r3.dragoneye.core.notify.RefreshScope
import org.dr460nf1r3.dragoneye.testing.fakes.groupOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
class WorkRefreshQueueTest {
    @get:Rule
    val work = WorkRule()
    private val graph get() = work.graph
    private val queue by lazy { WorkRefreshQueue(work.manager, graph.clock) }
    private val home = WITH_RELAY.id

    @Before
    fun saveProfile() {
        graph.alerts.groups += listOf(groupOf("Disk"), groupOf("Cpu"))
        runTest { graph.profiles.save(WITH_RELAY) }
    }

    @Test
    fun `waits for a network and shows only the alerts of the refresh`() =
        runTest {
            queue.refresh(home, scopeOf("Disk"))
            assertEquals(emptyList<Any>(), graph.shown)

            connectAll()

            assertEquals(listOf(listOf("Disk")), graph.shown)
        }

    @Test
    fun `a complete refresh shows each alert`() =
        runTest {
            queue.refresh(home, RefreshScope.Everything())

            connectAll()

            assertEquals(listOf(listOf("Disk", "Cpu")), graph.shown)
        }

    @Test
    fun `a second refresh does not replace the first one`() =
        runTest {
            queue.refresh(home, scopeOf("Disk"))
            queue.refresh(home, scopeOf("Cpu"))

            connectAll()

            assertEquals(listOf(listOf("Disk"), listOf("Cpu")), graph.shown)
        }

    @Test
    fun `a profile does not wait for another one`() =
        runTest {
            val office = WITH_RELAY.copy(id = ProfileId("office"))
            graph.profiles.save(office)
            queue.refresh(home, scopeOf("Disk"))
            queue.refresh(office.id, scopeOf("Cpu"))

            work.connect(refreshes(office.id).single())

            assertEquals(listOf(listOf("Cpu")), graph.shown)
        }

    @Test
    fun `waits longer after each failure and gives up after the fifth`() =
        runTest {
            graph.alerts.error = StackError.Unreachable
            queue.refresh(home, scopeOf("Disk"))

            val waits =
                List(4) {
                    work.connect(refreshes().single())
                    work.waitOf(refreshes().single())
                }
            work.connect(refreshes().single())

            assertEquals(listOf(30L, 60L, 120L, 240L).map(Duration::ofSeconds), waits)
            assertTrue(refreshes().single().state.isFinished)
            assertNotNull(graph.display.unreadable)
        }

    /** WorkManager also ends the work that waits for a work that failed. */
    @Test
    fun `a refresh that gives up leaves its alerts to the next one`() =
        runTest {
            graph.alerts.error = StackError.Unreachable
            queue.refresh(home, scopeOf("Disk"))
            queue.refresh(home, scopeOf("Cpu"))
            repeat(times = 5) { connectNext() }
            graph.alerts.error = null

            connectAll()

            assertEquals(listOf(listOf("Disk", "Cpu")), graph.shown)
        }

    @Test
    fun `a profile that is gone has nothing to refresh`() =
        runTest {
            queue.refresh(home, scopeOf("Disk"))
            graph.profiles.delete(home)

            connectAll()

            assertEquals(listOf(WorkInfo.State.SUCCEEDED), refreshes().map { it.state })
            assertEquals(emptyList<Any>(), graph.shown)
        }

    @Test
    fun `shows nothing if the user turned the notifications off before the network came`() =
        runTest {
            queue.refresh(home, scopeOf("Disk"))
            graph.store.updateState(home) { it.copy(choice = PushChoice.OFF) }

            connectAll()

            assertEquals(listOf(WorkInfo.State.SUCCEEDED), refreshes().map { it.state })
            assertEquals(emptyList<Any>(), graph.shown)
        }

    /** A phone that sleeps defers other work, and a phone without a quota must not drop the alert. */
    @Test
    fun `is expedited while the quota permits it`() {
        val spec = WorkRefreshQueue.requestOf(home, scopeOf("Disk")).workSpec

        assertTrue(spec.expedited)
        assertEquals(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST, spec.outOfQuotaPolicy)
    }

    private suspend fun refreshes(profile: ProfileId = home) = work.named("refresh-${profile.value}")

    private suspend fun open() = refreshes().filterNot { it.state.isFinished }

    private suspend fun connectAll() {
        while (open().isNotEmpty()) connectNext()
    }

    private suspend fun connectNext() {
        work.connect(open().single { it.state == WorkInfo.State.ENQUEUED })
    }
}
