package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherTest {
    @get:Rule
    val mainThread = MainDispatcher(UnconfinedTestDispatcher())

    /** JUnit makes the fields before it applies a rule, and a view model takes the main thread as it is then. */
    private val scopeOfField = runCatching { CoroutineScope(Dispatchers.Main.immediate) }

    @Test
    fun `a field of the test already has the main thread of the test`() {
        var hasRun = false

        scopeOfField.getOrThrow().launch { hasRun = true }

        assertEquals(true, hasRun)
    }
}
