package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.QueryLogStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.contract.QueryLogStoreContract
import org.junit.Assert.assertEquals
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
    private lateinit var files: FileQueryLogStore
    override val store: QueryLogStore get() = files

    @Before
    fun openStore() {
        val logger = FakeLogger()
        files = FileQueryLogStore(SettingsFiles(folder.root, CoroutineScope(process), logger).queries(), logger)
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
    fun `deletes the queries of one profile only`() =
        runTest {
            run(home, "up")
            run(work, "down")

            files.delete(home)

            assertEquals(QueryLog(), log(home))
            assertEquals(listOf("down"), expressions(work))
        }

    @Test
    fun `a damaged file gives an empty log`() =
        runTest {
            File(folder.root, "queries.json").writeText("{")

            assertEquals(QueryLog(), log(home))
        }
}
