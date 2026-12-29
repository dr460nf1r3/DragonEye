package org.dr460nf1r3.dragoneye.data.loki

/**
 * An answer of the Loki of the test stack, which it gave through Grafana to a request with the header of [LokiApi]. The
 * section "Logs" of `docs/src/content/docs/development.md` has a command that records one again. The part
 * `stats` is left out.
 */
internal fun recorded(name: String): String =
    checkNotNull(ProxyLogSource::class.java.getResource("/$name")) { "There is no answer $name" }.readText()
