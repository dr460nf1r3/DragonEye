package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

private val COMPLETE_FOLDERS = setOf("values-de")
private val WEBLATE_FILE = Regex(""".+/src/main/res/values/strings(_\w+)?\.xml""")
private val ARGUMENT = Regex("""%\d+\$[a-z]""")

/**
 * Each text exists in each complete language, and no translation can stop the app or show an empty place.
 *
 * Android Lint only compares the languages that a module already has, so it says nothing about a module without any
 * translation. The languages that Weblate brings can have gaps. They can also have more quantities than English, and
 * one of them can leave out the number.
 */
class TranslationTest {
    private val resources =
        File(Konsist.projectRootPath)
            .walkTopDown()
            .onEnter { it.name != "build" && !it.name.startsWith(".") }
            .filter { it.isDirectory && it.name == "res" && argumentsByText(it, "values").isNotEmpty() }
            .toList()

    @Test
    fun `each text has a translation with the same arguments and quantities`() {
        assertTrue("There are modules with texts", resources.isNotEmpty())
        val problems =
            resources.flatMap { module ->
                val original = argumentsByText(module, "values")
                COMPLETE_FOLDERS.flatMap { differences(original, argumentsByText(module, it), it) }
            }

        assertEquals("Translate each text, and give it the same arguments", emptyList<String>(), problems)
    }

    @Test
    fun `a translation from Weblate has the arguments of the original`() {
        val problems =
            resources.flatMap { module ->
                val original = argumentsByText(module, "values")
                module.translations().filterNot { it.name in COMPLETE_FOLDERS }.flatMap { folder ->
                    argumentsByText(module, folder.name)
                        .filterNot { (name, arguments) -> original.permits(name, arguments) }
                        .map { (name, arguments) -> "${folder.pathInProject}: $name has $arguments" }
                }
            }

        assertEquals(
            "Correct the text in Weblate, or remove it if the English one has other arguments now or is gone",
            emptyList<String>(),
            problems,
        )
    }

    @Test
    fun `no translation is empty`() {
        val problems =
            resources.flatMap { it.translations() }.flatMap { folder ->
                val empty = textsToTranslate(folder).filter { (_, text) -> text.isBlank() }
                empty.map { (name) -> "${folder.pathInProject}: $name" }
            }

        assertEquals("Remove the text, and the app shows the English one", emptyList<String>(), problems)
    }

    @Test
    fun `Weblate finds each file with a text`() {
        val problems =
            resources
                .asSequence()
                .flatMap { File(it, "values").xmlFiles() }
                .filter { textsToTranslate(it).isNotEmpty() }
                .map { it.pathInProject }
                .filterNot(WEBLATE_FILE::matches)
                .toList()

        assertEquals("Move the texts to src/main and to a file strings_<part>.xml", emptyList<String>(), problems)
    }

    private fun differences(
        original: Map<String, Set<String>>,
        translated: Map<String, Set<String>>,
        folder: String,
    ): List<String> =
        (original.keys + translated.keys)
            .filter { original[it] != translated[it] }
            .map { "$folder of $it has ${translated[it]} and the original has ${original[it]}" }

    private fun Map<String, Set<String>>.permits(
        name: String,
        arguments: Set<String>,
    ): Boolean {
        if (arguments == this[name]) return true
        val other = this["${name.substringBeforeLast('.')}.other"]
        return '.' in name && !name.endsWith(".other") && other != null && other.containsAll(arguments)
    }

    private fun File.translations(): List<File> =
        listFiles { file -> file.name.startsWith("values-") }.orEmpty().sortedBy { it.name }

    private fun argumentsByText(
        resources: File,
        folder: String,
    ): Map<String, Set<String>> =
        textsToTranslate(File(resources, folder)).associate { (name, text) ->
            name to ARGUMENT.findAll(text).mapTo(mutableSetOf()) { it.value }
        }

    private fun textsToTranslate(source: File): List<Pair<String, String>> =
        (if (source.isFile) listOf(source) else source.xmlFiles())
            .asSequence()
            .flatMap(::elementsOf)
            .filter { it.getAttribute("translatable") != "false" }
            .flatMap { it.texts() }
            .toList()

    private fun File.xmlFiles(): List<File> = listFiles { file -> file.extension == "xml" }.orEmpty().toList()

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
