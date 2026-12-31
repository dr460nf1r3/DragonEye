package org.dr460nf1r3.dragoneye.push.unifiedpush

import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.os.Looper
import com.google.crypto.tink.HybridEncrypt
import com.google.crypto.tink.apps.fixed_webpush.WebPushHybridEncrypt
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import org.dr460nf1r3.dragoneye.core.notify.PushDistributor
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakePushEvents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.unifiedpush.android.connector.keys.DefaultKeyManager
import java.util.Base64

private const val ACTIONS = "org.unifiedpush.android"
private const val ADDRESS = "https://push.example.org/up"

/** Runs the real library, with a test in the place of the distributor. It has one database for the whole process. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = PushApplication::class)
class UnifiedPushConnectorTest {
    @get:Rule
    internal val keyStore = FakeAndroidKeyStore()
    private val application = RuntimeEnvironment.getApplication() as PushApplication
    private val events = FakePushEvents()
    private val connector = UnifiedPushConnector(application)
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun startApp() {
        application.start(EventWork(application, events, dispatcher), FakeLogger())
        val service = Robolectric.setupService(UnifiedPushService::class.java)
        val name = ComponentName(application, UnifiedPushService::class.java)
        shadowOf(application).setComponentNameAndServiceForBindService(name, service.onBind(null))
        install(NTFY)
        install(SUNUP)
    }

    @Test
    fun `a message of the relay gets through the library to the app`() {
        runBlocking {
            assertEquals(listOf(NTFY, SUNUP), connector.installed())
            assertNull(connector.saved())
            connector.save(NTFY.packageName)

            assertFalse(connector.register(instance = "home", vapidKey = "not a key"))
            assertTrue(connector.register(instance = "home", vapidKey = VAPID_KEY))
            val request = lastRequest("REGISTER")
            assertEquals(VAPID_KEY, request.getStringExtra("vapid"))
            val token = request.getStringExtra("token")

            answer("NEW_ENDPOINT", token) { putExtra("endpoint", ADDRESS) }
            awaitBroadcast { events.endpoints.isNotEmpty() }
            val (profile, endpoint) = events.endpoints.single()
            assertEquals(HOME, profile)
            assertTrue(endpoint.isValid)

            answer("MESSAGE", token) { putExtra("bytesMessage", encrypt("alert", endpoint)) }
            awaitBroadcast { events.messages.isNotEmpty() }
            assertEquals(listOf("alert"), events.messages)

            connector.unregister("home")
            assertEquals(token, lastRequest("UNREGISTER").getStringExtra("token"))
            assertNull(connector.saved())
        }
    }

    @Test
    fun `a phone without a working keystore does not end the app`() {
        keyStore.remove()

        assertFalse(runBlocking { connector.register(instance = "home", vapidKey = VAPID_KEY) })
    }

    /** The library makes a key only for a profile without one, so it would refuse each message of the profile. */
    @Test
    fun `each profile gets a new key when the phone lost the old one`() {
        runBlocking {
            val profiles = listOf("home", "work")
            connector.save(NTFY.packageName)
            profiles.forEach { assertTrue(connector.register(instance = it, vapidKey = VAPID_KEY)) }
            val old = profiles.map(::publicKeyOf)

            keyStore.replaceKey()
            profiles.forEach { assertTrue(connector.register(instance = it, vapidKey = VAPID_KEY)) }

            val new = profiles.map(::publicKeyOf)
            assertFalse("$new", new.any { it == null || it in old })
            profiles.forEach { assertTrue(connector.register(instance = it, vapidKey = VAPID_KEY)) }
            assertEquals("a key that works stays", new, profiles.map(::publicKeyOf))
            profiles.forEach { connector.unregister(it) }
        }
    }

    private fun publicKeyOf(instance: String) = DefaultKeyManager(application).getPublicKeySet(instance)?.pubKey

    private fun install(distributor: PushDistributor) {
        val packages = shadowOf(application.packageManager)
        val app = ApplicationInfo()
        app.packageName = distributor.packageName
        app.nonLocalizedLabel = distributor.name
        val receiver = ActivityInfo()
        receiver.packageName = distributor.packageName
        receiver.name = "${distributor.packageName}.Receiver"
        receiver.exported = true
        receiver.applicationInfo = app
        val info = PackageInfo()
        info.packageName = distributor.packageName
        info.applicationInfo = app
        packages.installPackage(info)
        packages.addOrUpdateReceiver(receiver)
        val name = ComponentName(distributor.packageName, receiver.name)
        packages.addIntentFilterForReceiver(name, IntentFilter("$ACTIONS.distributor.REGISTER"))
    }

    private fun lastRequest(action: String): Intent =
        shadowOf(application).broadcastIntents.last {
            it.action == "$ACTIONS.distributor.$action" && it.`package` == NTFY.packageName
        }

    private fun answer(
        action: String,
        token: String?,
        fill: Intent.() -> Unit,
    ) {
        val intent = Intent("$ACTIONS.connector.$action").setPackage(application.packageName)
        application.sendBroadcast(intent.putExtra("token", token).apply(fill))
    }

    private fun awaitBroadcast(isDone: () -> Boolean) {
        val end = System.nanoTime() + 10_000_000_000
        while (!isDone() && System.nanoTime() < end) {
            dispatcher.scheduler.runCurrent()
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10)
        }
    }

    private fun encrypt(
        text: String,
        endpoint: PushEndpoint,
    ): ByteArray {
        val keys = endpoint as PushEndpoint.UnifiedPush
        val decoder = Base64.getUrlDecoder()
        val relay: HybridEncrypt =
            WebPushHybridEncrypt
                .Builder()
                .withAuthSecret(decoder.decode(keys.auth))
                .withRecipientPublicKey(decoder.decode(keys.publicKey))
                .build()
        return relay.encrypt(text.encodeToByteArray(), null)
    }
}
