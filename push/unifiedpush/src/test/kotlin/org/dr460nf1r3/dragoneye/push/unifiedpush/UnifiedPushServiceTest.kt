package org.dr460nf1r3.dragoneye.push.unifiedpush

import android.content.Intent
import android.content.pm.PackageManager
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.PushProblem
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakePushEvents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.unifiedpush.android.connector.FailedReason
import org.unifiedpush.android.connector.data.PublicKeySet
import org.unifiedpush.android.connector.data.PushEndpoint
import org.unifiedpush.android.connector.data.PushMessage
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint.UnifiedPush as Subscription

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = PushApplication::class)
class UnifiedPushServiceTest {
    private val events = FakePushEvents()
    private val dispatcher = StandardTestDispatcher()
    private val logger = FakeLogger()
    private val service = Robolectric.setupService(UnifiedPushService::class.java)
    private val keys = PublicKeySet(pubKey = VAPID_KEY, auth = "A".repeat(22))

    @Before
    fun startApp() {
        val application = RuntimeEnvironment.getApplication() as PushApplication
        application.start(EventWork(application, events, dispatcher), logger)
    }

    @Test
    fun `the library finds the service and no other app can use it`() {
        val application = RuntimeEnvironment.getApplication()
        val event = Intent("org.unifiedpush.android.connector.PUSH_EVENT").setPackage(application.packageName)

        val found = application.packageManager.queryIntentServices(event, PackageManager.ResolveInfoFlags.of(0))

        val info = found.single().serviceInfo
        assertEquals(UnifiedPushService::class.java.name, info.name)
        assertFalse(info.exported)
    }

    @Test
    fun `a new endpoint has the address and both keys`() {
        service.onNewEndpoint(PushEndpoint(ADDRESS, keys, temporary = false), HOME.value)
        dispatcher.scheduler.runCurrent()

        assertEquals(
            listOf(HOME to Subscription(url = ADDRESS, publicKey = keys.pubKey, auth = keys.auth)),
            events.endpoints,
        )
        assertEquals(emptyList<Any>(), events.problems)
    }

    @Test
    fun `an endpoint that the relay cannot use is a problem of the push service`() {
        service.onNewEndpoint(PushEndpoint(ADDRESS, pubKeySet = null, temporary = false), HOME.value)
        service.onNewEndpoint(PushEndpoint("http://push.example.org/up", keys, temporary = false), WORK.value)
        dispatcher.scheduler.runCurrent()

        assertEquals(emptyList<Any>(), events.endpoints)
        assertEquals(listOf(HOME, WORK).map { it with PushProblem.SERVICE_FAILED }, events.problems)
    }

    @Test
    fun `only a message that the relay encrypted reaches the app`() {
        service.onMessage(PushMessage("forged".encodeToByteArray(), decrypted = false), HOME.value)
        service.onMessage(PushMessage("alert".encodeToByteArray(), decrypted = true), HOME.value)
        dispatcher.scheduler.runCurrent()

        assertEquals(listOf("alert"), events.messages)
        assertEquals(listOf("A push message was not encrypted for this phone"), logger.lines)
    }

    @Test
    fun `the user only learns to open the distributor if that helps`() {
        FailedReason.entries.forEach { service.onRegistrationFailed(it, it.name) }
        dispatcher.scheduler.runCurrent()

        assertEquals(
            mapOf(
                "INTERNAL_ERROR" to PushProblem.SERVICE_FAILED,
                "NETWORK" to PushProblem.SERVICE_FAILED,
                "ACTION_REQUIRED" to PushProblem.ACTION_REQUIRED,
                "VAPID_REQUIRED" to PushProblem.SERVICE_FAILED,
            ),
            events.problems.associate { (profile, _, problem) -> profile?.value to problem },
        )
    }

    @Test
    fun `a distributor that ends or loses its service is a problem of the profile`() {
        service.onUnregistered(HOME.value)
        service.onTempUnavailable(WORK.value)
        dispatcher.scheduler.runCurrent()

        assertEquals(
            listOf(HOME with PushProblem.UNREGISTERED, WORK with PushProblem.SERVICE_FAILED),
            events.problems,
        )
    }

    private infix fun ProfileId.with(problem: PushProblem) = Triple(this, PushWay.UNIFIED_PUSH, problem)

    private companion object {
        const val ADDRESS = "https://push.example.org/up"
    }
}
