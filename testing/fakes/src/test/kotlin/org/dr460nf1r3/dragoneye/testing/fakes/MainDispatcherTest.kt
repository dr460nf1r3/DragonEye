package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** JUnit makes the fields before it applies a rule, and a view model takes the main thread as it is then. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())
    private val scopeOfField = CoroutineScope(Dispatchers.Main.immediate)

    @Test
    fun `a field of the test already has the main thread of the test`() =
        runTest {
            var hasRun = false

            scopeOfField.launch { hasRun = true }

            assertEquals(true, hasRun)
        }
}
