package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

/**
 * A place in a text where Grafana puts the value of a variable, for example `$job` or `${job:regex}`.
 * Ported from `packages/scenes/src/variables/constants.ts` of Grafana Scenes 9.3.0 (Apache-2.0).
 */
internal data class Reference(
    val name: String,
    val path: FieldPath?,
    val format: String?,
)

// Android reads other letters for \w than Grafana.
private const val WORD = "[A-Za-z0-9_]+"

// The possessive repeat reads a very long path without a recursion, and its limit keeps the stack of Android small.
private val REFERENCE =
    Regex(
        """\$($WORD)|\[\[($WORD?)(?::($WORD))?\]\]|""" +
            """\$\{($WORD)((?:\.[^:^\{\}\[\]]+|\["[^"]*"\]|\['[^']*'\]|\[[^\]"']*\]){0,9999}+)(?::([^\}]+))?\}""",
    )
private val PATH_PART = Regex("""\["([^"]*)"\]|\['([^']*)'\]|\[([^\]"']*)\]|([^.\[\]]+)""")
private const val BARE_NAME = 1
private const val BRACKET_NAME = 2
private const val BRACKET_FORMAT = 3
private const val BRACE_NAME = 4
private const val BRACE_PATH = 5
private const val BRACE_FORMAT = 6

internal fun referencesIn(text: String): List<Reference> = REFERENCE.findAll(text).map { it.toReference() }.toList()

internal fun namesIn(text: String): Set<String> = referencesIn(text).mapTo(mutableSetOf()) { it.name }

/** The number of signs of the reference that starts at the [index], or null if there is none. */
internal fun referenceLength(
    text: String,
    index: Int,
): Int? = REFERENCE.matchAt(text, index)?.run { value.length }

/** Reads the text one time, so a reference in a value stays as it is. A reference also stays if [value] gives null. */
internal fun replaceReferences(
    text: String,
    value: (Reference) -> String?,
): String = REFERENCE.replace(text) { match -> value(match.toReference()) ?: match.value }

private fun MatchResult.toReference() =
    Reference(
        name = listOf(BARE_NAME, BRACKET_NAME, BRACE_NAME).firstNotNullOf(::part),
        path = part(BRACE_PATH)?.ifEmpty { null }?.let(::pathOf),
        format = part(BRACKET_FORMAT) ?: part(BRACE_FORMAT),
    )

private fun pathOf(text: String) =
    FieldPath(
        parts = PATH_PART.findAll(text).map { it.groupValues.drop(1).joinToString("") }.toList(),
        hasBracket = text.startsWith('['),
    )

private fun MatchResult.part(group: Int): String? = groups[group]?.value
