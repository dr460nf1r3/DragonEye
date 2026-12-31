package org.dr460nf1r3.dragoneye.core.device.sealed

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.RecentDashboardStore
import org.dr460nf1r3.dragoneye.testing.fakes.contract.RecentDashboardStoreContract
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class EncryptedRecentStoreTest : RecentDashboardStoreContract() {
    @get:Rule
    internal val phone = SealedFilesRule()
    override val store: RecentDashboardStore get() = EncryptedRecentStore(phone.storage(), phone.logger, owners)

    /** The UID of a provisioned dashboard is a readable name. */
    @Test
    fun `the list is there after a restart, and no file shows it`() =
        runTest {
            open("secret-customer")
            phone.restart()

            assertEquals(listOf("secret-customer"), uids())
            assertEquals(emptyList<String>(), phone.content().filter { "secret-customer" in it })
        }

    /** The dashboard itself must open nevertheless. */
    @Test
    fun `a full storage keeps the old list, and the log does not name the dashboard`() =
        runTest {
            open("node")
            File(phone.root, "sealed/recent.tmp").mkdir()

            open("secret-customer")

            assertEquals(listOf("node"), uids())
            assertEquals(1, phone.logger.lines.size)
            assertEquals(emptyList<String>(), phone.logger.lines.filter { "secret-customer" in it })
        }
}
