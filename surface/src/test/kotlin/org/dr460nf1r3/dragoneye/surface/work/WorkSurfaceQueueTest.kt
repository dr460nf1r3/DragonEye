package org.dr460nf1r3.dragoneye.surface.work

import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import org.dr460nf1r3.dragoneye.core.surface.choose
import org.dr460nf1r3.dragoneye.surface.HOME
import org.dr460nf1r3.dragoneye.surface.SurfaceApplication
import org.dr460nf1r3.dragoneye.surface.alertOf
import org.dr460nf1r3.dragoneye.surface.application
import org.dr460nf1r3.dragoneye.surface.stored
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(application = SurfaceApplication::class)
class WorkSurfaceQueueTest {
    private val graph get() = application.graph
    private val queue by lazy { WorkSurfaceQueue(application) }
    private val driver get() = checkNotNull(WorkManagerTestInitHelper.getTestDriver(application))

    @Before
    fun openWork() {
        val inThisThread = Configuration.Builder().setExecutor(SynchronousExecutor()).build()
        WorkManagerTestInitHelper.initializeTestWorkManager(application, inThisThread)
    }

    @After
    fun closeWork() {
        WorkManagerTestInitHelper.closeWorkDatabase()
    }

    @Test
    fun `refreshes each 15 minutes while a surface needs it`() =
        runTest {
            queue.repeat(isNeeded = true)
            queue.repeat(isNeeded = true)
            val work = workOf(WorkSurfaceQueue.REPEATED).single()
            assertEquals(Duration.ofMinutes(15).toMillis(), work.periodicityInfo?.repeatIntervalMillis)

            queue.repeat(isNeeded = false)

            assertEquals(listOf(WorkInfo.State.CANCELLED), workOf(WorkSurfaceQueue.REPEATED).map { it.state })
        }

    @Test
    fun `the work stores the new counts`() =
        runTest {
            graph.surfaceStore().update { it.choose(1, WidgetChoice.Alerts(HOME.id)) }
            graph.server.alerts += alertOf("critical")
            queue.refreshNow()
            assertEquals(null, stored.alerts[HOME.id])

            driver.setAllConstraintsMet(workOf(WorkSurfaceQueue.SINGLE).single().id)

            assertEquals(1, stored.alerts[HOME.id]?.last?.run { value.total })
            assertEquals(listOf(WorkInfo.State.SUCCEEDED), workOf(WorkSurfaceQueue.SINGLE).map { it.state })
        }

    @Test
    fun `a server that does not answer gets three attempts`() =
        runTest {
            graph.surfaceStore().update { it.choose(1, WidgetChoice.Alerts(HOME.id)) }
            graph.server.error = StackError.Unreachable
            queue.refreshNow()
            val id = workOf(WorkSurfaceQueue.SINGLE).single().id

            val states =
                List(3) {
                    driver.setAllConstraintsMet(id)
                    workOf(WorkSurfaceQueue.SINGLE).single().state
                }

            assertEquals(listOf(WorkInfo.State.ENQUEUED, WorkInfo.State.ENQUEUED, WorkInfo.State.SUCCEEDED), states)
        }

    @Test
    fun `draws the widgets later without a network and only one time`() =
        runTest {
            queue.redrawAfter(Duration.ofMinutes(30))
            queue.redrawAfter(Duration.ofMinutes(30))
            val work = workOf(WorkSurfaceQueue.REDRAW).single()
            val redraws = graph.display().redraws

            driver.setInitialDelayMet(work.id)

            assertEquals(Duration.ofMinutes(30).toMillis(), work.initialDelayMillis)
            assertEquals(redraws + 1, graph.display().redraws)
        }

    private suspend fun workOf(name: String): List<WorkInfo> =
        WorkManager.getInstance(application).getWorkInfosForUniqueWorkFlow(name).first()
}
