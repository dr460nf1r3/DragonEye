package org.dr460nf1r3.dragoneye.relay

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistration
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

            assertEquals(setOf(Device(PHONE, SHARED.id, fcm), Device(TABLET, SHARED.id, SUBSCRIPTION)), all().toSet())
            assertEquals(2, countOf(SHARED))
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
    fun `refuses a new device above both limits and keeps the others`() =
        store(DeviceLimits(relay = 3, user = 1)) {
            val (anna, ben) = users()

            assertEquals(SaveResult.SAVED, save(anna, PHONE))
            assertEquals(SaveResult.USER_IS_FULL, save(anna, TABLET))
            assertEquals(
                "A known device can change its endpoint",
                SaveResult.SAVED,
                save(anna, PHONE, DeviceRegistration(fcm)),
            )
            assertEquals("Another user has an own limit", SaveResult.SAVED, save(ben, TABLET))

            assertEquals(SaveResult.SAVED, save(SHARED, DeviceId.random()))
            assertEquals(SaveResult.RELAY_IS_FULL, save(SHARED, DeviceId.random()))
            remove(ben, TABLET)
            assertEquals("Only the relay limits the shared token", SaveResult.SAVED, save(SHARED, TABLET))
        }

    @Test
    fun `the operator can set another limit for one user`() =
        store(DeviceLimits(relay = 9, user = 1)) {
            users()
            asOperator(folder.root.toPath()) { listOf("anna", "shared").forEach { limit(it, maxDevices = 2) } }
            val (anna, shared) = asOperator(folder.root.toPath()) { listOf(named("anna"), named("shared")) }

            listOf(anna, shared).forEach { user ->
                val results = List(3) { save(user, DeviceId.random()) }
                assertEquals(listOf(SaveResult.SAVED, SaveResult.SAVED, SaveResult.USER_IS_FULL), results)
            }
        }

    @Test
    fun `a device moves from the shared token to a user`() =
        store(DeviceLimits(relay = 1, user = 1)) {
            val (anna) = users()
            save(PHONE, SUBSCRIPTION, NOW)

            assertEquals(SaveResult.SAVED, save(anna, PHONE, DeviceRegistration(fcm)))

            assertEquals(listOf(Device(PHONE, anna.id, fcm)), all())
        }

    @Test
    fun `a device of another user does not move`() =
        store {
            val (anna, ben) = users()
            save(anna, PHONE)

            listOf(ben, SHARED).forEach { assertEquals(SaveResult.FOREIGN, save(it, PHONE, DeviceRegistration(fcm))) }
            listOf(ben, SHARED).forEach { remove(it, PHONE) }

            assertEquals(listOf(Device(PHONE, anna.id, SUBSCRIPTION)), all())
        }

    @Test
    fun `a removed user has no devices and gets no new one`() =
        store {
            val (anna, ben) = users()
            save(anna, PHONE)
            save(ben, TABLET)
            val device = all().single { it.user == anna.id }

            asOperator(folder.root.toPath()) { remove("anna") }

            assertFalse(device in this)
            assertEquals(listOf(TABLET), all().map(Device::id))
            assertEquals(SaveResult.NO_USER, save(anna, PHONE))
        }

    @Test
    fun `gives each device with its user and its matchers`() =
        store {
            val (anna) = users()
            save(anna, PHONE, DeviceRegistration(SUBSCRIPTION, ONLY_DB))
            save(TABLET, SUBSCRIPTION, NOW)

            val phone = Receiver(Device(PHONE, anna.id, SUBSCRIPTION), anna, ONLY_DB)
            assertEquals(listOf(phone), receivers(setOf(RelayUser.Login.TOKEN)))
            assertEquals(setOf(PHONE, TABLET), receivers(EACH_LOGIN).map { it.device.id }.toSet())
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

            assertEquals(listOf(Device(PHONE, SHARED.id, fcm)), all())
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

    private suspend fun users(): List<RelayUser> =
        asOperator(folder.root.toPath()) {
            listOf("anna", "ben").map { name ->
                newUser(name)
                named(name)
            }
        }

    private suspend fun UserStore.limit(
        name: String,
        maxDevices: Int,
    ) {
        changeLimits(name) { it.copy(maxDevices = maxDevices) }
    }

    private fun store(
        limits: DeviceLimits = DeviceLimits(),
        test: suspend DeviceStore.() -> Unit,
    ) = devices(folder.root.toPath(), limits) { it.test() }
}
