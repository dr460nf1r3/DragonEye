package org.dr460nf1r3.dragoneye.data.prometheus

/** Reads metrics without labels from the text that a service exports about itself. */
internal object PlainMetricsParser {
    fun parse(
        text: String,
        names: Set<String>,
    ): Map<String, Double> =
        text
            .lineSequence()
            .map { it.split(' ') }
            .filter { it.first() in names }
            .mapNotNull { parts -> parts.getOrNull(1)?.toDoubleOrNull()?.let { parts.first() to it } }
            .toMap()
}
