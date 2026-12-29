package org.dr460nf1r3.dragoneye.core.transform.feature

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.dr460nf1r3.dragoneye.core.dashboard.variables.RegexMatch
import org.dr460nf1r3.dragoneye.core.transform.regexOf

private const val WHOLE_TEXT = "/(?<NewField>.*)/"
private const val SLASH = '/'

/**
 * The parts are the named groups of a regular expression. A text without slashes takes the whole text. JavaScript has
 * no groups for an expression with the flag `g`, so it finds nothing. Grafana also takes the whole text for an
 * expression that is not valid, and here this is an error that the user sees.
 *
 * Ported from public/app/features/transformers/extractFields/fieldExtractors.ts of
 * Grafana 13.4.0 (AGPL-3.0-only).
 */
internal fun groupParser(expression: String): TextParser {
    val regex = regexOf(if (expression.startsWith(SLASH)) expression else WHOLE_TEXT)
    return { text -> if (regex.isGlobal) null else regex.findAll(text).firstOrNull()?.toObject() }
}

private fun RegexMatch.toObject(): JsonObject? =
    named.ifEmpty { null }?.let { parts -> JsonObject(parts.mapValues { (_, part) -> JsonPrimitive(part) }) }
