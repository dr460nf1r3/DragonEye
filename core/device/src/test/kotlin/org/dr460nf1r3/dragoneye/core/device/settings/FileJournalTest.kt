package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class FileJournalTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun journal() = FileJournal(File(folder.root, "settings/journal.json"), FakeLogger())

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
}
