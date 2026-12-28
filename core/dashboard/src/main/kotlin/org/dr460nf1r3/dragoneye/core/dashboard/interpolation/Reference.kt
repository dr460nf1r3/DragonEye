package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

/** A place in a text where Grafana puts the value of a variable, for example `$job` or `${job:regex}`. */
internal data class Reference(
    val name: String,
    /** The part after a dot, as in `${__dashboard.uid}`. */
    val path: String?,
    val format: String?,
)

private const val WORD = "[A-Za-z0-9_]+"
private val REFERENCE =
    Regex("""\$($WORD)|\[\[($WORD?)(?::($WORD))?\]\]|\$\{($WORD)(?:\.([^:\}]+))?(?::([^\}]+))?\}""")
private const val BARE_NAME = 1
private const val BRACKET_NAME = 2
private const val BRACKET_FORMAT = 3
private const val BRACE_NAME = 4
private const val BRACE_PATH = 5
private const val BRACE_FORMAT = 6

internal fun referencesIn(text: String): List<Reference> = REFERENCE.findAll(text).map { it.toReference() }.toList()

/** Reads the text one time, so a reference in a value stays as it is. A reference also stays if [value] gives null. */
internal fun replaceReferences(
    text: String,
    value: (Reference) -> String?,
): String = REFERENCE.replace(text) { match -> value(match.toReference()) ?: match.value }

private fun MatchResult.toReference() =
    Reference(
        name = listOf(BARE_NAME, BRACKET_NAME, BRACE_NAME).firstNotNullOf(::part),
        path = part(BRACE_PATH),
        format = part(BRACKET_FORMAT) ?: part(BRACE_FORMAT),
    )

private fun MatchResult.part(group: Int): String? = groups[group]?.value
