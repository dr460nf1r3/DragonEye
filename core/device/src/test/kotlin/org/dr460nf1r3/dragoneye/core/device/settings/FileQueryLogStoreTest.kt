package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.contract.QueryLogStoreContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileQueryLogStoreTest : QueryLogStoreContract() {
    @get:Rule
    val folder = TemporaryFolder()
    private var process = Job()
    private val blocked get() = File(folder.root, "queries.json.tmp")
    private val user = MutableStateFlow<String?>("dragon")
    private lateinit var files: FileQueryLogStore
    override val store: QueryLogStore get() = files

    @Before
    fun openStore() {
        val logger = FakeLogger()
        val file = SettingsFiles(folder.root, CoroutineScope(process), logger).queries()
        val profiles = FakeProfileStore(SAMPLE_PROFILE.copy(id = home), SAMPLE_PROFILE.copy(id = work))
        files = FileQueryLogStore(file, StoredProfileOwners(profiles, { user }), logger)
    }

    /** A directory in the place of the file that is written first has the same effect as a full disk. */
    override fun breakWrites() {
        blocked.mkdir()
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

    @Test
    fun `each end that the user decides deletes the queries of its profile only`() =
        runTest {
            run(work, "down")
            listOf(ProfileEnd.DELETED, ProfileEnd.SIGNED_OUT, ProfileEnd.MOVED).forEach { end ->
                run(home, "up")
                assertTrue("up" in stored())

                files.forget(home, end)

                assertEquals(QueryLog(), log(home))
                assertFalse("$end", "up" in stored())
            }
            assertEquals(listOf("down"), expressions(work))
        }

    @Test
    fun `after a session that ended by itself, only the same user reads the queries again`() =
        runTest {
            run(home, "up")

            user.value = null
            files.forget(home, ProfileEnd.SESSION_ENDED)
            assertEquals(QueryLog(), log(home))
            assertEquals(Outcome.Failure(StackError.SignedOut), run(home, "down"))

            user.value = "dragon"
            assertEquals(listOf("up"), expressions(home))

            user.value = "knight"
            assertEquals(QueryLog(), log(home))
            run(home, "node_load1")
            assertEquals(listOf("node_load1"), expressions(home))
            assertFalse("the queries of the first user", "\"up\"" in stored())
        }

    /** The file is not encrypted. */
    @Test
    fun `the file does not name the user or the server`() =
        runTest {
            run(home, "up")

            assertEquals(emptyList<String>(), listOf("dragon", "example").filter { it in stored() })
        }

    @Test
    fun `a damaged file gives an empty log`() =
        runTest {
            File(folder.root, "queries.json").writeText("{")

            assertEquals(QueryLog(), log(home))
        }

    private fun stored() = File(folder.root, "queries.json").readText()
}
