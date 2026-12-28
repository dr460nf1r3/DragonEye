package org.dr460nf1r3.dragoneye.core.transform.standard

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules.Matcher
import org.dr460nf1r3.dragoneye.core.transform.StepReader
import org.dr460nf1r3.dragoneye.core.transform.regexOf
import org.dr460nf1r3.dragoneye.core.transform.stepWith

/**
 * Names, a pattern or a variable choose the fields.
 * Ported from packages/grafana-data/src/transformations/transformers/filterByName.ts of Grafana 13.4.0 (Apache-2.0).
 */
@Serializable
private data class NameFilterOptions(
    val include: Names? = null,
    val exclude: Names? = null,
    @SerialName("byVariable") val isByVariable: Boolean = false,
) {
    @Serializable
    data class Names(
        val names: Set<String> = emptySet(),
        val pattern: String = "",
        val variable: String = "",
    )
}

internal val FILTER_FIELDS_BY_NAME: StepReader =
    stepWith<NameFilterOptions> { frames, _ ->
        frames.withFields(include = include?.matcher(isByVariable), exclude = exclude?.matcher(isByVariable))
    }

private fun NameFilterOptions.Names.matcher(isByVariable: Boolean): Matcher? {
    val byNames = names.ifEmpty { null }?.let(Matcher::ByNames)
    val byPattern = pattern.ifEmpty { null }?.let(::matcherOf)
    return when {
        isByVariable && variable.isNotEmpty() -> Matcher.ByNames(variable.asNames())
        byNames != null && byPattern != null -> Matcher.AnyOf(listOf(byNames, byPattern))
        else -> byNames ?: byPattern
    }
}

private fun matcherOf(expression: String): Matcher {
    regexOf(expression)
    return Matcher.ByRegexp(expression)
}

// A variable with several values is replaced by `{a,b}`.
private fun String.asNames(): Set<String> = removeSurrounding(prefix = "{", suffix = "}").split(',').toSet()
