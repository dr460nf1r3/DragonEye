package org.dr460nf1r3.dragoneye.lint

private const val CATEGORY = "C[cfnos]?|L[Clmotu]?|M[cen]?|N[dlo]?|P[cdefios]?|S[ckmo]?|Z[lps]?"

/** Stands for a part of a pattern that the code does not show. */
internal const val VARIABLE_PART = '\uFFFC'
private const val COUNT = "[0-9$VARIABLE_PART]+"

/** One construct of a regular expression. It has a [correction] if Android refuses it or gives it another meaning. */
internal class AndroidRegexToken(
    pattern: String,
    val role: Role = Role.NONE,
    val correction: String? = null,
) {
    private val pattern = Regex(pattern, RegexOption.DOT_MATCHES_ALL)

    fun textAt(
        text: String,
        position: Int,
    ): String? = pattern.matchAt(text, position)?.value

    enum class Role {
        NONE,

        /** Nothing before it can have a quantifier. */
        ALTERNATIVE,
        SET_START,
        SET_END,
        GROUP,
        CAPTURE,
        LOOK_AHEAD,
        LOOK_BEHIND,
        GROUP_END,

        /** Matches a text without a limit of its length. */
        UNLIMITED,
        BACK_REFERENCE,
    }

    companion object {
        private val ESCAPES =
            listOf(
                AndroidRegexToken("""\\Q.*?(?:\\E|$)"""),
                AndroidRegexToken("""\\d""", correction = """Write [0-9] instead of \d."""),
                AndroidRegexToken("""\\D""", correction = """Write [^0-9] instead of \D."""),
                AndroidRegexToken("""\\w""", correction = """Write [A-Za-z0-9_] instead of \w."""),
                AndroidRegexToken("""\\W""", correction = """Write [^A-Za-z0-9_] instead of \W."""),
                AndroidRegexToken("""\\s""", correction = """Write [ \t\r\n] instead of \s."""),
                AndroidRegexToken("""\\S""", correction = """Write [^ \t\r\n] instead of \S."""),
                AndroidRegexToken("""\\h""", correction = """Write [ \t] instead of \h."""),
                AndroidRegexToken("""\\H""", correction = """Write [^ \t] instead of \H."""),
                AndroidRegexToken(
                    """\\[bB](?:\{g\})?""",
                    correction = """Write (?![A-Za-z0-9_]) or (?<![A-Za-z0-9_]) instead of \b.""",
                ),
                AndroidRegexToken("""\\[pP]\{(?:$CATEGORY)\}"""),
                AndroidRegexToken(
                    """\\[pP](?:\{[^}]*\})?""",
                    correction = """Write the characters, or a general category such as \p{Lu}.""",
                ),
                AndroidRegexToken("""\\[xN]\{[^}]*\}"""),
                AndroidRegexToken("""\\c[A-Z]"""),
                AndroidRegexToken("""\\c""", correction = """Write the code of the character, for example \x1B."""),
                AndroidRegexToken("""\\[1-9]""", Role.BACK_REFERENCE),
                AndroidRegexToken("""\\[AGzZ](?=[*+?{])""", correction = "Remove the quantifier of the position."),
                AndroidRegexToken("""\\X""", Role.UNLIMITED),
                AndroidRegexToken("""\\."""),
            )

        val IN_SET =
            ESCAPES +
                listOf(
                    AndroidRegexToken("""\]""", Role.SET_END),
                    AndroidRegexToken("""\[""", correction = """Escape the bracket: \[."""),
                    AndroidRegexToken("""\{""", correction = """Escape the brace: \{."""),
                    AndroidRegexToken("""\}""", correction = """Escape the brace: \}."""),
                    AndroidRegexToken("&&", correction = """Escape the sign: \&."""),
                    AndroidRegexToken("--", correction = """Escape the hyphen: \-."""),
                    AndroidRegexToken("."),
                )

        val OUTSIDE_SET =
            ESCAPES +
                listOf(
                    AndroidRegexToken("""\[\^?\]""", Role.SET_START, """Escape the bracket: \]."""),
                    AndroidRegexToken("""\[:""", Role.SET_START, """Escape the colon: \:."""),
                    AndroidRegexToken("""\[\^?""", Role.SET_START),
                    AndroidRegexToken("""\|""", Role.ALTERNATIVE),
                    AndroidRegexToken("""[\^$](?=[*+?{])""", correction = "Remove the quantifier of the position."),
                    AndroidRegexToken(
                        """(?:[*+?]|\{$COUNT(?:,(?:$COUNT)?)?\})[+?]?(?=\{)""",
                        correction = "Put the first quantifier in a group: (?:a{2}){3}.",
                    ),
                    AndroidRegexToken("""(?:[*+]|\{$COUNT,\})[+?]?""", Role.UNLIMITED),
                    AndroidRegexToken("""(?:\?|\{$COUNT(?:,$COUNT)?\})[+?]?"""),
                    AndroidRegexToken("""\{""", correction = """Escape the brace: \{."""),
                    AndroidRegexToken("""\}""", correction = """Escape the brace: \}."""),
                    AndroidRegexToken("""\]""", correction = """Escape the bracket: \]."""),
                    AndroidRegexToken("""\(\?<[=!]""", Role.LOOK_BEHIND),
                    AndroidRegexToken("""\(\?<[^>]*>""", Role.CAPTURE),
                    AndroidRegexToken("""\(\?[=!]""", Role.LOOK_AHEAD),
                    AndroidRegexToken(
                        """\(\?[A-Za-z-]*U[A-Za-z-]*:?""",
                        Role.GROUP,
                        "Remove the flag U, and write the characters.",
                    ),
                    AndroidRegexToken(
                        """\(\?[A-Za-z-]*i[A-Za-z-]*:?""",
                        Role.GROUP,
                        "Use RegexOption.IGNORE_CASE instead of the flag i.",
                    ),
                    AndroidRegexToken("""\(\?[A-Za-z-]+\)""", Role.ALTERNATIVE),
                    AndroidRegexToken("""\(\?(?:>|[A-Za-z-]*:)""", Role.GROUP),
                    AndroidRegexToken("""\(""", Role.CAPTURE),
                    AndroidRegexToken("""\)""", Role.GROUP_END),
                    AndroidRegexToken("."),
                )
    }
}
