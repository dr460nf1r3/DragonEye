package org.dr460nf1r3.dragoneye.core.chart.data

/**
 * The units whose axis has steps in powers of two.
 * Ported from public/app/core/components/TimeSeries/utils.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal val BINARY_UNIT_IDS: Set<String?> =
    setOf(
        "GiBs",
        "Gibits",
        "KiBs",
        "Kibits",
        "MiBs",
        "Mibits",
        "PiBs",
        "Pibits",
        "TiBs",
        "Tibits",
        "binBps",
        "binbps",
        "bits",
        "bytes",
        "gbytes",
        "kbytes",
        "mbytes",
        "pbytes",
        "tbytes",
    )
