package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.kept.OfflineStore
import org.dr460nf1r3.dragoneye.core.kept.ProfileOffline
import org.dr460nf1r3.dragoneye.core.kept.RefreshInterval
import org.dr460nf1r3.dragoneye.core.kept.RefreshRun
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileOwners
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.contract.OfflineStoreContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Instant

class FileOfflineStoreTest : OfflineStoreContract() {
    @get:Rule
    val folder = TemporaryFolder()

    private var process = Job()
    private lateinit var file: FileOfflineStore
    override val store: OfflineStore get() = file
    private val home = SAMPLE_PROFILE.id
    private val used =
        ProfileOffline(
            interval = RefreshInterval.SIX_HOURS,
            isUnmeteredOnly = false,
            isChargingOnly = false,
            hasStars = true,
            lastRun = RefreshRun(Instant.EPOCH, RefreshRun.End.COMPLETE, dashboards = 3),
        )

    @Before
    fun open() {
        val logger = FakeLogger()
        val stored = SettingsFiles(folder.root, CoroutineScope(process), logger).offline()
        file =
            FileOfflineStore(
                file = stored,
                owners = FakeProfileOwners(),
                profiles = profiles,
                pending = flowOf(emptySet()),
                logger = logger,
            )
    }

    /** The store writes this file first and removes an empty directory in its place. */
    override fun setFull(isFull: Boolean) {
        val inTheWay = File(folder.root, "offline.json.tmp")
        val isDone = if (isFull) File(inTheWay, "content").mkdirs() else inTheWay.deleteRecursively()
        assertTrue(isDone)
    }

    @Test
    fun `keeps the decisions after a restart`() =
        runTest {
            store.setEnabled(false)
            store.updateState(home) { used }
            restart()

            assertEquals(false to used, store.enabled.first() to store.state(home).first())
        }

    @Test
    fun `a damaged file does not turn the offline data on again`() =
        runTest {
            File(folder.root, "offline.json").writeText("damaged")

            assertEquals(false, store.enabled.first())
        }

    @Test
    fun `each end leaves only the choices, and a deleted profile leaves nothing`() =
        runTest {
            val choices = used.copy(hasStars = false, lastRun = null)
            val left =
                ProfileEnd.entries.associateWith { end ->
                    store.updateState(home) { used }
                    file.forget(home, end)
                    store.state(home).first()
                }

            val expected = ProfileEnd.entries.associateWith { choices } + (ProfileEnd.DELETED to ProfileOffline())
            assertEquals(expected, left)
        }

    private suspend fun restart() {
        process.cancelAndJoin()
        process = Job()
        open()
    }
}
