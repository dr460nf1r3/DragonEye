package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

private const val HEADING = "## "
private val LICENCE = Regex("""\b(AGPL-3\.0-only|Apache-2\.0|MIT)\b""")

private val ORIGIN = Regex("""\bported from [^()]*(?:\(([^()]*)\))?""", RegexOption.IGNORE_CASE)
private val LINE_START = Regex("""\n\s*(\*|//)?\s*""")
private val LISTED_ICON = Regex("""^- `([^`]+/res/drawable/[^`]+\.xml)`""")
private val OWN_DRAWING = Regex("""^\| `([^`]+/res/drawable/[^`]+\.xml)`""")
private val LISTED_FILE = Regex("""^\| `([^`]+\.kt)`""")

/**
 * The licences of Grafana and uPlot ask the project to say which code is theirs.
 *
 * An origin in a KDoc has the form "Ported from path of project version (licence)" and can have line breaks. One file
 * can have two origins, so the tests compare pairs of a file and a licence.
 */
class NoticeTest {
    private val listed = Konsist.projectRootPath.let { root -> listedFiles(File(root, "NOTICE.md").readLines()) }

    @Test
    fun `NOTICE lists each ported file under its licence`() {
        val missing = portedFiles() - listed
        assertEquals("Add these files to NOTICE.md, below the heading of the licence", emptySet<Any>(), missing)
    }

    @Test
    fun `NOTICE lists no other file`() {
        val stale = listed - portedFiles()
        assertEquals("Remove these files from NOTICE.md, or correct their KDoc", emptySet<Any>(), stale)
    }

    /** A drawable has no KDoc, so NOTICE says of each one whether it is from Material Symbols or drawn for this app. */
    @Test
    fun `NOTICE lists each drawable one time`() {
        val lines = File(Konsist.projectRootPath, "NOTICE.md").readLines()
        val icons = lines.mapNotNull { LISTED_ICON.find(it)?.run { groupValues[1] } }
        val drawings = lines.mapNotNull { OWN_DRAWING.find(it)?.run { groupValues[1] } }

        assertEquals("The drawables in the modules and in NOTICE.md", drawables(), (icons + drawings).sorted())
    }

    private fun drawables(): List<String> {
        val root = File(Konsist.projectRootPath)
        return root
            .walk()
            .onEnter { it.name != "build" && !it.name.startsWith(".") }
            .filter { it.isFile && it.parentFile.endsWith("src/main/res/drawable") }
            .map { it.toRelativeString(root) }
            .sorted()
            .toList()
    }

    private fun portedFiles(): Set<Pair<String, String>> =
        Konsist
            .scopeFromProject()
            .files
            .filterNot { it.name == "NoticeTest" }
            .flatMapTo(mutableSetOf()) { file ->
                ORIGIN.findAll(file.text.replace(LINE_START, " ")).map { origin ->
                    file.projectPath.removePrefix("/") to origin.groupValues[1]
                }
            }

    private fun listedFiles(lines: List<String>): Set<Pair<String, String>> {
        var licence = ""
        return lines.mapNotNullTo(mutableSetOf()) { line ->
            if (line.startsWith(HEADING)) licence = LICENCE.find(line)?.value.orEmpty()
            LISTED_FILE.find(line)?.let { it.groupValues[1] to licence }
        }
    }
}
