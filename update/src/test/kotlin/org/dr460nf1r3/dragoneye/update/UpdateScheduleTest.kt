package org.dr460nf1r3.dragoneye.update

import android.Manifest
import android.app.NotificationManager
import androidx.work.Configuration
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.dr460nf1r3.dragoneye.core.update.CheckFailure
import org.dr460nf1r3.dragoneye.core.update.ReleaseAnswer
import org.dr460nf1r3.dragoneye.core.update.UpdateState
import org.dr460nf1r3.dragoneye.core.update.choose
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = UpdateApplication::class)
class UpdateScheduleTest {
    private val application = RuntimeEnvironment.getApplication() as UpdateApplication
    private val graph = application.graph
    private val notifications = application.getSystemService(NotificationManager::class.java)
    private var process = CoroutineScope(UnconfinedTestDispatcher())
    private val work get() =
        runBlocking { WorkManager.getInstance(application).getWorkInfosForUniqueWorkFlow("update-check").first() }

    @Before
    fun prepare() {
        val executor = SynchronousExecutor()
        val configuration =
            Configuration
                .Builder()
                .setExecutor(executor)
                .setTaskExecutor(executor)
                .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(application, configuration)
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    @After
    fun close() {
        process.cancel()
        WorkManagerTestInitHelper.closeWorkDatabase()
    }

    @Test
    fun `without the consent there is no work, no request and no channel`() {
        startProcess()

        assertEquals(emptyList<WorkInfo>(), work)
        assertEquals(0, graph.source.requests)
        assertEquals(emptyList<Any>(), notifications.notificationChannels)
        assertEquals(UpdateState(known = graph.installed.version), graph.settings.state.value)
    }

    @Test
    fun `the first check comes as soon as there is a network, and shows one notification`() {
        startProcess()
        choose(isOn = true)
        assertEquals(0, graph.source.requests)

        connect()

        assertEquals(1, graph.source.requests)
        assertEquals(1, shadowOf(notifications).size())
    }

    @Test
    fun `a second start keeps the one work and does not check again`() {
        startProcess()
        choose(isOn = true)
        connect()

        process.cancel()
        startProcess()
        connect()

        assertEquals(1, work.size)
        assertEquals(1, graph.source.requests)
    }

    @Test
    fun `a failed check waits for the next day and tells nothing`() {
        graph.source.answer = ReleaseAnswer.Failed(CheckFailure.LIMIT_REACHED)
        startProcess()
        choose(isOn = true)

        connect()

        assertEquals(WorkInfo.State.ENQUEUED to 0, work.single().let { it.state to it.runAttemptCount })
        assertEquals(0, shadowOf(notifications).size())
    }

    @Test
    fun `turning the check off removes the work, the result and the channel`() {
        startProcess()
        choose(isOn = true)
        connect()

        choose(isOn = false)

        assertEquals(listOf(WorkInfo.State.CANCELLED), work.map { it.state })
        assertNull(graph.settings.state.value.latest)
        assertEquals(emptyList<Any>(), notifications.notificationChannels)
        assertEquals(0, shadowOf(notifications).size())
    }

    @Test
    fun `the first start after the update removes the notification`() {
        graph.settings.state.value = UpdateState(known = graph.installed.version).choose(isOn = true)
        graph.display.announce(graph.installed.version)
        assertNotNull(shadowOf(notifications).allNotifications.singleOrNull())

        startProcess()

        assertEquals(0, shadowOf(notifications).size())
    }

    private fun startProcess() {
        process = CoroutineScope(UnconfinedTestDispatcher())
        UpdateSchedule(
            workManager = WorkManager.getInstance(application),
            settings = graph.settings,
            display = graph.display,
            installed = graph.installed,
        ).start(process)
    }

    private fun choose(isOn: Boolean) = runBlocking { graph.settings.update { it.choose(isOn) } }

    private fun connect() {
        checkNotNull(WorkManagerTestInitHelper.getTestDriver(application)).setAllConstraintsMet(work.single().id)
    }
}
