package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.contract.ProfileStoreContract
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileProfileStoreTest : ProfileStoreContract() {
    @get:Rule
    val folder = TemporaryFolder()
    private var process = Job()
    override lateinit var store: ProfileStore

    @Before
    fun openStore() {
        store = FileProfileStore(SettingsFiles(folder.root, CoroutineScope(process), FakeLogger()).profiles())
    }

    @Test
    fun `keeps the profiles and the active one after a restart`() =
        runTest {
            store.save(home)
            store.save(work)
            store.activate(work.id)
            store.save(home.copy(name = "Renamed"))
            process.cancelAndJoin()
            process = Job()
            openStore()

            assertEquals(listOf("Renamed", "work"), store.profiles.first().map { it.name })
            assertEquals(work, store.active.first())
        }

    @Test
    fun `damaged profiles do not stop the app`() =
        runTest {
            File(folder.root, "profiles.json").writeText("{")

            assertEquals(emptyList<Profile>(), store.profiles.first())
        }
}
