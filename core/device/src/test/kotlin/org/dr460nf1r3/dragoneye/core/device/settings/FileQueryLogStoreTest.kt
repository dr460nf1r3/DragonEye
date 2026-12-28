package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
import org.dr460nf1r3.dragoneye.core.device.sealed.EncryptedStorage
import org.dr460nf1r3.dragoneye.core.device.sealed.KeySetFile
import org.dr460nf1r3.dragoneye.core.device.sealed.MemoryMasterKey
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import org.dr460nf1r3.dragoneye.core.query.log.withSaved
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.contract.QueryLogStoreContract
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.security.ProviderException

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class FileQueryLogStoreTest : QueryLogStoreContract() {
    @get:Rule
    val folder = TemporaryFolder()
    private val masterKey = MemoryMasterKey()
    private var process = Job()
    private val blocked get() = File(folder.root, "sealed/queries.tmp")
    private val user = MutableStateFlow<String?>("dragon")
    private lateinit var storage: SealedStorage
    private lateinit var files: FileQueryLogStore
    override val store: QueryLogStore get() = files

    @Before
    fun openStore() {
        val logger = FakeLogger()
        storage =
            EncryptedStorage(
                directory = File(folder.root, "sealed"),
                key = KeySetFile(File(folder.root, "keys"), masterKey, logger),
                scope = CoroutineScope(process),
                logger = logger,
                plainFiles = mapOf("queries" to File(folder.root, "queries.json")),
            )
        val profiles = FakeProfileStore(SAMPLE_PROFILE.copy(id = home), SAMPLE_PROFILE.copy(id = work))
        files = FileQueryLogStore(storage, logger, StoredProfileOwners(profiles, { user }))
    }

    /** A directory in the place of the file that is written first has the same effect as a full disk. */
    override fun breakWrites() {
        blocked.mkdirs()
    }

    override fun repairWrites() {
        blocked.delete()
    }

    @Test
    fun `keeps the queries of each profile after a restart`() =
        runTest {
            run(home, "up")
            run(work, "down")
            process.cancelAndJoin()
            process = Job()
            openStore()

            assertEquals(listOf("up"), expressions(home))
            assertEquals(listOf("down"), expressions(work))
        }

    /** The user can sign in again, but another one must not see what the first one asked for. */
    @Test
    fun `the end of a session takes the history, and the end of the profile also takes the saved queries`() =
        runTest {
            run(work, "down")
            ProfileEnd.entries.forEach { end ->
                run(home, "up")
                store.update(home) { it.withSaved("Up", ConsoleQuery("up")) }

                files.forget(home, end)

                val saved = if (end == ProfileEnd.DELETED || end == ProfileEnd.MOVED) 0 else 1
                assertEquals("$end", 0 to saved, log(home).run { past.size to this.saved.size })
            }
            assertEquals(listOf("down"), expressions(work))
        }

    @Test
    fun `another user of the profile sees no query, and the first one has the saved ones again`() =
        runTest {
            run(home, "up")
            store.update(home) { it.withSaved("Up", ConsoleQuery("up")) }

            user.value = "kim"
            assertEquals(QueryLog(), log(home))
            run(home, "down")
            assertEquals(listOf("down"), expressions(home))

            user.value = "dragon"
            assertEquals(emptyList<String>(), expressions(home))
            assertEquals(listOf("Up"), log(home).saved.map { it.name })
        }

    @Test
    fun `nobody can read or keep a query without a session`() =
        runTest {
            run(home, "up")

            user.value = null
            assertEquals(QueryLog(), log(home))
            assertEquals(Outcome.Failure(StackError.SignedOut), run(home, "down"))
            user.value = "dragon"
            assertEquals(listOf("up"), expressions(home))
        }

    @Test
    fun `an open screen follows the user`() =
        runTest {
            run(home, "up")
            val seen = mutableListOf<Int>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                store.log(home).collect { seen += it.past.size }
            }
            store.log(home).first { it.past.isNotEmpty() }

            user.value = null

            assertEquals(QueryLog(), store.log(home).first())
            assertEquals(listOf(1, 0), seen)
        }

    /** The old version wrote the log of a profile without its user. */
    @Test
    fun `the queries of an older version belong to the user of the session`() =
        runTest {
            writeOldFile()
            assertEquals(listOf("up"), log(home).saved.map { it.expression })

            files.adoptOldLogs()
            files.forget(home, ProfileEnd.SIGNED_OUT)
            assertEquals(listOf("up"), log(home).saved.map { it.expression })
            user.value = "kim"
            assertEquals(QueryLog(), log(home))
        }

    @Test
    fun `the queries of an older version go if their user is not known`() =
        runTest {
            user.value = null
            writeOldFile()
            files.adoptOldLogs()

            files.forget(home, ProfileEnd.SESSION_ENDED)

            user.value = "kim"
            assertEquals(QueryLog(), log(home))
        }

    @Test
    fun `the file does not have the login name`() =
        runTest {
            run(home, "up")

            val json = JsonDataSerializer(serializer<JsonObject>(), JsonObject(emptyMap()))
            val content = "${storage.open("queries", json).data.first()}"
            assertEquals(listOf(true, false), listOf("up" in content, "dragon" in content))
        }

    @Test
    fun `a log that cannot be read is empty`() =
        runTest {
            run(home, "up")
            process.cancelAndJoin()
            process = Job()
            masterKey.fault = ProviderException("busy")
            openStore()

            assertEquals(QueryLog(), log(home))
        }

    @Test
    fun `an open screen gets the log as soon as the phone can read it`() =
        runTest {
            run(home, "up")
            process.cancelAndJoin()
            process = Job()
            masterKey.fault = ProviderException("busy")
            openStore()

            val seen =
                store
                    .log(home)
                    .onEach { masterKey.fault = null }
                    .take(2)
                    .toList()

            assertEquals(listOf(0, 1), seen.map { it.past.size })
        }

    private fun writeOldFile() {
        val saved = """{"name":"Up","expression":"up","mode":"TABLE"}"""
        File(folder.root, "queries.json").writeText("""{"logs":{"home":{"saved":[$saved]}}}""")
    }

    @Test
    fun `a damaged file gives an empty log`() =
        runTest {
            File(folder.root, "queries.json").writeText("{")

            assertEquals(QueryLog(), log(home))
        }
}
