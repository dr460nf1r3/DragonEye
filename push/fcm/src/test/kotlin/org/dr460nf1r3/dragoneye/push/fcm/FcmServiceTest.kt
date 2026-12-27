package org.dr460nf1r3.dragoneye.push.fcm

import android.app.Application
import android.content.Intent
import dagger.hilt.internal.GeneratedComponent
import dagger.hilt.internal.GeneratedComponentManager
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushEvents
import org.dr460nf1r3.dragoneye.core.notify.PushProblem
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakePushEvents
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val RECEIVE = "com.google.android.c2dm.intent.RECEIVE"
private const val NEW_TOKEN = "com.google.firebase.messaging.NEW_TOKEN"
private const val REGISTERED = "com.google.firebase.messaging.FCM_REGISTERED"

/** Gives the intents of Google Play services to the service, so the code of the SDK between them runs too. */
@RunWith(RobolectricTestRunner::class)
@Config(application = FcmServiceTest.InjectedApplication::class)
class FcmServiceTest {
    private val application = RuntimeEnvironment.getApplication() as InjectedApplication
    private val preferences = FcmPreferences(application)
    private val firebase = FakeFirebase()
    private val events = FakePushEvents()
    private val logger = FakeLogger()

    @Test
    fun `gives the text of the relay to the app before the callback ends`() {
        receive(Intent(RECEIVE).putExtra("from", "1000").putExtra("message", "the text"))

        assertEquals(listOf("the text"), events.messages)
    }

    @Test
    fun `a message without the text of a relay has no effect and its content is not in the log`() {
        receive(Intent(RECEIVE).putExtra("other", "private"))

        assertEquals(emptyList<String>(), events.messages)
        assertEquals(listOf("A message of FCM has no text of a relay"), logger.lines)
    }

    @Test
    fun `tells the app that Google dropped messages`() {
        receive(Intent(RECEIVE).putExtra("message_type", "deleted_messages"))

        assertEquals(listOf(null), events.messages)
    }

    @Test
    fun `gives the installation ID for all profiles`() {
        receive(Intent(REGISTERED).putExtra("token", "cLd0-installation_1"))

        val endpoint = PushEndpoint.Fcm("cLd0-installation_1")
        assertEquals(listOf<Pair<ProfileId?, PushEndpoint>>(null to endpoint), events.endpoints)
    }

    @Test
    fun `an old registration token is a problem and not an endpoint`() {
        receive(Intent(NEW_TOKEN).putExtra("token", "installation:APA91b"))

        assertEquals(emptyList<Any>(), events.endpoints)
        assertEquals(listOf(Triple(null, PushWay.FCM, PushProblem.SERVICE_FAILED)), events.problems)
    }

    @Test
    fun `starts Firebase with the project of the last registration`() {
        preferences.registration = FcmRegistration(HOME_APP, setOf(ProfileId("home")))

        receive(Intent(RECEIVE).putExtra("message", "the text"))

        assertEquals(HOME_APP, firebase.app)
    }

    @Test
    fun `releases the service if the relay does not answer and does not stop the work`() {
        val answer = CompletableDeferred<Unit>()
        val end = CompletableDeferred<Unit>()
        val slow =
            object : PushEvents by events {
                override suspend fun onMessage(text: String) {
                    answer.await()
                    events.onMessage(text)
                    end.complete(Unit)
                }
            }

        receive(Intent(RECEIVE).putExtra("message", "the text"), slow, FcmThreads(limit = 50.milliseconds))
        assertEquals(listOf("The work for a message of FCM is slow"), logger.lines)

        answer.complete(Unit)
        runBlocking { withTimeout(10.seconds) { end.await() } }
        assertEquals(listOf("the text"), events.messages)
    }

    /** An exception on the thread of the SDK ends the process, and its text can have the endpoint. */
    @Test
    fun `work that fails does not end the process and its reason is not in the log`() {
        val broken =
            object : PushEvents by events {
                override suspend fun onMessage(text: String): Unit = throw IOException("private")
            }

        receive(Intent(RECEIVE).putExtra("message", "the text"), broken)

        assertEquals(listOf("The work for a message of FCM failed"), logger.lines)
    }

    private fun receive(
        intent: Intent,
        events: PushEvents = this.events,
        threads: FcmThreads = FcmThreads(),
    ) {
        application.inbox =
            FcmInbox(
                firebase = firebase,
                preferences = preferences,
                events = events,
                threads = threads,
                logger = logger,
            )
        Robolectric
            .buildService(FcmService::class.java)
            .create()
            .get()
            .handleIntent(intent)
    }

    /** Takes the place of the application with Hilt, which only the module `app` has. */
    internal class InjectedApplication :
        Application(),
        GeneratedComponentManager<Any> {
        lateinit var inbox: FcmInbox

        override fun generatedComponent(): Any =
            object : GeneratedComponent, FcmService.Objects {
                override fun inbox() = inbox
            }
    }
}
