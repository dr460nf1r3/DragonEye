package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

/**
 * The hues of Grafana, which come from Pyroscope.
 * Ported from packages/grafana-flamegraph/src/FlameGraph/colors.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal val PACKAGE_COLORS: List<String> =
    listOf(
        "#df8a53",
        "#dfb06d",
        "#68b8cf",
        "#59c0a4",
        "#6f9ac9",
        "#8e85c9",
        "#eba8e5",
        "#ffdc75",
        "#b7dbab",
        "#f4d598",
        "#4e92f9",
        "#f9ba8f",
        "#f29191",
        "#82b5d8",
        "#e5a8e2",
        "#aea2e0",
        "#9ac48a",
        "#f2c96d",
        "#65c5db",
        "#f9934e",
        "#ea6460",
        "#5195ce",
        "#d683ce",
        "#806eb7",
    )

/** The number of the colour that Grafana gives a function. Functions of one package have the same one. */
internal fun packageColorOf(name: String): Int = (murmurHash(packageOf(name)) % PACKAGE_COLORS.size.toUInt()).toInt()
