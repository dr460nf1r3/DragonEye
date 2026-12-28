package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.junit.Assert.assertEquals
import org.junit.Test

/** Ported from `packages/scenes/src/variables/constants.test.ts` of Grafana Scenes 9.3.0 (Apache-2.0). */
class ReferenceTest {
    @Test
    fun `reads each form`() {
        val expected =
            mapOf(
                "\$var" to Reference("var", null, null),
                "[[var]]" to Reference("var", null, null),
                "[[var:fmt]]" to Reference("var", null, "fmt"),
                "\${var}" to Reference("var", null, null),
                "\${var.field}" to Reference("var", dots("field"), null),
                "\${var.1}" to Reference("var", dots("1"), null),
                "\${var.a.b}" to Reference("var", dots("a", "b"), null),
                "\${filters[\"env\"]}" to Reference("filters", brackets("env"), null),
                "\${filters['env']}" to Reference("filters", brackets("env"), null),
                "\${filters[\"a.b c\"]}" to Reference("filters", brackets("a.b c"), null),
                "\${filters[\"env\"].operator}" to Reference("filters", brackets("env", "operator"), null),
                "\${filters[\"env\"]:json}" to Reference("filters", brackets("env"), "json"),
                $$"""${filters["a"]["b"]}""" to Reference("filters", brackets("a", "b"), null),
                "\${__data.fields[1]}" to Reference("__data", dots("fields", "1"), null),
                "\${__data.fields[\"CoolNumber\"].text}" to
                    Reference("__data", dots("fields", "CoolNumber", "text"), null),
                "\${var:date:YYYY-MM}" to Reference("var", null, "date:YYYY-MM"),
            )

        assertEquals(expected, expected.mapValues { (text, _) -> referencesIn(text).single() })
    }

    /** Grafana reads ASCII letters only. The test cannot see a pattern that is wrong on Android alone. */
    @Test
    fun `another letter ends a name`() {
        assertEquals(listOf(Reference("job", null, null)), referencesIn("\$jobä \${jobä} [[jobä]]"))
    }

    /** The regular expressions of Android stop the app if a repeat needs too much memory. */
    @Test
    fun `a path without an end is no reference`() {
        assertEquals(emptyList<Reference>(), referencesIn("\${filters" + "[1]".repeat(LONG * LONG) + "}"))
    }

    @Test
    fun `reads a very long path`() {
        val text = "\${filters" + "[\"x\"]".repeat(LONG) + ".y".repeat(LONG) + "}"

        assertEquals(
            2 * LONG,
            referencesIn(text)
                .single()
                .path
                ?.run { parts.size },
        )
        assertEquals(emptyList<Reference>(), referencesIn(text.dropLast(1)))
    }

    private fun dots(vararg parts: String) = FieldPath(parts.toList(), hasBracket = false)

    private fun brackets(vararg parts: String) = FieldPath(parts.toList(), hasBracket = true)

    private companion object {
        const val LONG = 2_000
    }
}
