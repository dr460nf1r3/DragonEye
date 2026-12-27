package org.dr460nf1r3.dragoneye.push.fcm

import android.app.Application
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.FcmApp
import org.dr460nf1r3.dragoneye.core.notify.PushOffer
import org.dr460nf1r3.dragoneye.core.notify.PushProblem
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakePushEvents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class FcmTransportTest {
    private val home = ProfileId("home")
    private val work = ProfileId("work")
    private val application: Application = RuntimeEnvironment.getApplication()
    private val firebase = FakeFirebase()
    private val events = FakePushEvents()
    private val logger = FakeLogger()
    private val transport = transportWith(firebase)

    @Test
    fun `is available if the relay has a project and the phone has Google Play services`() =
        runTest {
            assertTrue(transport.isAvailable(offer(HOME_APP)))
            assertFalse(transport.isAvailable(offer(null)))

            firebase.isSupported = false
            assertFalse(transport.isAvailable(offer(HOME_APP)))
        }

    @Test
    fun `is not available with values that end the process inside the SDK`() =
        runTest {
            val broken =
                listOf(
                    HOME_APP.copy(apiKey = "short"),
                    HOME_APP.copy(applicationId = "android"),
                    HOME_APP.copy(projectId = ""),
                    HOME_APP.copy(senderId = " "),
                )

            assertEquals(emptyList<FcmApp>(), broken.filter { transport.isAvailable(offer(it)) })
        }

    @Test
    fun `starts Firebase and registers`() =
        runTest {
            transport.register(home, offer(HOME_APP))

            assertEquals(HOME_APP, firebase.app)
            assertEquals(listOf("register home-project"), firebase.calls)
            assertEquals(emptyList<Any>(), events.problems)
        }

    @Test
    fun `a failed registration is a problem of all profiles that use FCM`() =
        runTest {
            firebase.isReachable = false

            transport.register(home, offer(HOME_APP))

            assertEquals(listOf(Triple(null, PushWay.FCM, PushProblem.SERVICE_FAILED)), events.problems)
        }

    @Test
    fun `a second project is not available while a profile uses the first one`() =
        runTest {
            transport.register(home, offer(HOME_APP))

            assertFalse(transport.isAvailable(offer(OTHER_APP)))
            assertTrue(transport.isAvailable(offer(HOME_APP)))

            transport.unregister(home)
            assertTrue(transport.isAvailable(offer(OTHER_APP)))
        }

    @Test
    fun `a new key of the same project is available and replaces the old one`() =
        runTest {
            val renewed = HOME_APP.copy(apiKey = "A" + "y".repeat(38))
            transport.register(home, offer(HOME_APP))

            assertTrue(transport.isAvailable(offer(renewed)))
            transport.register(home, offer(renewed))

            assertEquals(renewed, firebase.app)
        }

    @Test
    fun `does not take the project of another profile away`() =
        runTest {
            transport.register(home, offer(HOME_APP))

            transport.register(work, offer(OTHER_APP))

            assertEquals(HOME_APP, firebase.app)
            assertEquals(listOf(Triple(work, PushWay.FCM, PushProblem.NOT_AVAILABLE)), events.problems)
        }

    @Test
    fun `only the last profile ends the registration`() =
        runTest {
            transport.register(home, offer(HOME_APP))
            transport.register(work, offer(HOME_APP))
            firebase.calls.clear()

            transport.unregister(home)
            assertEquals(emptyList<String>(), firebase.calls)

            transport.unregister(work)
            assertEquals(listOf("unregister home-project"), firebase.calls)
        }

    @Test
    fun `a profile that is not registered does not end the registration`() =
        runTest {
            transport.unregister(home)
            transport.register(home, offer(HOME_APP))
            transport.unregister(work)

            assertEquals(listOf("register home-project"), firebase.calls)
        }

    @Test
    fun `ends the registration of an earlier process`() =
        runTest {
            transport.register(home, offer(HOME_APP))
            val restarted = FakeFirebase()

            transportWith(restarted).unregister(home)

            assertEquals(listOf("unregister home-project"), restarted.calls)
        }

    @Test
    fun `a relay with another project can follow although Google was not reachable`() =
        runTest {
            transport.register(home, offer(HOME_APP))
            firebase.isReachable = false

            transport.unregister(home)

            assertTrue(transport.isAvailable(offer(OTHER_APP)))
            assertEquals(listOf("Firebase did not end the registration"), logger.lines)
        }

    private fun transportWith(firebase: FirebaseSdk) =
        FcmTransport(
            firebase = firebase,
            preferences = FcmPreferences(application),
            events = events,
            threads = FcmThreads(),
            logger = logger,
        )

    private fun offer(app: FcmApp?) = PushOffer(vapidKey = "key", fcm = app)
}
