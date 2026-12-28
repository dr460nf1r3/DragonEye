package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.variables.DashboardRegex
import org.dr460nf1r3.dragoneye.core.dashboard.variables.RegexMatch

private const val WHOLE_TEXT = "/(?<NewField>.*)/"
private const val SLASH = '/'

// The start of a named group, a reference to one, or an escaped sign, which can be the parenthesis of the start.
private val GROUP = Regex("""\((\?)<([A-Za-z_$][\w$]*)>|\\k<([A-Za-z_$][\w$]*)>|\\.""")

/**
 * The parts are the named groups of a regular expression. One that is not valid takes the whole text. JavaScript has no
 * groups for an expression with the flag `g`, so it finds nothing.
 *
 * Ported from public/app/features/transformers/extractFields/fieldExtractors.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun groupParser(expression: String): TextParser {
    val own = if (expression.startsWith(SLASH)) namedGroups(expression) else null
    val (regex, names) = own ?: namedGroups(WHOLE_TEXT) ?: return { null }
    val hasParts = !regex.isGlobal && names.isNotEmpty()
    return { text -> if (hasParts) regex.findAll(text).firstOrNull()?.let { valuesOf(it, names) } else null }
}

private fun valuesOf(
    match: RegexMatch,
    names: Map<String, String>,
) = JsonObject(names.mapValues { (_, id) -> match.named[id]?.let(::JsonPrimitive) ?: JsonNull })

// Java does not permit an underscore in the name of a group, so each group has another name during the search.
private fun namedGroups(expression: String): Pair<DashboardRegex, Map<String, String>>? {
    val names = LinkedHashMap<String, String>()
    val renamed =
        GROUP.replace(expression) { match ->
            val (mark, name, reference) = match.destructured
            when {
                name.isNotEmpty() -> "($mark<${names.getOrPut(name) { "group${names.size}" }}>"
                reference.isNotEmpty() -> "\\k<${names[reference] ?: reference}>"
                else -> match.value
            }
        }
    return DashboardRegex.parse(renamed)?.let { it to names }
}
