package org.dr460nf1r3.dragoneye.core.logs

/** Lines with equal labels are one stream. Only these labels can be in a stream selector. */
public data class LogStream(
    val labels: Map<String, String>,
)
