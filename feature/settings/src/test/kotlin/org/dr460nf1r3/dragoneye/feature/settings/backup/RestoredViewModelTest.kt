package org.dr460nf1r3.dragoneye.feature.settings.backup

import app.cash.turbine.test
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.dr460nf1r3.dragoneye.testing.fakes.SampleBackup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class RestoredViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()

    @get:Rule
    val mainThread = MainDispatcher(dispatcher)

    @Test
    fun `the start screen tells of a restore until the user closes the card`() =
        runTest {
            val bench = BackupBench(TestScope(dispatcher))
            val viewModel = RestoredViewModel(bench.run)
            viewModel.profiles.test {
                assertNull(awaitItem())
                bench.run.start(SampleBackup())
                assertEquals(3, awaitItem())
                viewModel.close()
                assertNull(awaitItem())
            }
        }
}
