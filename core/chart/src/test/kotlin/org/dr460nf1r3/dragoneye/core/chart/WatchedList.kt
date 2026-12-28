package org.dr460nf1r3.dragoneye.core.chart

/** Calls [onRead] for each value that somebody reads. */
internal class WatchedList<T>(
    override val size: Int,
    private val onRead: () -> Unit,
    private val valueOf: (Int) -> T,
) : AbstractList<T>() {
    override fun get(index: Int): T {
        onRead()
        return valueOf(index)
    }
}
