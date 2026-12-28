package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

private val STRING_END = Regex("""["'`\\\n\r]""")

/**
 * The variables whose value came from a link and that the [expression] uses in a format without an escape. Such a value
 * could change what the query asks, and the person who made the link is not the user.
 */
internal fun Interpolation.refusedIn(expression: String): Set<String> =
    referencesIn(expression).flatMapTo(mutableSetOf()) { reference ->
        val variable = variables.find(reference.name)
        val value = valueOf(reference)
        val textOfAll = value?.fixedText
        when {
            variable == null || value == null -> emptySet()
            textOfAll != null -> without(variable).refusedIn(textOfAll)
            variable.isFromLink && value.isRefusedAs(reference.format) -> setOf(reference.name)
            else -> emptySet()
        }
    }

// The default format of the query has its own escapes, and the filters have the ones of their data source.
private fun ReferencedValue.isRefusedAs(format: String?): Boolean =
    format != null && !isExpression &&
        (ValueFormat.isRaw(format) || options.any { STRING_END.containsMatchIn(it.value + it.text) })
