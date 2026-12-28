package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

private val LANGUAGES = listOf("de")
private val ARGUMENT = Regex("""%\d+\$[a-z]""")

/**
 * Each text exists in each language of the app.
 *
 * Android Lint only compares the languages that a module already has, so it says nothing about a module without any
 * translation.
 */
class TranslationTest {
    private val modules =
        File(Konsist.projectRootPath)
            .walkTopDown()
            .onEnter { it.name != "build" && !it.name.startsWith(".") }
            .filter { it.isDirectory && it.endsWith("src/main/res") && argumentsByText(it, "values").isNotEmpty() }
            .toList()

    @Test
    fun `each text has a translation with the same arguments and quantities`() {
        assertTrue("There are modules with texts", modules.isNotEmpty())
        val problems =
            modules.flatMap { module ->
                val original = argumentsByText(module, "values")
                LANGUAGES.flatMap { language ->
                    differences(original, argumentsByText(module, "values-$language"), language)
                }
            }

        assertEquals("Translate each text, and give it the same arguments", emptyList<String>(), problems)
    }

    private fun differences(
        original: Map<String, Set<String>>,
        translated: Map<String, Set<String>>,
        language: String,
    ): List<String> =
        (original.keys + translated.keys)
            .filter { original[it] != translated[it] }
            .map { "$language of $it has ${translated[it]} and the original has ${original[it]}" }

    private fun argumentsByText(
        module: File,
        folder: String,
    ): Map<String, Set<String>> =
        File(module, folder)
            .listFiles { file -> file.extension == "xml" }
            .orEmpty()
            .asSequence()
            .flatMap(::elementsOf)
            .filter { it.getAttribute("translatable") != "false" }
            .flatMap { it.texts() }
            .associate { (name, text) -> name to ARGUMENT.findAll(text).mapTo(mutableSetOf()) { it.value } }

    private fun Element.texts(): List<Pair<String, String>> =
        when (tagName) {
            "string" -> listOf(getAttribute("name") to textContent)
            "plurals" -> children().map { "${getAttribute("name")}.${it.getAttribute("quantity")}" to it.textContent }
            else -> emptyList()
        }

    private fun elementsOf(file: File): List<Element> =
        DocumentBuilderFactory
            .newInstance()
            .newDocumentBuilder()
            .parse(file)
            .documentElement
            .children()

    private fun Element.children(): List<Element> =
        List(childNodes.length, childNodes::item).filterIsInstance<Element>()
}
