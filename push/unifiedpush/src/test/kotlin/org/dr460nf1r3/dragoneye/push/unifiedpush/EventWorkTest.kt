package org.dr460nf1r3.dragoneye.push.unifiedpush

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushEvents
import org.dr460nf1r3.dragoneye.core.notify.PushProblem
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.testing.fakes.FakePushEvents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.ShadowPowerManager

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class EventWorkTest {
    private val relay = CompletableDeferred<Unit>()
    private val recorded = FakePushEvents()
    private val events =
        object : PushEvents by recorded {
            override suspend fun onEndpoint(
                profile: ProfileId?,
                endpoint: PushEndpoint,
            ) {
                relay.await()
                recorded.onEndpoint(profile, endpoint)
            }
        }
    private val endpoint = PushEndpoint.UnifiedPush("https://push.example.org/up", publicKey = "", auth = "")

    @Test
    fun `an alert does not wait for a slow relay`() =
        runTest {
            val work = EventWork(RuntimeEnvironment.getApplication(), events, StandardTestDispatcher(testScheduler))

            work.registration { onEndpoint(HOME, endpoint) }
            work.message("alert")
            runCurrent()

            assertEquals(listOf("alert"), recorded.messages)
        }

    @Test
    fun `the end of a registration is reported after its endpoint`() =
        runTest {
            val work = EventWork(RuntimeEnvironment.getApplication(), events, StandardTestDispatcher(testScheduler))

            work.registration { onEndpoint(HOME, endpoint) }
            work.registration { onProblem(HOME, PushWay.UNIFIED_PUSH, PushProblem.UNREGISTERED) }
            runCurrent()
            assertEquals(emptyList<Any>(), recorded.problems)
            relay.complete(Unit)
            runCurrent()

            assertEquals(1, recorded.endpoints.size)
            assertEquals(1, recorded.problems.size)
        }

    @Test
    fun `the phone stays awake until the work is done`() =
        runTest {
            val work = EventWork(RuntimeEnvironment.getApplication(), events, StandardTestDispatcher(testScheduler))

            work.registration { onEndpoint(HOME, endpoint) }
            runCurrent()
            val lock = checkNotNull(ShadowPowerManager.getLatestWakeLock())
            assertTrue(lock.isHeld)
            relay.complete(Unit)
            runCurrent()

            assertFalse(lock.isHeld)
        }
}
