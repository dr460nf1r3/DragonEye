package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Duration

class DeviceStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val fcm = PushEndpoint.Fcm("fid")

    @Test
    fun `a device has the endpoint that came last`() =
        store {
            save(PHONE, SUBSCRIPTION, NOW)
            save(TABLET, SUBSCRIPTION, NOW)
            save(PHONE, fcm, NOW)

            assertEquals(setOf(Device(PHONE, fcm), Device(TABLET, SUBSCRIPTION)), all().toSet())
            assertEquals(2, count())
        }

    @Test
    fun `removes one device`() =
        store {
            save(PHONE, SUBSCRIPTION, NOW)
            save(TABLET, SUBSCRIPTION, NOW)

            repeat(times = 2) { remove(PHONE) }

            assertEquals(listOf(TABLET), all().map(Device::id))
        }

    @Test
    fun `refuses a new device above the limit and keeps the others`() =
        runTest {
            DeviceStore(folder.root.toPath().resolve("relay.db"), limit = 1).use { devices ->
                assertEquals(listOf(true, false), listOf(PHONE, TABLET).map { devices.save(it, SUBSCRIPTION, NOW) })
                assertTrue("A known device can change its endpoint", devices.save(PHONE, fcm, NOW))
                assertEquals(listOf(Device(PHONE, fcm)), devices.all())

                devices.remove(PHONE)
                assertTrue(devices.save(TABLET, SUBSCRIPTION, NOW))
            }
        }

    @Test
    fun `forgets a device that does not register any more`() =
        store {
            save(PHONE, SUBSCRIPTION, NOW - Duration.ofDays(40))
            save(TABLET, SUBSCRIPTION, NOW - Duration.ofDays(40))
            save(TABLET, SUBSCRIPTION, NOW - Duration.ofDays(29))

            deleteBefore(NOW - Duration.ofDays(30))

            assertEquals(listOf(TABLET), all().map(Device::id))
        }

    /** The app can register a new endpoint while the relay waits for the answer about the old one. */
    @Test
    fun `an answer about an old endpoint does not remove the new one`() =
        store {
            save(PHONE, SUBSCRIPTION, NOW)
            val old = all().single()
            save(PHONE, fcm, NOW)

            assertTrue(old !in this)
            remove(old)

            assertEquals(listOf(Device(PHONE, fcm)), all())
        }

    /** The distributors know the phones by this key, so a new one at each start would end all registrations. */
    @Test
    fun `the key of the relay stays the same after a restart`() {
        val keys = mutableListOf<String>()

        repeat(times = 2) { store { keys += signingKey.publicKey } }
        assertEquals(keys[0], keys[1])

        val other = folder.newFolder()
        runTest { DeviceStore(other.toPath().resolve("relay.db")).use { keys += it.signingKey.publicKey } }
        assertNotEquals(keys[0], keys[2])
    }

    private fun store(test: suspend DeviceStore.() -> Unit) = devices(folder.root.toPath()) { it.test() }
}
