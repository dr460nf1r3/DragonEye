package org.dr460nf1r3.dragoneye.push.unifiedpush

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.notify.PushOffer
import org.dr460nf1r3.dragoneye.core.notify.PushProblem
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import org.dr460nf1r3.dragoneye.testing.fakes.FakePushEvents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UnifiedPushTransportTest {
    private val connector = FakeConnector(NTFY, SUNUP)
    private val distributors = UnifiedPushDistributors(connector)
    private val events = FakePushEvents()
    private val transport = UnifiedPushTransport(connector, distributors, events)
    private val offer = PushOffer(VAPID_KEY)

    @Test
    fun `it is available as soon as the user chose a distributor`() =
        runTest {
            connector.installed -= SUNUP
            assertFalse(transport.isAvailable(offer))
            distributors.choose(NTFY)

            assertTrue(transport.isAvailable(offer))
        }

    @Test
    fun `each profile has its own registration with the key of its relay`() =
        runTest {
            transport.register(HOME, offer)
            transport.register(WORK, PushOffer("another key"))
            transport.unregister(HOME)

            assertEquals(mapOf("work" to "another key"), connector.registered)
            assertEquals(emptyList<Any>(), events.problems)
        }

    @Test
    fun `a registration that is not possible is a problem of the profile`() =
        runTest {
            connector.isRegistrationPossible = false

            transport.register(HOME, offer)

            assertEquals(listOf(Triple(HOME, PushWay.UNIFIED_PUSH, PushProblem.SERVICE_FAILED)), events.problems)
        }

    @Test
    fun `the choice of the user stays after the last profile leaves`() =
        runTest {
            distributors.choose(SUNUP)
            transport.register(HOME, offer)

            transport.unregister(HOME)

            assertEquals(SUNUP, distributors.current())
        }
}
