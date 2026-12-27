package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame

// A field with this name has no name of its own.
private const val VALUE = "Value"

/**
 * The labels that are the same in all [sets].
 * Ported from `packages/grafana-data/src/utils/labels.ts` of Grafana 13.4.0 (Apache-2.0).
 */
internal fun commonLabels(sets: List<Map<String, String>>): Map<String, String> =
    sets.reduceOrNull { common, labels -> common.filter { (name, value) -> labels[name] == value } }.orEmpty()

/**
 * The name of a [series] whose value has no name, without the [common] labels. It depends on [all] frames of the
 * answer, because one label that tells them apart is enough.
 * Ported from `packages/grafana-data/src/field/fieldState.ts` of Grafana 13.4.0 (Apache-2.0).
 */
internal fun seriesName(
    series: Frame,
    all: List<Frame>,
    common: Map<String, String>,
): String {
    val hasDifferentNames = all.distinctBy { it.name }.size > 1
    val labels = labelText(series, all, common)
    val frameName = series.name?.takeIf { it.isNotEmpty() && (hasDifferentNames || labels == null) }
    return listOfNotNull(frameName, labels).joinToString(" ").ifEmpty { VALUE }
}

private fun labelText(
    series: Frame,
    all: List<Frame>,
    common: Map<String, String>,
): String? {
    val labels =
        series.fields
            .last()
            .labels
    val single =
        all
            .asSequence()
            .flatMap { it.fields }
            .flatMap { it.labels.keys }
            .distinct()
            .singleOrNull()
    if (single != null) return labels[single]
    val different = labels.minus(common.keys).toSortedMap()
    return different.map { (name, value) -> "$name=\"$value\"" }.takeIf { it.isNotEmpty() }?.joinToString(
        prefix = "{",
        postfix = "}",
    )
}
