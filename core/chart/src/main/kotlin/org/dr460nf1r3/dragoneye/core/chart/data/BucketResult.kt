package org.dr460nf1r3.dragoneye.core.chart.data

/** Without a [model] the result has nothing to count, or it [isTooLarge] for any screen. */
internal data class BucketResult<T : Any>(
    val model: T?,
    val isTooLarge: Boolean = false,
)
