package org.dr460nf1r3.dragoneye.data.prometheus

/**
 * Reads an answer that the Prometheus of the test stack gave through Grafana. To record one again, start the stack with
 * `nix run .#stack` and send the same request with
 * `curl --user local:dragon:eye http://127.0.0.1:3000/api/datasources/proxy/uid/prometheus/api/v1/targets`. The lists
 * are shorter than the real ones, and the metrics are a part of the path `metrics`.
 */
internal fun recorded(file: String): String {
    val name = if ("." in file) file else "$file.json"
    return checkNotNull(ProxyLabelQueries::class.java.getResource("/$name")) { "There is no answer $name" }.readText()
}
