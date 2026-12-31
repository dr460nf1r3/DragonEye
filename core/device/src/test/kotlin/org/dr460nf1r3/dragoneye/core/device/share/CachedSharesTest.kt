package org.dr460nf1r3.dragoneye.core.device.share

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.SharedFile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileOwners
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.MovedClock
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.fakes.signedInAs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.time.Duration
import kotlin.time.toKotlinDuration

@OptIn(ExperimentalCoroutinesApi::class)
class CachedSharesTest {
    @get:Rule
    val phone = TemporaryFolder()
    private val clock = MovedClock()
    private val sessions = FakeSessions().apply { setState(SAMPLE_PROFILE.id, signedInAs("dragon")) }

    private fun TestScope.shares() =
        CachedShares(
            place = CachedShares.Place(phone.root) { it.path },
            owners = FakeProfileOwners(sessions, FakeProfileStore(SAMPLE_PROFILE)),
            clock = clock,
            logger = FakeLogger(),
            scope = backgroundScope,
            disk = StandardTestDispatcher(testScheduler),
        )

    private suspend fun CachedShares.share(
        name: String,
        text: String = "x",
    ): File = File(save(SAMPLE_PROFILE, SharedFile(name) { it.write(text.toByteArray()) }).expectSuccess())

    @Test
    fun `a file has its content and never the place of the one before`() =
        runTest {
            val shares = shares()
            val first = shares.share(name = "CPU.csv", text = "a,b")
            val second = shares.share(name = "CPU.csv", text = "c")

            assertEquals(listOf("a,b", "c"), listOf(first, second).map { it.readText() })
            assertNotEquals(first, second)
        }

    @Test
    fun `the title of a panel cannot leave the folder or change the type of the file`() =
        runTest {
            val names = listOf("../../evil", "CPU / Speicher: Übersicht", "", "gnp.\u202Eexe").map { "$it.csv" }
            val files = names.map { shares().share(it) }

            assertEquals(
                listOf("evil.csv", "CPU_Speicher_Übersicht.csv", "DragonEye.csv", "gnp._exe.csv"),
                files.map { it.name },
            )
            assertEquals(setOf(phone.root), files.map { it.parentFile?.parentFile }.toSet())
        }

    @Test
    fun `a file is gone an hour after the user shared it`() =
        runTest {
            val file = shares().share("CPU.csv")

            pass(SHARE_AGE - Duration.ofMinutes(1))
            val isThere = file.exists()
            pass(Duration.ofMinutes(2))

            assertEquals(true to false, isThere to file.exists())
            assertEquals(
                emptyList<File>(),
                phone.root
                    .listFiles()
                    .orEmpty()
                    .toList(),
            )
        }

    @Test
    fun `the next start of the app and the next file delete the files of a process that ended`() =
        runTest {
            val first = shares().share("CPU.csv")
            clock.now += SHARE_AGE
            shares().deleteOld()
            val isFirstThere = first.exists()

            val second = shares().share("CPU.csv")
            clock.now += SHARE_AGE
            shares().share("Memory.csv")

            assertEquals(false to false, isFirstThere to second.exists())
        }

    @Test
    fun `a full disk is an error, and a half of a file does not stay`() =
        runTest {
            val outcome =
                shares().save(SAMPLE_PROFILE, SharedFile("CPU.csv") { throw IOException("No space left on device") })

            assertEquals(Outcome.Failure(StackError.StorageFailed), outcome)
            assertEquals(
                emptyList<File>(),
                phone.root
                    .walk()
                    .filter { it.isFile }
                    .toList(),
            )
        }

    private fun TestScope.pass(time: Duration) {
        clock.now += time
        advanceTimeBy(time.toKotlinDuration())
        runCurrent()
    }
}
