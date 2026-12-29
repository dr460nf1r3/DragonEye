package org.dr460nf1r3.dragoneye.core.notify

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.model.NetworkState
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceRegistry
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakeNotificationStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakePushTransport
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRefreshQueue
import org.dr460nf1r3.dragoneye.testing.fakes.FakeRelayAccountSource
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_ACCOUNT
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

private val FCM_APP = FcmApp(projectId = "p", applicationId = "a", apiKey = "k", senderId = "s")

class PushRegistrarTest {
    private val home = SAMPLE_PROFILE.copy(relayUrl = "https://relay.example.org")
    private val work = home.copy(id = ProfileId("work"))
    private val profiles = FakeProfileStore(home, work)
    private val store = FakeNotificationStore()
    private val registry = FakeDeviceRegistry(PushOffer("key", FCM_APP))
    private val accounts = FakeRelayAccountSource()
    private val fcm = FakePushTransport(PushWay.FCM)
    private val unifiedPush = FakePushTransport(PushWay.UNIFIED_PUSH)
    private val queue = FakeRefreshQueue()
    private val logger = FakeLogger()
    private val registrar =
        PushRegistrar(
            profiles = profiles,
            store = store,
            registry = registry,
            accounts = accounts,
            transports = setOf(unifiedPush, fcm),
        )
    private val inbox =
        PushInbox(
            profiles = profiles,
            store = store,
            registry = registry,
            queue = queue,
            clock = CLOCK,
            logger = logger,
        )
    private val endpoint = PushEndpoint.UnifiedPush(url = "https://push.example.org/up1", publicKey = "", auth = "")

    @Test
    fun `an endpoint of FCM belongs to each profile that uses FCM`() =
        runTest {
            choose(PushChoice.UNIFIED_PUSH, work.id)

            registrar.sync()
            inbox.onEndpoint(profile = null, PushEndpoint.Fcm("fid"))

            assertEquals(setOf(home.id), fcm.registered.keys)
            assertEquals(setOf(work.id), unifiedPush.registered.keys)
            assertEquals(mapOf(state().device to PushEndpoint.Fcm("fid")), registry.devices)
            assertEquals(NOW, state().registeredAt)
            assertNull(state(work.id).registeredAt)
        }

    @Test
    fun `an endpoint of UnifiedPush belongs to one profile`() =
        runTest {
            fcm.isAvailable = false

            registrar.sync()
            inbox.onEndpoint(work.id, endpoint)

            assertEquals(mapOf(state(work.id).device to endpoint), registry.devices)
        }

    @Test
    fun `chooses FCM only when the relay offers it`() =
        runTest {
            registry.offer = PushOffer("key")

            registrar.sync()
            assertEquals(PushWay.UNIFIED_PUSH, state().way)

            choose(PushChoice.FCM, home.id)
            registrar.sync()
            assertEquals(PushProblem.NOT_AVAILABLE, state().problem)
            assertEquals(setOf(work.id), unifiedPush.registered.keys)
        }

    @Test
    fun `a second sync keeps the device`() =
        runTest {
            registrar.sync()
            val device = state().device

            registrar.sync()

            assertEquals(device, state().device)
            assertNotEquals("A relay could connect two profiles", device, state(work.id).device)
        }

    /** The old relay can still send to the phone, and its messages then have an ID that nobody has. */
    @Test
    fun `another relay gets another device`() =
        runTest {
            registrar.sync()
            val old = checkNotNull(state().device)

            profiles.save(home.copy(relayUrl = "https://other.example.org"))
            registrar.sync()
            inbox.onMessage(PushMessage(old, firing = emptyList(), resolved = emptyList()).toJson())

            assertNotEquals(old, state().device)
            assertEquals(0, queue.refreshes.size)
        }

    @Test
    fun `another way ends the one before`() =
        runTest {
            registrar.sync()
            choose(PushChoice.UNIFIED_PUSH, home.id)
            registrar.sync()

            assertEquals(setOf(work.id), fcm.registered.keys)
            assertEquals(setOf(home.id), unifiedPush.registered.keys)
        }

    @Test
    fun `off and a profile without a relay remove the device`() =
        runTest {
            registrar.sync()
            inbox.onEndpoint(profile = null, PushEndpoint.Fcm("fid"))
            assertEquals(2, registry.devices.size)

            choose(PushChoice.OFF, home.id)
            profiles.save(work.copy(relayUrl = null))
            registrar.sync()

            assertEquals(emptySet<ProfileId>(), fcm.registered.keys)
            assertEquals(1, registry.devices.size)
            listOf(home.id, work.id).forEach { assertNull(state(it).device) }
        }

    @Test
    fun `a profile that the user removes leaves the relay`() =
        runTest {
            registrar.sync()
            inbox.onEndpoint(profile = null, PushEndpoint.Fcm("fid"))

            registrar.leave(home)

            assertEquals(setOf(state(work.id).device), registry.devices.keys)
            assertEquals(setOf(work.id), fcm.registered.keys)
            assertNull(state().device)
        }

    @Test
    fun `keeps the reason when the relay does not answer`() =
        runTest {
            registry.error = StackError.Forbidden("No token")
            registrar.sync()
            assertEquals(PushProblem.RELAY_REFUSED, state().problem)

            registry.error = null
            registrar.sync()
            val outages = listOf(StackError.Unreachable, StackError.NoNetwork(NetworkState.NONE), StackError.AnswerLost)
            outages.forEach { error ->
                registry.error = error
                inbox.onEndpoint(profile = null, PushEndpoint.Fcm("fid"))
                assertEquals(PushProblem.RELAY_UNREACHABLE, state().problem)
            }

            registry.error = null
            inbox.onEndpoint(profile = null, PushEndpoint.Fcm("fid"))
            assertNull(state().problem)
        }

    @Test
    fun `an unreachable relay does not end a registration that works`() =
        runTest {
            registrar.sync()
            inbox.onEndpoint(profile = null, PushEndpoint.Fcm("fid"))
            registry.error = StackError.Unreachable

            registrar.sync()

            assertEquals(NOW, state().registeredAt)
            assertEquals(setOf(home.id, work.id), fcm.registered.keys)
        }

    @Test
    fun `a problem of the push service reaches only its profiles`() =
        runTest {
            choose(PushChoice.UNIFIED_PUSH, work.id)
            registrar.sync()

            inbox.onProblem(profile = null, PushWay.FCM, PushProblem.SERVICE_FAILED)
            inbox.onProblem(work.id, PushWay.UNIFIED_PUSH, PushProblem.UNREGISTERED)

            assertEquals(PushProblem.SERVICE_FAILED, state().problem)
            assertEquals(PushProblem.UNREGISTERED, state(work.id).problem)
        }

    @Test
    fun `a message goes to the profile of its device`() =
        runTest {
            registrar.sync()
            val message =
                PushMessage(
                    device = checkNotNull(state(work.id).device),
                    firing = listOf(Fingerprint("a")),
                    resolved = emptyList(),
                )

            inbox.onMessage(message.toJson())
            inbox.onMessage("not a message")

            assertEquals(listOf(work.id to RefreshScope.Alerts(message.firing.toSet())), queue.refreshes)
            assertEquals("The push service can be wrong or hostile", 1, logger.lines.size)
        }

    @Test
    fun `a message that cannot name all alerts reads all of them`() =
        runTest {
            registrar.sync()
            val device = checkNotNull(state().device)

            inbox.onMessage(
                PushMessage(
                    device = device,
                    firing = listOf(Fingerprint("a")),
                    resolved = emptyList(),
                    isComplete = false,
                ).toJson(),
            )

            assertEquals(listOf(home.id to RefreshScope.Everything(isAnnounced = true)), queue.refreshes)
        }

    /** The old device stays in the state, so two relays would find out that they have the same phone. */
    @Test
    fun `another relay does not get the old device when the disk is full`() =
        runTest {
            registrar.sync()
            val old = state().device
            fcm.registered.clear()
            profiles.save(home.copy(relayUrl = "https://other.example.org"))

            store.error = StackError.StorageFailed
            registrar.sync()
            assertEquals(emptySet<ProfileId>(), fcm.registered.keys)

            store.error = null
            registrar.sync()
            assertNotEquals(old, state().device)
            assertEquals(setOf(home.id, work.id), fcm.registered.keys)
        }

    /** FCM drops all messages of a phone that was off for a long time, and does not say of which relay they were. */
    @Test
    fun `lost messages read all alerts of the way`() =
        runTest {
            choose(PushChoice.UNIFIED_PUSH, work.id)
            registrar.sync()

            inbox.onMessagesLost(PushWay.FCM)

            assertEquals(listOf(home.id to RefreshScope.Everything()), queue.refreshes)
        }

    /** A phone that changes its user can still have the ID of the old one, if the relay was down at that time. */
    @Test
    fun `an answer 409 makes a new device ID`() =
        runTest {
            registrar.sync()
            val old = checkNotNull(state().device)
            registry.foreign += old

            inbox.onEndpoint(profile = null, PushEndpoint.Fcm("fid"))

            assertNotEquals(old, state().device)
            assertEquals(setOf(state().device, state(work.id).device), registry.devices.keys)
            assertEquals(NOW, state().registeredAt)
            assertNull(state().problem)
        }

    @Test
    fun `the relay gets the matchers of the profile with the endpoint`() =
        runTest {
            val matchers = listOf(LabelMatcher(name = "team", value = "db"))
            store.updateState(home.id) { it.copy(matchers = matchers) }

            registrar.sync()
            inbox.onEndpoint(profile = null, PushEndpoint.Fcm("fid"))

            assertEquals(matchers, registry.registrations.getValue(checkNotNull(state().device)).matchers)
            assertEquals(emptyList<LabelMatcher>(), registry.registrations[state(work.id).device]?.matchers)
        }

    /** The answer 403 comes for a wrong token and for too many devices, and only the first one needs a new token. */
    @Test
    fun `too many devices is not a wrong token`() =
        runTest {
            registrar.sync()
            registry.refusal = StackError.Forbidden("This user has too many devices")
            inbox.onEndpoint(profile = null, PushEndpoint.Fcm("fid"))
            assertEquals(PushProblem.TOO_MANY_DEVICES, state().problem)
            assertEquals("This user has too many devices", state().refusal)

            registry.error = StackError.Forbidden("This is not the token of the relay")
            inbox.onEndpoint(profile = null, PushEndpoint.Fcm("fid"))
            assertEquals(PushProblem.RELAY_REFUSED, state().problem)

            registry.error = null
            registry.refusal = null
            inbox.onEndpoint(profile = null, PushEndpoint.Fcm("fid"))
            assertEquals(null to null, state().problem to state().refusal)
        }

    @Test
    fun `a relay with too much work gets another request later`() =
        runTest {
            listOf(429, 503).forEach { status ->
                registry.error = StackError.Server(status, message = null)
                registrar.sync()
                assertEquals(PushProblem.RELAY_BUSY, state().problem)
            }
            registry.error = StackError.Server(status = 400, message = "The relay cannot send to this endpoint")
            registrar.sync()
            assertEquals(PushProblem.RELAY_REFUSED, state().problem)
        }

    @Test
    fun `keeps the account of the relay until the profile leaves it`() =
        runTest {
            registrar.sync()
            assertEquals(SAMPLE_ACCOUNT, state().account)

            accounts.answer = { Outcome.Failure(StackError.Unreachable) }
            registrar.sync()
            assertEquals("The limits of the operator must not disappear", SAMPLE_ACCOUNT, state().account)

            accounts.answer = { Outcome.Failure(StackError.NotFound) }
            registrar.sync()
            assertNull("An older relay has no users", state().account)

            accounts.answer = { Outcome.Success(SAMPLE_ACCOUNT) }
            registrar.sync()
            registrar.leave(home)
            assertNull(state().account)
        }

    private suspend fun choose(
        choice: PushChoice,
        profile: ProfileId,
    ) = store.updateState(profile) { it.copy(choice = choice) }

    private suspend fun state(profile: ProfileId = home.id) = store.state(profile).first()
}
