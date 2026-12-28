package org.dr460nf1r3.dragoneye.core.chart.data

/** The title of an axis. The app makes [isOwn] ones from the fields, so one without a space can be left out. */
internal data class AxisName(
    val text: String,
    val isOwn: Boolean,
)

/**
 * The [label] of the dashboard, or what the names of the [fields] have in common. An empty label is no title.
 * Ported from prepConfig in public/app/plugins/panel/xychart/scatter.ts of Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun axisNameOf(
    label: String?,
    fields: List<String>,
): AxisName? = AxisName(text = label ?: commonTitle(fields), isOwn = label == null).takeIf { it.text.isNotEmpty() }

private fun commonTitle(names: List<String>): String = names.distinct().singleOrNull() ?: commonWordsOf(names)
