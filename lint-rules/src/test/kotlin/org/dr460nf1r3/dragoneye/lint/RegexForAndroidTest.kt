package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import org.junit.Test

private const val QUOTES = "\"\"\""

class RegexForAndroidTest {
    private val rule = RegexForAndroid(Config.empty)

    @Test
    fun `finds a bracket or a brace that is not escaped`() {
        finds("""\$\{name}""", correction = """Escape the brace: \}""")
        finds("""a{b\}""", correction = """Escape the brace: \{""")
        finds("""\[a]""", correction = """Escape the bracket: \]""")
    }

    @Test
    fun `finds a bracket or a brace that is not escaped in a set`() {
        finds("[^}]", correction = """Escape the brace: \}""")
        finds("[{]", correction = """Escape the brace: \{""")
        finds("""[a[b\]]""", correction = """Escape the bracket: \[""")
        finds("[^]a]", correction = """Escape the bracket: \]""")
        finds("[]a]", correction = """Escape the bracket: \]""")
    }

    @Test
    fun `finds an operator of a set`() {
        finds("[a-z&&b]", correction = """Escape the sign: \&""")
        finds("[!--/]", correction = """Escape the hyphen: \-""")
        finds("[:alpha:]", correction = """Escape the colon: \:""")
    }

    @Test
    fun `finds a class with other characters on Android`() {
        finds("""\d+""", correction = "Write [0-9]")
        finds("""\D+""", correction = "Write [^0-9]")
        finds("""[\w-]+""", correction = "Write [A-Za-z0-9_]")
        finds("""\W+""", correction = "Write [^A-Za-z0-9_]")
        finds("""\s""", correction = """Write [ \t\r\n]""")
        finds("""\S""", correction = """Write [^ \t\r\n]""")
        finds("""\h""", correction = """Write [ \t]""")
        finds("""a\b""", correction = "Write (?![A-Za-z0-9_])")
        finds("""\p{Alpha}""", correction = "Write the characters")
        finds("""\p{L1}""", correction = "Write the characters")
        finds("""\pL""", correction = "Write the characters")
        finds("""\ca""", correction = "Write the code of the character")
    }

    @Test
    fun `finds a construct that Android refuses`() {
        finds("a{2}{3}", correction = "Put the first quantifier in a group")
        finds("a+{3}", correction = "Put the first quantifier in a group")
        finds("(?<=a+)b", correction = "Give the look-behind a limit")
        finds("(?<!(?:a|b{2,}))b", correction = "Give the look-behind a limit")
        finds("(?=a)*b", correction = "Remove the quantifier")
        finds("""\A*b""", correction = "Remove the quantifier")
        finds("^+b", correction = "Remove the quantifier")
        finds("{2}b", correction = """Escape the brace: \{""")
        finds("(?:a|{2})b", correction = """Escape the brace: \{""")
        finds("(?<name>{2})b", correction = """Escape the brace: \{""")
        finds("a(?s){2}", correction = """Escape the brace: \{""")
        finds("({2})b", correction = """Escape the brace: \{""")
        finds("""(a)\2""", correction = "Refer to a group that exists")
    }

    @Test
    fun `finds a flag that Android does not have or reads in another way`() {
        finds("(?U)a", correction = "Remove the flag")
        finds("(?i)a", correction = "RegexOption.IGNORE_CASE")
        rule.assertFinds(
            """val name = Regex("a", RegexOption.CANON_EQ)""",
            """val name = Pattern.compile("a", Pattern.CANON_EQ)""",
            """val name = Pattern.compile("a", Pattern.UNICODE_CHARACTER_CLASS)""",
            correction = "Remove the flag",
        )
        rule.assertFinds(
            """val name = Pattern.compile("a", Pattern.CASE_INSENSITIVE)""",
            correction = "RegexOption.IGNORE_CASE",
        )
    }

    @Test
    fun `accepts what both engines read in the same way`() {
        accepts("a{3}b{1,}c{1,3}d{2}?e++f*?")
        accepts("(?:a{2}){3}")
        accepts("""[\p{Cc}\p{L}\P{Lu}\u200E\u202A-\u202E]""")
        accepts("""\$\{([^:\}]+)\}|\[\[[^\]\[\{]+\]\]""")
        accepts("""[A-Za-z0-9_.-]+[+*-][&a][a:]""")
        accepts("""(?<![A-Za-z0-9_])_(?!b+)(?<=a{1,3})(?=c*)(?<name>d+)\k<name>""")
        accepts("""\Qa}b\E\x{61}\cA\\\{\.\R\v\n""")
        accepts("""(a)(b)\2\1""")
    }

    @Test
    fun `reads each form of a string`() {
        rule.assertFinds(
            """val name = Regex("\\{a}")""",
            "val name = Regex($QUOTES\\\$\\{a}$QUOTES)",
            "val name = Regex($$$QUOTES\\\$\\{a}$QUOTES)",
            """val name = Regex("\\{" + "a}")""",
            """val name = Regex(("\\{a" + "}"), RegexOption.MULTILINE)""",
            """val name = Regex(options = setOf(), pattern = "\\{a}")""",
            """val name = "\\{a}".toRegex()""",
            """val name = "\\{a}".toPattern()""",
            """val name = Pattern.compile("\\{a}")""",
            """val name = java.util.regex.Pattern.compile("\\{a}")""",
            """val name = Pattern.matches("\\{a}", text)""",
            """val name = Regex("a\u007D")""",
            """val name = Regex("LITERAL}")""",
            correction = """Escape the brace: \}""",
        )
    }

    @Test
    fun `reads a constant of the same file`() {
        rule.assertFinds(
            $$"""private const val END = "}"; val name = Regex("a$END")""",
            """val name = Regex(PATTERN); private const val PATTERN = "a" + "}" """,
            correction = """Escape the brace: \}""",
        )
        rule.assertAccepts($$"""private const val COUNT = 3; val name = Regex("a{${COUNT}}")""")
    }

    @Test
    fun `names each correction once`() {
        rule.assertFinds(
            """val name = Regex("[}]a}\\d")""",
            correction = """Escape the brace: \}. Write [0-9] instead of \d.""",
        )
    }

    @Test
    fun `finds a pattern of a server without an answer to a wrong one`() {
        rule.assertFinds(
            "fun find(text: String) = Regex(text)",
            $$"""fun find(text: String) = Regex("^$text$")""",
            $$"""fun find(text: String) = Regex("^${text.trim()}$")""",
            "fun find(text: String) = text.toRegex()",
            "fun find(text: String) = Pattern.compile(text)",
            $$"""fun find(text: String) { val text = "a$text"; Regex(text) }""",
            "fun find(text: String) = try { 1 } catch (_: PatternSyntaxException) { Regex(text) }",
            "fun find(text: String) = try { Regex(text) } catch (_: IOException) { null }",
            correction = "Catch PatternSyntaxException",
        )
    }

    @Test
    fun `accepts a variable part that cannot fail`() {
        rule.assertAccepts(
            "fun find(text: String) = try { Regex(text) } catch (_: PatternSyntaxException) { null }",
            "fun find(text: String) = try { Regex(text) } catch (_: IllegalArgumentException) { null }",
            $$"""fun find(text: String) = Regex("^${Regex.escape(text)}$")""",
            """fun find(text: String) = Regex("^" + Pattern.quote(text))""",
            $$"""val steps = Regex("(?:${STEP.pattern})+")""",
        )
    }

    @Test
    fun `finds a mistake in the constant part of a variable pattern`() {
        rule.assertFinds($$"""val steps = Regex("\\{${STEP.pattern}}")""", correction = """Escape the brace: \}""")
    }

    @Test
    fun `accepts a pattern that no engine of the platform reads`() {
        rule.assertAccepts(
            "import com.google.re2j.Pattern\nfun find(text: String) = Pattern.compile(text)",
            """val name = Regex("a}", RegexOption.LITERAL)""",
            """val name = Pattern.compile("a}", Pattern.LITERAL)""",
            """val name = file.compile("a}")""",
        )
    }

    private fun finds(
        pattern: String,
        correction: String,
    ) = rule.assertFinds("val name = Regex($QUOTES$pattern$QUOTES)", correction = correction)

    private fun accepts(pattern: String) = rule.assertAccepts("val name = Regex($QUOTES$pattern$QUOTES)")
}
