package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.core.query.log.withRun
import org.dr460nf1r3.dragoneye.core.query.log.withSaved
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Instant

class FileQueryLogStoreTest {
    @get:Rule
    val folder = TemporaryFolder()
    private var process = Job()
    private lateinit var store: FileQueryLogStore
    private val home = SAMPLE_PROFILE.id
    private val work = ProfileId("work")

    @Before
    fun openStore() {
        val logger = FakeLogger()
        store = FileQueryLogStore(SettingsFiles(folder.root, CoroutineScope(process), logger).queries(), logger)
    }

    @Test
    fun `keeps the queries of each profile after a restart`() =
        runTest {
            run(home, "up")
            store.update(home) { it.withSaved("Up", ConsoleQuery("up")) }
            run(work, "down")
            process.cancelAndJoin()
            process = Job()
            openStore()

            assertEquals(listOf("up"), expressions(home))
            assertEquals(
                listOf("Up"),
                store
                    .log(home)
                    .first()
                    .saved
                    .map { it.name },
            )
            assertEquals(listOf("down"), expressions(work))
        }

    @Test
    fun `two changes at the same time are both kept`() =
        runTest {
            List(10) { number -> launch { run(home, "q$number") } }.forEach { it.join() }

            assertEquals(10, expressions(home).size)
        }

    @Test
    fun `a deleted profile takes its queries with it`() =
        runTest {
            val profiles = CascadingProfileStore(FakeProfileStore(SAMPLE_PROFILE), store::delete)
            run(home, "up")
            run(work, "down")

            profiles.delete(home)

            assertEquals(emptyList<Profile>(), profiles.profiles.first())
            assertEquals(QueryLog(), store.log(home).first())
            assertEquals(listOf("down"), expressions(work))
        }

    @Test
    fun `a damaged file gives an empty log`() =
        runTest {
            File(folder.root, "queries.json").writeText("{")

            assertEquals(QueryLog(), store.log(home).first())
        }

    /** A directory in the place of the file that is written first has the same effect as a full disk. */
    @Test
    fun `a write that fails is an answer, and the next one works`() =
        runTest {
            run(home, "up")
            val blocked = File(folder.root, "queries.json.tmp").apply { mkdir() }

            assertEquals(Outcome.Failure(StackError.StorageFailed), run(home, "down"))
            assertEquals(listOf("up"), expressions(home))

            blocked.delete()
            assertEquals(Outcome.Success(Unit), run(home, "down"))
            assertEquals(listOf("down", "up"), expressions(home))
        }

    private suspend fun run(
        profile: ProfileId,
        expression: String,
    ) = store.update(profile) { it.withRun(ConsoleQuery(expression), Instant.EPOCH) }

    private suspend fun expressions(profile: ProfileId) =
        store
            .log(profile)
            .first()
            .past
            .map { it.expression }
}
