package org.dr460nf1r3.dragoneye.core.logview

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import kotlinx.coroutines.test.StandardTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LineContentTest {
    @get:Rule
    val compose = createComposeRule()

    private val threads = StandardTestDispatcher()
    private var text by mutableStateOf("level=info")
    private var content: LineContent? = null

    @Test
    fun `only the work for a long text is not on the main thread`() {
        compose.setContent { content = rememberContent(text, threads) }
        assertEquals(contentOf("level=info"), compose.runOnIdle { content })

        val long = "level=info " + "x".repeat(100_000)
        text = long
        assertNull(compose.runOnIdle { content })
        threads.scheduler.runCurrent()
        assertEquals(contentOf(long), compose.runOnIdle { content })

        text = "level=warn"
        assertEquals(contentOf("level=warn"), compose.runOnIdle { content })
    }
}
