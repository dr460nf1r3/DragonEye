package org.dr460nf1r3.dragoneye.core.chart.math

/** The number of elements at the start for which [isBefore] is true. It is false for all elements after them. */
internal fun <T> List<T>.countBefore(isBefore: (T) -> Boolean): Int = binarySearch { if (isBefore(it)) -1 else 1 }.inv()
