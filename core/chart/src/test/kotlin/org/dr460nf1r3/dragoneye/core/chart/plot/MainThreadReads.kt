package org.dr460nf1r3.dragoneye.core.chart.plot

import android.os.Looper

/** Counts how many of its [values] the main thread reads after the [reset]. */
internal class MainThreadReads<T>(
    private val values: List<T>,
) : AbstractList<T>() {
    private val main = Looper.getMainLooper().thread
    var mainReads = 0
        private set

    override val size: Int get() = values.size

    override fun get(index: Int): T {
        if (Thread.currentThread() === main) mainReads++
        return values[index]
    }

    fun reset() {
        mainReads = 0
    }
}
