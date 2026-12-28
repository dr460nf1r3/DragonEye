package org.dr460nf1r3.dragoneye.testing.screens

import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.time.Duration.Companion.milliseconds

private const val VISIBLE = 1_000
private val QUIET = 300.milliseconds

/**
 * Proves that the main thread does not read a large result. The panel describes itself as [calculating] until its
 * first calculation has an end.
 */
class ResultReads(
    private val compose: ComposeContentTestRule,
    private val calculating: String,
) {
    private val reads = AtomicInteger()
    private val lastRead = AtomicLong()
    private var ready = CountDownLatch(1)

    /** Counts the work of the main thread, and holds back the one of all others until the test is ready for it. */
    fun <T> valuesOf(
        size: Int,
        valueOf: (Int) -> T,
    ): List<T> =
        object : AbstractList<T>() {
            override val size: Int = size

            override fun get(index: Int): T {
                if (Looper.myLooper() == Looper.getMainLooper()) {
                    reads.incrementAndGet()
                } else {
                    ready.await()
                    lastRead.set(System.nanoTime())
                }
                return valueOf(index)
            }
        }

    /**
     * The [refresh] gives the [panel] another result with the same values. A comparison of both results would read all
     * of them.
     */
    fun assertNoWork(
        refresh: () -> Unit,
        panel: @Composable () -> Unit,
    ) {
        compose.setContent { DragonEyeTheme(isMotionRemoved = true) { panel() } }
        compose.waitForIdle()
        check(reads.get() == 0) { "The main thread reads ${reads.get()} values before the result" }
        check(isCalculating()) { "The panel does not show that it calculates" }

        finish()
        compose.waitFor("The panel has no result") { !isCalculating() }
        checkVisibleReads()

        ready = CountDownLatch(1)
        refresh()
        compose.waitForIdle()
        check(!isCalculating()) { "The panel does not keep the last result" }
        checkVisibleReads()

        finish()
        compose.waitFor("The panel still calculates") { isQuiet() }
        checkVisibleReads()
    }

    /** Ends the calculations that still wait. */
    fun finish() {
        lastRead.set(System.nanoTime())
        ready.countDown()
    }

    private fun isQuiet() = System.nanoTime() - lastRead.get() > QUIET.inWholeNanoseconds

    // A table reads the cells that are visible, and only them.
    private fun checkVisibleReads() = check(reads.get() < VISIBLE) { "The main thread reads ${reads.get()} values" }

    private fun isCalculating() =
        compose.onAllNodes(hasContentDescription(calculating)).fetchSemanticsNodes().isNotEmpty()
}
