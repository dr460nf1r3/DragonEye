package org.dr460nf1r3.dragoneye.push.work

import androidx.work.NetworkType
import androidx.work.WorkInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.PushChoice
import org.dr460nf1r3.dragoneye.testing.fakes.groupOf
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration

/** The end of a silence between two refreshes. */
@RunWith(RobolectricTestRunner::class)
@Config(application = WorkApplication::class)
class SilenceWorkTest {
    @get:Rule
    val work = WorkRule()
    private val graph get() = work.graph
    private val queue by lazy { graph.queue() }
    private val home = WITH_RELAY.id

    @Before
    fun saveProfile() {
        runTest { graph.profiles.save(WITH_RELAY) }
    }

    @Test
    fun `the refresh after a push finds a silence and wakes up before the end of the next one`() =
        runTest {
            graph.silences.silences +=
                listOf(silenceIn(minutes = 10, id = "soon"), silenceIn(minutes = 60, id = "later"))

            queue.refresh(home, scopeOf())
            work.connect(work.named("refresh-home").single())

            assertEquals(listOf("soon"), graph.shownSilences)
            assertEquals(Duration.ofMinutes(45), work.waitOf(wakeUps().single()))
        }

    @Test
    fun `the wake-up reads the silences when there is a network`() =
        runTest {
            queue.refreshSilencesAt(home, graph.clock.instant() + Duration.ofMinutes(45))
            graph.silences.silences += silenceIn(minutes = 10)
            assertEquals(emptyList<WorkInfo>(), refreshes())

            work.passDelay(wakeUps().single())
            assertEquals(NetworkType.CONNECTED, refreshes().single().constraints.requiredNetworkType)
            assertEquals(emptyList<String>(), graph.shownSilences)
            work.connect(refreshes().single())

            assertEquals(listOf("maintenance"), graph.shownSilences)
        }

    @Test
    fun `a new moment replaces the old one, and no moment removes it`() =
        runTest {
            queue.refreshSilencesAt(home, graph.clock.instant() + Duration.ofMinutes(45))
            queue.refreshSilencesAt(home, graph.clock.instant() + Duration.ofMinutes(5))
            assertEquals(listOf(Duration.ofMinutes(5)), wakeUps().map(work::waitOf))

            queue.refreshSilencesAt(home, null)

            assertEquals(emptyList<WorkInfo>(), wakeUps())
        }

    @Test
    fun `a failed read of the silences is repeated without the alerts`() =
        runTest {
            graph.alerts.groups += groupOf("Disk")
            graph.silences.error = StackError.Unreachable
            queue.refresh(home, scopeOf("Disk"))
            work.connect(work.named("refresh-home").single())
            assertEquals("The alerts need no other attempt", emptyList<WorkInfo>(), open("refresh-home"))

            work.connect(refreshes().single())
            assertEquals(Duration.ofSeconds(30), work.waitOf(refreshes().single()))
            graph.silences.error = null
            graph.silences.silences += silenceIn(minutes = 10)
            work.connect(refreshes().single())

            assertEquals(listOf("maintenance"), graph.shownSilences)
            assertEquals("The alert makes one sound", 1, graph.shown.size)
        }

    @Test
    fun `the app reads the silences again after its own change`() =
        runTest {
            graph.silences.silences += silenceIn(minutes = 60)

            WorkModule.silenceListener(queue).onChanged(home)
            work.connect(refreshes().single())

            assertEquals(1, wakeUps().size)
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `another setting applies at once and to each profile, but not another change of the rules`() =
        runTest {
            val office = WITH_RELAY.copy(id = ProfileId("office"))
            graph.profiles.save(office)
            val process = Job()
            graph.schedule().start(CoroutineScope(process + UnconfinedTestDispatcher()))

            graph.store.updateRules { it.copy(areLockScreenActionsEnabled = true) }
            assertEquals(listOf(0, 0), listOf(home, office.id).map { refreshes(it).size })

            graph.store.updateRules { it.copy(silences = it.silences.copy(leadMinutes = 60)) }
            assertEquals(listOf(1, 1), listOf(home, office.id).map { refreshes(it).size })
            process.cancel()
        }

    @Test
    fun `a profile that is gone or without notifications tells nothing`() =
        runTest {
            graph.silences.silences += silenceIn(minutes = 10)
            graph.store.updateState(home) { it.copy(choice = PushChoice.OFF) }
            queue.refreshSilences(home)
            queue.refreshSilences(ProfileId("gone"))

            work.connect(refreshes().single())
            work.connect(refreshes(ProfileId("gone")).single())

            assertEquals(emptyList<String>(), graph.shownSilences)
        }

    private suspend fun wakeUps() = open("silence-end-home")

    private suspend fun refreshes(profile: ProfileId = home) = open("silences-${profile.value}")

    private suspend fun open(name: String) = work.named(name).filterNot { it.state.isFinished }

    private fun silenceIn(
        minutes: Long,
        id: String = "maintenance",
    ) = silenceUntil(graph.clock.instant() + Duration.ofMinutes(minutes), id)
}
