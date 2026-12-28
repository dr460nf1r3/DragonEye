package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * One field has texts in different forms.
 * Ported from packages/grafana-data/src/transformations/transformers/formatString.test.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
class FormatStringTest {
    private val names =
        listOf(
            frameOf(
                texts("names", "alice", "BOB", "  charliE  ", "david frederick smith", "Emma Fakename", "", null),
            ),
        )

    @Test
    fun `writes a text in each form`() {
        val cases =
            mapOf(
                "Upper Case" to listOf("ALICE", "BOB", "  CHARLIE  ", "DAVID FREDERICK SMITH", "EMMA FAKENAME"),
                "Lower Case" to listOf("alice", "bob", "  charlie  ", "david frederick smith", "emma fakename"),
                "Sentence Case" to
                    listOf("Alice", "BOB", "  charliE  ", "David frederick smith", "Emma Fakename"),
                "Title Case" to listOf("Alice", "Bob", "  Charlie  ", "David Frederick Smith", "Emma Fakename"),
                "Pascal Case" to listOf("Alice", "Bob", "Charlie", "DavidFrederickSmith", "EmmaFakename"),
                "Camel Case" to listOf("alice", "bob", "charlie", "davidFrederickSmith", "emmaFakename"),
                "Snake Case" to listOf("alice", "bob", "__charlie__", "david_frederick_smith", "emma_fakename"),
                "Kebab Case" to listOf("alice", "bob", "--charlie--", "david-frederick-smith", "emma-fakename"),
                "Trim" to listOf("alice", "BOB", "charliE", "david frederick smith", "Emma Fakename"),
            )

        cases.forEach { (format, expected) ->
            val options = """{"stringField": "names", "outputFormat": "$format"}"""
            assertEquals(
                format,
                listOf(frameOf(texts("names", *expected.toTypedArray(), "", null))),
                names.after(ID, options = options),
            )
        }
    }

    @Test
    fun `takes a part of a text`() {
        val start = """{"stringField": "names", "outputFormat": "Substring", """
        val parts = listOf(frameOf(texts("names", "ice", "B", "cha", "vid", "ma ", "", null)))

        assertEquals(parts, names.after(ID, options = start + """"substringStart": 2, "substringEnd": 5}"""))
        assertEquals(parts, names.after(ID, options = start + """"substringStart": 5, "substringEnd": 2}"""))
    }

    @Test
    fun `another field and a form that Grafana does not have`() {
        val other = """{"stringField": "other", "outputFormat": "Upper Case"}"""

        assertEquals(names, names.after(ID, options = other))
        assertEquals(names, names.after(ID))
    }

    private companion object {
        const val ID = "formatString"
    }
}
