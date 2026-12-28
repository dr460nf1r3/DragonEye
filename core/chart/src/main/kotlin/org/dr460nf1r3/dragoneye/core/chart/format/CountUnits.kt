package org.dr460nf1r3.dragoneye.core.chart.format

private val SYMBOLS =
    mapOf(
        "cps" to "c/s",
        "ops" to "ops/s",
        "reqps" to "req/s",
        "rps" to "rd/s",
        "wps" to "wr/s",
        "iops" to "io/s",
        "eps" to "evt/s",
        "mps" to "msg/s",
        "recps" to "rec/s",
        "rowsps" to "rows/s",
        "cpm" to "c/m",
        "opm" to "ops/m",
        "reqpm" to "req/m",
        "rpm" to "rd/m",
        "wpm" to "wr/m",
        "epm" to "evts/m",
        "mpm" to "msgs/m",
        "recpm" to "rec/m",
        "rowspm" to "rows/m",
    )

/**
 * The rates of things that have no prefix of their own. Ported from
 * packages/grafana-data/src/valueFormats/categories.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal val COUNT_UNITS: Map<String, UnitFormat> = SYMBOLS.mapValues { (_, symbol) -> countUnit(symbol) }
