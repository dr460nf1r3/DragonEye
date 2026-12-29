package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

private const val ARROW = "──▶"
private const val SPECIFICATION = "docs/spec.md"
private val DECLARATION = Regex("""^\s*"?(?!test)(?:api|\w*[iI]mplementation|runtimeOnly)"?\(project\("([^"]+)"\)\)""")

private val PARTS_OF_NO_APP = setOf(":", ":architecture-tests", ":lint-rules")

/** The graph in section 4.3 of the specification is the rule, so it always shows the real modules. */
class ModuleGraphTest {
    private val permitted = Konsist.projectRootPath.let { root -> graphIn(File(root, SPECIFICATION).readText()) }
    private val files = productionFiles.filterNot { it.gradlePath.startsWith(":testing:") }
    private val modules = files.associate { it.gradlePath to it.modulePackage }

    @Test
    fun `a module uses only the modules that the specification permits`() {
        val forbidden =
            files.flatMapTo(sortedSetOf()) { file ->
                val module = file.gradlePath
                (file.usedModules() - module - permitted[module].orEmpty()).map { "$module $ARROW $it in ${file.name}" }
            }
        assertEquals("Use a port of a core module, or change section 4.3 first", emptySet<String>(), forbidden)
    }

    @Test
    fun `the graph of the specification has each module`() {
        val known = permitted.keys + permitted.values.flatten()
        val libraries = buildScripts.keys.filterNot { it.startsWith(":testing:") } - PARTS_OF_NO_APP
        val correction = "Add the module to the graph in $SPECIFICATION"
        assertEquals(correction, emptySet<String>(), modules.keys + libraries - known)
    }

    /** Hilt puts the classes of a `data` module into the app without an import, so the build scripts count too. */
    @Test
    fun `each permitted dependency is in use`() {
        val imported = files.groupBy({ it.gradlePath }) { it.usedModules() }.mapValues { (_, uses) -> uses.flatten() }
        val unused =
            permitted.flatMap { (module, others) ->
                (others - imported[module].orEmpty().toSet() - declaredBy(module)).map { "$module $ARROW $it" }
            }
        assertEquals("Remove the dependency from the graph in $SPECIFICATION", emptyList<String>(), unused)
    }

    private fun declaredBy(module: String): Set<String> =
        buildScripts[module].orEmpty().flatMapTo(mutableSetOf()) { line ->
            DECLARATION.findAll(line).map { it.groupValues[1] }
        }

    private fun KoFileDeclaration.usedModules(): Set<String> =
        imports.mapNotNullTo(mutableSetOf()) { import ->
            modules.filterValues { import.name.startsWith("$it.") }.maxByOrNull { it.value.length }?.key
        }

    // A line without an arrow is a module that needs no other one.
    private fun graphIn(text: String): Map<String, Set<String>> {
        val block = text.split("```").first { "app  " in it && ARROW in it }
        return block.trim().replace(Regex(""",\s*\n\s+"""), ", ").lines().associate { line ->
            val others = line.substringAfter(ARROW, missingDelimiterValue = "").split(",").filter(String::isNotBlank)
            ":${line.substringBefore(ARROW).trim()}" to others.mapTo(mutableSetOf()) { ":${it.trim()}" }
        }
    }
}
