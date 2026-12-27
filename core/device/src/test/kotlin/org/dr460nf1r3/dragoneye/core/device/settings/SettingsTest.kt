package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotStore
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSnapshotStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SettingsTest {
    @get:Rule
    val folder = TemporaryFolder()
    private val deleted = mutableListOf<ProfileId>()
    private val snapshots =
        object : SnapshotStore by FakeSnapshotStore() {
            override suspend fun deleteAll(profile: ProfileId) {
                deleted += profile
            }
        }
    private var process = Job()
    private lateinit var files: SettingsFiles
    private val home = profile("home")
    private val work = profile("work")

    @Before
    fun openFiles() {
        files = SettingsFiles(folder.root, CoroutineScope(process), FakeLogger())
    }

    @Test
    fun `keeps the profiles and the active one after a restart`() =
        runTest {
            val store = FileProfileStore(files.profiles(), snapshots)
            assertNull(store.active.first())
            store.save(home)
            store.save(work)
            assertEquals(home, store.active.first())
            store.activate(work.id)
            store.save(home.copy(name = "Renamed"))
            restart()

            val later = FileProfileStore(files.profiles(), snapshots)

            assertEquals(listOf("Renamed", "work"), later.profiles.first().map { it.name })
            assertEquals(work, later.active.first())
        }

    @Test
    fun `ignores a profile that does not exist`() =
        runTest {
            val store = FileProfileStore(files.profiles(), snapshots)
            store.save(home)

            store.activate(work.id)

            assertEquals(home, store.active.first())
        }

    @Test
    fun `deletes a profile with its snapshots and activates another one`() =
        runTest {
            val store = FileProfileStore(files.profiles(), snapshots)
            store.save(home)
            store.save(work)

            store.delete(home.id)
            assertEquals(work, store.active.first())
            assertEquals(listOf(home.id), deleted)

            store.delete(work.id)
            assertNull(store.active.first())
        }

    @Test
    fun `damaged profiles do not stop the app`() =
        runTest {
            File(folder.root, "profiles.json").writeText("{")

            val store = FileProfileStore(files.profiles(), snapshots)

            assertEquals(emptyList<Profile>(), store.profiles.first())
        }

    @Test
    fun `the app lock is off until the user turns it on`() =
        runTest {
            val settings = FileAppLockSettings(files.appLock())
            assertEquals(false, settings.enabled.first())

            settings.setEnabled(true)
            restart()

            assertEquals(true, FileAppLockSettings(files.appLock()).enabled.first())
        }

    @Test
    fun `a damaged setting does not turn the app lock off`() =
        runTest {
            File(folder.root, "app-lock.json").writeText("")

            assertEquals(true, FileAppLockSettings(files.appLock()).enabled.first())
        }

    private suspend fun restart() {
        process.cancelAndJoin()
        process = Job()
        openFiles()
    }

    private fun profile(name: String): Profile = SAMPLE_PROFILE.copy(id = ProfileId(name), name = name)
}
