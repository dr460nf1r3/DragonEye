package org.dr460nf1r3.dragoneye.push.work

import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestDriver
import androidx.work.testing.WorkManagerTestInitHelper
import kotlinx.coroutines.flow.first
import org.junit.rules.ExternalResource
import org.robolectric.RuntimeEnvironment
import java.time.Duration
import java.time.Instant

/** A WorkManager that runs work in the thread of the test, as soon as the test says that there is a network. */
class WorkRule : ExternalResource() {
    val application: WorkApplication by lazy { RuntimeEnvironment.getApplication() as WorkApplication }
    val graph get() = application.graph
    val manager: WorkManager get() = WorkManager.getInstance(application)
    private val driver: TestDriver get() = checkNotNull(WorkManagerTestInitHelper.getTestDriver(application))
    private val now: Instant get() = graph.clock.instant()

    override fun before() {
        val configuration =
            Configuration
                .Builder()
                .setExecutor(SynchronousExecutor())
                .setClock { now.toEpochMilli() }
                .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(application, configuration)
    }

    override fun after() {
        WorkManagerTestInitHelper.closeWorkDatabase()
    }

    suspend fun named(name: String): List<WorkInfo> = manager.getWorkInfosForUniqueWorkFlow(name).first()

    /** Also ends the wait after a failure. */
    fun connect(work: WorkInfo) {
        driver.setAllConstraintsMet(work.id)
    }

    fun passPeriod(work: WorkInfo) {
        driver.setPeriodDelayMet(work.id)
    }

    fun passDelay(work: WorkInfo) {
        driver.setInitialDelayMet(work.id)
    }

    fun waitOf(work: WorkInfo): Duration = Duration.between(now, Instant.ofEpochMilli(work.nextScheduleTimeMillis))
}
