package org.dr460nf1r3.dragoneye.push.work

import androidx.work.WorkInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.notify.PushChoice
import org.dr460nf1r3.dragoneye.testing.fakes.groupOf
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(application = WorkApplication::class)
class WorkScheduleTest {
    @get:Rule
    val work = WorkRule()
    private val graph get() = work.graph
    private val home = WITHOUT_RELAY.id
    private var process = Job()

    @After
    fun stop() {
        process.cancel()
    }

    @Test
    fun `polls each profile without a relay with its own period`() =
        runTest {
            val office = WITHOUT_RELAY.copy(id = ProfileId("office"))
            val pushed = WITH_RELAY.copy(id = ProfileId("pushed"))
            graph.store.updateState(office.id) { it.copy(pollingMinutes = 60) }

            start(WITHOUT_RELAY, office, pushed)

            assertEquals(listOf(Duration.ofMinutes(15)), periodsOf(home))
            assertEquals(listOf(Duration.ofMinutes(60)), periodsOf(office.id))
            assertEquals(emptyList<Duration>(), periodsOf(pushed.id))
        }

    @Test
    fun `a new period keeps the work and its last run`() =
        runTest {
            start(WITHOUT_RELAY)
            work.connect(polling().single())
            val old = polling().single()

            graph.store.updateState(home) { it.copy(pollingMinutes = 30) }

            assertEquals(listOf(old.id), polling().map { it.id })
            assertEquals(listOf(Duration.ofMinutes(30)), periodsOf(home))
            assertEquals(Duration.ofMinutes(30), work.waitOf(polling().single()))
        }

    /** The refresh writes the state of the profile, so a change without a new period must not touch the work. */
    @Test
    fun `a refresh does not change the schedule`() =
        runTest {
            graph.alerts.groups += groupOf("Disk")
            start(WITHOUT_RELAY)
            val old = polling().single()
            assertEquals(emptyList<Any>(), graph.shown)

            work.connect(old)

            assertEquals(listOf(listOf("Disk")), graph.shown)
            assertEquals(old.generation, polling().single().generation)
        }

    @Test
    fun `polls again after each period`() =
        runTest {
            start(WITHOUT_RELAY)
            work.connect(polling().single())

            work.passPeriod(polling().single())
            work.connect(polling().single())

            assertEquals(2, graph.shown.size)
        }

    @Test
    fun `a failed poll waits for the next period`() =
        runTest {
            graph.alerts.error = StackError.Unreachable
            start(WITHOUT_RELAY)

            work.connect(polling().single())

            assertEquals(Duration.ofMinutes(15), work.waitOf(polling().single()))
        }

    @Test
    fun `stops the polling when a profile gets a relay and starts it again without one`() =
        runTest {
            start(WITHOUT_RELAY)

            graph.profiles.save(WITH_RELAY)
            assertEquals(emptyList<Duration>(), periodsOf(home))

            graph.profiles.save(WITHOUT_RELAY)
            assertEquals(listOf(Duration.ofMinutes(15)), periodsOf(home))
        }

    @Test
    fun `stops the polling when the user turns the notifications off`() =
        runTest {
            start(WITHOUT_RELAY)
            assertEquals(listOf(Duration.ofMinutes(15)), periodsOf(home))

            graph.store.updateState(home) { it.copy(choice = PushChoice.OFF) }

            assertEquals(emptyList<Duration>(), periodsOf(home))
        }

    @Test
    fun `stops only the polling of a profile that is gone`() =
        runTest {
            val office = WITHOUT_RELAY.copy(id = ProfileId("office"))
            start(WITHOUT_RELAY, office)

            graph.profiles.delete(home)

            assertEquals(emptyList<Duration>(), periodsOf(home))
            assertEquals(listOf(Duration.ofMinutes(15)), periodsOf(office.id))
        }

    /** The process can end between the delete of a profile and the end of its work. */
    @Test
    fun `stops the polling of a profile that went while the app did not run`() =
        runTest {
            start(WITHOUT_RELAY)
            process.cancel()
            graph.profiles.delete(home)
            assertEquals(listOf(Duration.ofMinutes(15)), periodsOf(home))

            start()

            assertEquals(emptyList<Duration>(), periodsOf(home))
        }

    @Test
    fun `registers the phone once a day`() =
        runTest {
            start(WITH_RELAY)
            assertEquals(emptySet<ProfileId>(), graph.transport.registered.keys)

            work.connect(work.named("registration").single())

            assertEquals(setOf(WITH_RELAY.id), graph.transport.registered.keys)
            assertEquals(Duration.ofDays(1), work.waitOf(work.named("registration").single()))
        }

    @Test
    fun `a start of the app does not begin the periods again`() =
        runTest {
            start(WITHOUT_RELAY, WITH_RELAY.copy(id = ProfileId("pushed")))
            work.connect(polling().single())
            work.connect(work.named("registration").single())
            graph.transport.registered.clear()
            process.cancel()

            start()
            work.connect(polling().single())
            work.connect(work.named("registration").single())

            assertEquals(1, graph.shown.size)
            assertEquals(emptySet<ProfileId>(), graph.transport.registered.keys)
        }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun start(vararg profiles: Profile) {
        profiles.forEach { graph.profiles.save(it) }
        process = Job()
        val scope = CoroutineScope(process + UnconfinedTestDispatcher())
        WorkSchedule(work.manager, graph.profiles, graph.store).start(scope)
    }

    private suspend fun polling(profile: ProfileId = home): List<WorkInfo> =
        work.named("polling-${profile.value}").filterNot { it.state.isFinished }

    private suspend fun periodsOf(profile: ProfileId) =
        polling(profile).map { Duration.ofMillis(checkNotNull(it.periodicityInfo).repeatIntervalMillis) }
}
