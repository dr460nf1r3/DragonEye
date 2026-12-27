package org.dr460nf1r3.dragoneye.data.prometheus

/** Reads an answer that the Prometheus of the test stack gave through Grafana. */
internal fun recorded(name: String): String =
    checkNotNull(ProxyLabelQueries::class.java.getResource("/$name.json")) { "There is no answer $name" }.readText()
