package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.StackError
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
        val logger = FakeLogger()
        store = FileProfileStore(SettingsFiles(folder.root, CoroutineScope(process), logger).profiles(), logger)
    }

    override fun breakWrites() {
        File(folder.root, "profiles.json.tmp").mkdir()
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

    /** A file from before the logs, with the rules for silences. The app must not ask the user to sign in again. */
    @Test
    fun `keeps the profiles of an older version when it adds a Loki data source`() =
        runTest {
            val login = """{"type":"password"}"""
            val common = """"alertmanagerUid":"alerts","relayUrl":null,"areUserCertificatesTrusted":true"""
            val rules = """"silenceRules":{"acknowledgementMinutes":45,"confirmationLimit":3}"""
            val profiles =
                listOf("home", "work").joinToString { id ->
                    """{"id":"$id","name":"$id","login":$login,"grafanaUrl":"https://$id.example.org",""" +
                        """"prometheusUid":"main",$common,$rules}"""
                }
            File(folder.root, "profiles.json").writeText("""{"profiles":[$profiles],"active":"work"}""")
            val old = store.profiles.first()

            store.save(old.first().copy(lokiUid = "logs"))

            assertEquals(listOf("home" to null, "work" to null), old.map { it.name to it.lokiUid })
            assertEquals(listOf("logs", null), store.profiles.first().map { it.lokiUid })
            assertEquals(old.map { it.copy(lokiUid = null) }, store.profiles.first().map { it.copy(lokiUid = null) })
            assertEquals(listOf(45, 45), store.profiles.first().map { it.silenceRules.acknowledgementMinutes })
            assertEquals("work", store.active.first()?.name)
        }

    /** `delete` cannot tell of a failure, so the next attempt of the app must. */
    @Test
    fun `only the deletion takes the profile, and it says that the phone still has it`() =
        runTest {
            store.save(home)
            val data = store as ProfileData
            (ProfileEnd.entries - ProfileEnd.DELETED).forEach { data.forget(home.id, it) }
            breakWrites()

            store.delete(home.id)
            assertEquals(listOf(home), store.profiles.first())
            breakWrites()
            assertEquals(Outcome.Failure(StackError.StorageFailed), data.forget(home.id, ProfileEnd.DELETED))

            assertEquals(Outcome.Success(Unit), data.forget(home.id, ProfileEnd.DELETED))
            assertEquals(emptyList<Profile>(), store.profiles.first())
        }

    @Test
    fun `damaged profiles do not stop the app`() =
        runTest {
            File(folder.root, "profiles.json").writeText("{")

            assertEquals(emptyList<Profile>(), store.profiles.first())
        }
}
