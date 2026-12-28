package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

private const val EXCEPTIONS = "wear/phone/lint.xml"

/** Each such file can turn off a check of Android Lint for a whole module. */
class LintFileTest {
    @Test
    fun `one module has exceptions for Android Lint, and only for one file of it`() {
        val files =
            File(Konsist.projectRootPath)
                .walk()
                .onEnter { it.name != "build" && !it.name.startsWith(".") }
                .filter { it.name == "lint.xml" }
                .toList()
        assertEquals("Correct the code instead", listOf(EXCEPTIONS), files.map { it.pathInProject })

        val lines = files.single().readLines().map { it.trim() }
        val rules = lines.filter { it.startsWith("<issue") || it.startsWith("<ignore") }
        assertEquals(
            "Correct the code instead",
            listOf("""<issue id="ExportedService">""", """<ignore path="src/main/AndroidManifest.xml" />"""),
            rules,
        )
    }
}
