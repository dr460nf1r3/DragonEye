package org.dr460nf1r3.dragoneye.core.device.sealed

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.ChoiceStore
import org.dr460nf1r3.dragoneye.testing.fakes.contract.ChoiceStoreContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class EncryptedChoiceStoreTest : ChoiceStoreContract() {
    @get:Rule
    internal val phone = SealedFilesRule()
    override val store: ChoiceStore get() = EncryptedChoiceStore(phone.storage(), phone.logger)

    /** A value can be the name of a customer or of a host. */
    @Test
    fun `keeps the choice after a restart and shows it in no file`() =
        runTest {
            store.write(home, "node", choosing("secret-host"))
            phone.restart()

            assertEquals(choosing("secret-host"), store.read(home, "node"))
            assertEquals(emptyList<String>(), phone.content().filter { "secret-host" in it || "node" in it })
        }

    @Test
    fun `a full disk does not stop the dashboard`() =
        runTest {
            store.write(home, "node", choosing("a"))
            val changes =
                listOf(suspend { store.write(home, "node", choosing("b")) }, suspend { store.delete(home, "node") })

            changes.forEach { change ->
                File(phone.root, "sealed/choices.tmp").mkdir()
                change()
            }

            assertEquals(choosing("a"), store.read(home, "node"))
            assertEquals(2, phone.logger.lines.size)
        }

    @Test
    fun `a damaged file has no choice`() =
        runTest {
            store.write(home, "node", choosing("a"))
            phone.restart()
            File(phone.root, "sealed/choices").writeText("damaged")

            assertNull(store.read(home, "node"))
            assertTrue(phone.logger.lines.isNotEmpty())
        }
}
