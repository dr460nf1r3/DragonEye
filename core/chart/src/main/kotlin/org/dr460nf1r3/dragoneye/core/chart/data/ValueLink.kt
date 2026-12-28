package org.dr460nf1r3.dragoneye.core.chart.data

/** A link of one value. The [address] is null if the [url] is not a web page, so nothing can open it. */
internal data class ValueLink(
    val title: String,
    val url: String,
    val address: String?,
)
