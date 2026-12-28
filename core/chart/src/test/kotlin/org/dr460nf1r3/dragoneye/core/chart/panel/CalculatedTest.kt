package org.dr460nf1r3.dragoneye.core.chart.panel

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The other thread only works when the test wants it. */
@RunWith(RobolectricTestRunner::class)
class CalculatedTest {
    @get:Rule
    val compose = createComposeRule()

    private val otherThread = HeldThread(compose)
    private val calculated = mutableListOf<Int>()
    private val shown = mutableListOf<Int?>()
    private var input by mutableIntStateOf(1)

    private val result: @Composable () -> Unit = {
        val next = input
        shown += rememberCalculated(next, threads = otherThread.threads) { next.also(calculated::add) }
    }

    @Test
    fun `no result comes from the main thread, also not a small one`() {
        showResult()
        compose.waitForIdle()

        assertEquals(emptyList<Int>(), calculated)
        assertEquals(listOf<Int?>(null), shown)
    }

    @Test
    fun `a picture has its result at once, because it is not drawn again`() {
        show { CompositionLocalProvider(LocalInspectionMode provides true) { result() } }

        assertEquals(listOf<Int?>(1), shown)
    }

    @Test
    fun `a zoom calculates only its newest step after the one that runs`() {
        showResult()

        (2..5).forEach { next ->
            input = next
            compose.waitForIdle()
        }
        otherThread.finish()
        otherThread.finish()

        assertEquals(listOf(1, 5), calculated)
        assertEquals(5, shown.last())
    }

    @Test
    fun `the last result stays until the next one`() {
        showResult()
        otherThread.finish()

        input = 2
        compose.waitForIdle()
        assertEquals(1, shown.last())

        otherThread.finish()
        assertEquals(2, shown.last())
    }

    private fun showResult() = show(result)

    private fun show(content: @Composable () -> Unit) =
        compose.setContent {
            DragonEyeTheme(isMotionRemoved = true, content = content)
        }
}
