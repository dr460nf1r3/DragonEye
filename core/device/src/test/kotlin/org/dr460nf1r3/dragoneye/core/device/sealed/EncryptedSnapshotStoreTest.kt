package org.dr460nf1r3.dragoneye.core.device.sealed

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.SnapshotSummary
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.SNAPSHOT_TIME
import org.dr460nf1r3.dragoneye.testing.fakes.snapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class EncryptedSnapshotStoreTest {
    @get:Rule
    internal val phone = SealedFilesRule()
    private lateinit var directory: File
    private lateinit var store: EncryptedSnapshotStore
    private val home = ProfileId("home")
    private var user: String? = "dragon"

    @Before
    fun open() {
        directory = File(phone.root, "snapshots")
        store = restarted()
    }

    @Test
    fun `keeps the last snapshot of each dashboard after a restart`() =
        runTest {
            store.write(home, snapshot(uid = "node", title = "Old"))
            store.write(home, snapshot(uid = "node", title = "Node overview"))
            store.write(home, snapshot(uid = "../../escape", title = "Other"))

            val later = restarted()

            assertEquals(snapshot(uid = "node", title = "Node overview"), later.read(home, "node"))
            assertEquals("Other", later.read(home, "../../escape")?.title())
            assertNull(later.read(home, "unknown"))
            assertNull(later.read(ProfileId("work"), "node"))
        }

    @Test
    fun `shows neither the content nor the dashboard in a file`() =
        runTest {
            store.write(home, snapshot(uid = "node-uid", title = "Node overview"))

            val leaks = phone.content().filter { "overview" in it || "node-uid" in it }

            assertTrue(directory.walk().any { it.isFile })
            assertEquals(emptyList<String>(), leaks)
        }

    @Test
    fun `gives nothing for a damaged or moved file`() =
        runTest {
            store.write(home, snapshot(uid = "a", title = "A"))
            val first = directory.walk().single { it.isFile }
            val content = first.readBytes()
            store.write(home, snapshot(uid = "b", title = "B"))
            val second = directory.walk().single { it.isFile && it != first }

            second.writeBytes(content)
            first.writeText("damaged")

            assertNull(store.read(home, "a"))
            assertNull(store.read(home, "b"))
        }

    @Test
    fun `gives nothing for a snapshot of another version of the app`() =
        runTest {
            store.write(home, snapshot(uid = "a", title = "A"))
            val file = directory.walk().single { it.isFile }
            val context = file.relativeTo(directory).path.toByteArray()
            val content = """{"version":2}""".toByteArray()
            file.writeBytes(phone.key().encrypt(content, associatedData = context))

            assertNull(restarted().read(home, "a"))
        }

    @Test
    fun `lists the snapshots of one profile after a restart and skips the damaged ones`() =
        runTest {
            store.write(home, snapshot(uid = "damaged", title = "Damaged"))
            directory.walk().single { it.isFile }.writeText("damaged")
            store.write(home, snapshot(uid = "node", title = "Node overview"))
            store.write(home, snapshot(uid = "stack", title = "Stack"))
            store.write(ProfileId("work"), snapshot(uid = "other", title = "Other"))

            val summaries = restarted().list(home)

            val expected =
                setOf(
                    SnapshotSummary(uid = "node", title = "Node overview", takenAt = SNAPSHOT_TIME),
                    SnapshotSummary(uid = "stack", title = "Stack", takenAt = SNAPSHOT_TIME),
                )
            assertEquals(expected, summaries.toSet())
            assertEquals(2, summaries.size)
            assertEquals(emptyList<SnapshotSummary>(), restarted().list(ProfileId("unknown")))
        }

    @Test
    fun `deletes one snapshot and its file`() =
        runTest {
            store.write(home, snapshot(uid = "a", title = "A"))
            store.write(home, snapshot(uid = "b", title = "B"))

            store.delete(home, "a")
            store.delete(home, "never saved")

            assertNull(store.read(home, "a"))
            assertEquals("B", store.read(home, "b")?.title())
            assertEquals(1, directory.walk().count { it.isFile })
        }

    @Test
    fun `a full storage does not crash the app`() =
        runTest {
            directory.writeText("a file in the place of the directory")

            store.write(home, snapshot(uid = "a", title = "A"))

            assertNull(store.read(home, "a"))
            assertTrue(phone.logger.lines.isNotEmpty())
        }

    @Test
    fun `deletes the snapshots of one profile only`() =
        runTest {
            val work = ProfileId("work")
            store.write(home, snapshot(uid = "a", title = "A"))
            store.write(work, snapshot(uid = "a", title = "A"))

            store.deleteAll(home)

            assertNull(store.read(home, "a"))
            assertEquals("A", store.read(work, "a")?.title())
            assertEquals(1, directory.walk().count { it.isFile })
        }

    @Test
    fun `an ended session hides the snapshots until the same user is back`() =
        runTest {
            store.write(home, snapshot(uid = "a", title = "A"))
            user = null

            assertNull(store.read(home, "a"))
            assertEquals(emptyList<SnapshotSummary>(), store.list(home))

            user = "dragon"
            assertEquals("A", store.read(home, "a")?.title())
        }

    @Test
    fun `another user of the profile deletes the snapshots of the one before`() =
        runTest {
            store.write(home, snapshot(uid = "a", title = "A"))
            user = "other"

            assertEquals(emptyList<SnapshotSummary>(), store.list(home))

            assertEquals(0, directory.walk().count { it.isFile })
        }

    /** The panel queries of an open dashboard can end after the sign-out. */
    @Test
    fun `a snapshot that comes after the end of the session is not written`() =
        runTest {
            user = null

            store.write(home, snapshot(uid = "a", title = "A"))

            assertEquals(0, directory.walk().count { it.isFile })
        }

    private fun restarted() =
        EncryptedSnapshotStore(SnapshotFolders(directory, phone.logger, userOf = { user }), phone.key(), phone.logger)

    private fun DashboardSnapshot.title() = resolved.dashboard.title
}
