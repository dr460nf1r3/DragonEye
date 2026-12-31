package org.dr460nf1r3.dragoneye.core.alerts

/**
 * Leaves out the firing alerts of the [target] that have all labels of its only [alert] and more. For Alertmanager a
 * missing label is an empty one, so a matcher with an empty value leaves out each alert with this label.
 */
internal fun SilenceDraft.onlyFor(
    alert: Alert,
    target: SilenceTarget,
): SilenceDraft {
    val kept = target.selected.mapTo(mutableSetOf()) { it.fingerprint }
    val additional =
        target.firing
            .asSequence()
            .filter { it.fingerprint !in kept && matches(it) }
            .map { it.labels.keys - alert.labels.keys }
            .filter { it.isNotEmpty() }
            .toList()
    return copy(matchers = matchers + fewNamesThatCover(additional).map { LabelMatcher(name = it, value = "") })
}

private fun fewNamesThatCover(sets: List<Set<String>>): List<String> {
    val chosen = mostFrequentNames(sets)
    return chosen.fold(chosen) { names, name ->
        val rest = names - name
        if (sets.all { set -> rest.any(set::contains) }) rest else names
    }
}

private tailrec fun mostFrequentNames(
    sets: List<Set<String>>,
    chosen: List<String> = emptyList(),
): List<String> {
    val counts = sets.flatten().groupingBy { it }.eachCount()
    val next = counts.keys.minWithOrNull(compareByDescending<String> { counts[it] }.thenBy { it }) ?: return chosen
    return mostFrequentNames(sets.filter { next !in it }, chosen + next)
}
