package org.dr460nf1r3.dragoneye.offline

import androidx.work.Configuration
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.kept.ProfileOffline
import org.dr460nf1r3.dragoneye.core.kept.RefreshInterval
import org.dr460nf1r3.dragoneye.core.kept.RefreshRun
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.Duration

private val HOURLY = ProfileOffline(interval = RefreshInterval.HOUR, hasStars = true)

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = OfflineApplication::class)
class OfflineScheduleTest {
    private val application by lazy { RuntimeEnvironment.getApplication() as OfflineApplication }
    private val bench get() = application.bench
    private val workManager get() = WorkManager.getInstance(application)
    private val process = CoroutineScope(UnconfinedTestDispatcher())

    @Before
    fun start() {
        val inThisThread = Configuration.Builder().setExecutor(SynchronousExecutor()).build()
        WorkManagerTestInitHelper.initializeTestWorkManager(application, inThisThread)
        follow()
    }

    @After
    fun end() {
        process.cancel()
        WorkManagerTestInitHelper.closeWorkDatabase()
    }

    @Test
    fun `nothing runs until the user turns it on`() =
        runTest {
            bench.store.updateState(HOME.id) { it.copy(hasStars = true) }

            assertEquals(emptyList<WorkInfo>(), works())
        }

    @Test
    fun `each interval and both conditions reach Android`() =
        runTest {
            val periods =
                RefreshInterval.entries.map { interval ->
                    bench.store.updateState(HOME.id) { HOURLY.copy(interval = interval) }
                    Duration.ofMillis(works().single().periodicityInfo?.repeatIntervalMillis ?: 0).toMinutes()
                }
            assertEquals(listOf(15L, 30L, 60L, 120L, 360L, 720L, 1440L), periods)
            assertEquals(NetworkType.UNMETERED to true, conditions())

            bench.store.updateState(HOME.id) { HOURLY.copy(isUnmeteredOnly = false, isChargingOnly = false) }
            assertEquals(NetworkType.CONNECTED to false, conditions())
        }

    @Test
    fun `the work ends with each of its reasons`() =
        runTest {
            val ends =
                listOf<suspend OfflineBench.() -> Unit>(
                    { store.updateState(HOME.id) { it.copy(interval = null) } },
                    { store.updateState(HOME.id) { it.copy(hasStars = false) } },
                    { store.setEnabled(false) },
                    { sessions.setState(HOME.id, SessionState.SignedOut) },
                    { profiles.delete(HOME.id) },
                )
            ends.forEachIndexed { index, end ->
                bench.profiles.save(HOME)
                bench.store.setEnabled(true)
                bench.sessions.setState(HOME.id, DRAGON)
                bench.store.updateState(HOME.id) { HOURLY }
                assertEquals("$index", 1, works().size)

                bench.end()
                assertEquals("$index", emptyList<WorkInfo>(), works())
            }
        }

    @Test
    fun `each profile has its own work, and one end leaves the other`() =
        runTest {
            bench.sessions.setState(WORK.id, DRAGON)
            listOf(HOME, WORK).forEach { profile -> bench.store.updateState(profile.id) { HOURLY } }
            val work = works(WORK.id)
            bench.sessions.setState(HOME.id, SessionState.SignedOut)

            assertEquals(emptyList<WorkInfo>(), works())
            assertEquals(work.map { it.id }, works(WORK.id).map { it.id })
        }

    /** A result of a run or a start of the app must not begin the period again. */
    @Test
    fun `a run refreshes the profile and leaves its period`() =
        runTest {
            bench.catalog.summaries += summary("node")
            bench.store.updateState(HOME.id) { HOURLY }
            val before = works().single()
            val driver = checkNotNull(WorkManagerTestInitHelper.getTestDriver(application))
            driver.setAllConstraintsMet(before.id)

            assertEquals(listOf("node"), bench.asked)
            val state = bench.store.state(HOME.id).first()
            assertEquals(RefreshRun.End.COMPLETE, state.lastRun?.end)

            val next = works().single()
            follow()
            assertEquals(before.id, next.id)
            assertEquals(next.nextScheduleTimeMillis, works().single().nextScheduleTimeMillis)
        }

    private fun follow() {
        val schedule =
            OfflineSchedule(
                context = application,
                profiles = bench.profiles,
                sessions = bench.sessions,
                store = bench.store,
            )
        process.launch { schedule.follow() }
    }

    private suspend fun conditions() = works().single().constraints.run { requiredNetworkType to requiresCharging() }

    private suspend fun works(profile: ProfileId = HOME.id): List<WorkInfo> =
        workManager
            .getWorkInfosForUniqueWorkFlow(OfflineSchedule.nameOf(profile))
            .first()
            .filterNot { it.state.isFinished }
}
