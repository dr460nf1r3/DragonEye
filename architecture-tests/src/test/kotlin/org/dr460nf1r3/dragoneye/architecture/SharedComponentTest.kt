package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

private const val DETEKT = "config/detekt/detekt.yml"

/** The rule `UnsharedComponent` finds each direct use of Material. It cannot find an exception that nobody needs. */
class SharedComponentTest {
    @Test
    fun `each exception of a direct component is necessary`() {
        val uses =
            productionFiles.flatMap { file ->
                val path = "${file.gradlePath.drop(1).replace(oldChar = ':', newChar = '/')}/${file.name}.kt"
                file.imports.map { "$path: ${it.name.substringAfterLast('.')}" }
            }
        val exceptions = exceptionsIn(File(Konsist.projectRootPath, DETEKT).readText()).toList()
        assertTrue("Found no exception", exceptions.isNotEmpty())
        assertEquals("Remove it from UnsharedComponent in $DETEKT", emptyList<String>(), exceptions - uses.toSet())
    }

    private fun exceptionsIn(config: String): Sequence<String> =
        EXCEPTION.findAll(config).flatMap { match ->
            val (file, names) = match.destructured
            names.split(", ").map { "$file: $it" }
        }

    private companion object {
        val EXCEPTION = Regex("""- "([\w/]+\.kt): ([^"]+)"""")
    }
}
