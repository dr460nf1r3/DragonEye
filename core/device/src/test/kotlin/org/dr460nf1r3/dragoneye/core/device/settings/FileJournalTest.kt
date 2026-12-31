package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.device.sealed.KeySetFile
import org.dr460nf1r3.dragoneye.core.device.sealed.MemoryMasterKey
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.security.ProviderException

private const val KEY = "model-secret" // trufflehog:ignore

@RunWith(RobolectricTestRunner::class)
class FileJournalTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val masterKey = MemoryMasterKey()
    private val logger = FakeLogger()
    private val file get() = File(folder.root, "settings/journal.json")

    private fun journal() =
        FileJournal(file = file, key = KeySetFile(File(folder.root, "keys"), masterKey, logger), logger = logger)

    @Test
    fun `the next process reads the journal until it is deleted`() =
        runTest {
            assertEquals(Outcome.Success(null), journal().read())
            assertEquals(Outcome.Success(Unit), journal().write("first"))
            assertEquals(Outcome.Success("first"), journal().read())
            assertEquals(Outcome.Success(Unit), journal().delete())
            assertEquals(Outcome.Success(null), journal().read())
        }

    /** The directory stops each write, as a full storage does. */
    @Test
    fun `without free storage the old journal stays, and the app can still delete it`() =
        runTest {
            journal().write("first")
            assertTrue(File(folder.root, "settings/journal.json.new/content").mkdirs())

            assertEquals(Outcome.Failure(StackError.StorageFailed), journal().write("second"))
            assertEquals(Outcome.Success("first"), journal().read())
            assertEquals(Outcome.Success(Unit), journal().delete())
        }

    @Test
    fun `nobody can read the key of a model in the journal`() =
        runTest {
            journal().write("""{"key":"$KEY"}""")

            assertFalse(KEY in file.readBytes().decodeToString())
        }

    /** The update of the app can come between the end of the process and the next start. */
    @Test
    fun `the journal of an older version is still readable`() =
        runTest {
            val old = """{"mark":"one"}"""
            file.parentFile?.mkdirs()
            file.writeText(old)

            assertEquals(Outcome.Success(old), journal().read())
        }

    @Test
    fun `a journal of a lost key counts as no journal`() =
        runTest {
            journal().write("first")
            assertTrue(File(folder.root, "keys").delete())

            assertEquals(Outcome.Success(null), journal().read())
            assertTrue(logger.lines.single().startsWith("The steps of a restore cannot be decrypted"))
        }

    /** The app would otherwise start with the settings of a restore that is not complete. */
    @Test
    fun `a busy Keystore is an error, and the app can still delete the journal`() =
        runTest {
            journal().write("first")
            masterKey.fault = ProviderException("busy")

            assertEquals(Outcome.Failure(StackError.StorageFailed), journal().read())
            assertEquals(Outcome.Success(Unit), journal().delete())
        }
}
