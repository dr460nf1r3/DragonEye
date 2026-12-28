package org.dr460nf1r3.dragoneye.testing.screens

import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicInteger

private const val VISIBLE = 1_000
private const val TIMEOUT = 60_000L

/**
 * Proves that the main thread does not read a large result. The panel describes itself as [calculating] until its
 * first calculation has an end.
 */
class ResultReads(
    private val compose: ComposeContentTestRule,
    private val calculating: String,
) {
    private val reads = AtomicInteger()
    private var ready = CountDownLatch(1)

    /** Counts the work of the main thread, and holds back the one of all others until the test is ready for it. */
    fun <T> valuesOf(
        size: Int,
        valueOf: (Int) -> T,
    ): List<T> =
        object : AbstractList<T>() {
            override val size: Int = size

            override fun get(index: Int): T {
                if (Looper.myLooper() == Looper.getMainLooper()) reads.incrementAndGet() else ready.await()
                return valueOf(index)
            }
        }

    /** The [refresh] gives the [panel] another result. */
    fun assertNoWork(
        refresh: () -> Unit,
        panel: @Composable () -> Unit,
    ) {
        compose.setContent { Themed { panel() } }
        compose.waitForIdle()
        check(reads.get() == 0) { "The main thread reads ${reads.get()} values before the result" }
        check(isCalculating()) { "The panel does not show that it calculates" }

        finish()
        compose.waitUntil(TIMEOUT) { !isCalculating() }
        checkVisibleReads()

        ready = CountDownLatch(1)
        refresh()
        compose.waitForIdle()
        check(!isCalculating()) { "The panel does not keep the last result" }
        checkVisibleReads()
    }

    /** Ends the calculations that still wait. */
    fun finish() {
        ready.countDown()
    }

    // A table reads the cells that are visible, and only them.
    private fun checkVisibleReads() = check(reads.get() < VISIBLE) { "The main thread reads ${reads.get()} values" }

    private fun isCalculating() =
        compose.onAllNodes(hasContentDescription(calculating)).fetchSemanticsNodes().isNotEmpty()
}
