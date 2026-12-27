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
private const val TEST_COLUMN = 3
private val TEST_NAME = Regex("""`(\w+Test)`""")
private val REASON = Regex("""\w+ \w+ \w+""")

/**
 * The licences of Grafana and uPlot ask the project to say which code is theirs.
 *
 * An origin in a KDoc has the form "Ported from path of project version (licence)" and can have line breaks. One file
 * can have two origins, so the tests compare pairs of a file and a licence.
 *
 * The upstream tests are ported with the code. The third column of the tables names the tests of a ported file, and it
 * gives the reason if none of them is a port.
 */
class NoticeTest {
    private val notice = File(Konsist.projectRootPath, "NOTICE.md").readLines()
    private val listed = listedFiles(notice)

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

    @Test
    fun `each ported file has a ported test or the reason why it has none`() {
        val ported = listed.map { (path, _) -> File(path).nameWithoutExtension }
        val open =
            testCells().filterValues { cell ->
                val tests = TEST_NAME.findAll(cell).map { it.groupValues[1] }
                tests.none(ported::contains) && !REASON.containsMatchIn(cell.replace(TEST_NAME, ""))
            }
        assertEquals("Name the ported test in the third column of NOTICE.md, or the reason", emptySet<Any>(), open.keys)
    }

    @Test
    fun `NOTICE names only tests that exist`() {
        val tests = Konsist.scopeFromProject().files.mapTo(mutableSetOf()) { it.name }
        val unknown = testCells().values.flatMap { cell -> TEST_NAME.findAll(cell).map { it.groupValues[1] } } - tests
        assertEquals("Correct the third column of NOTICE.md", emptyList<Any>(), unknown)
    }

    // A file with two origins is in two tables, and each of them needs its cell.
    private fun testCells(): Map<String, String> {
        val cells =
            notice
                .mapNotNull { line -> LISTED_FILE.find(line)?.let { it.groupValues[1] to line.split('|') } }
                .filter { (path, _) -> "/src/main/" in path }
                .groupBy(
                    keySelector = { (path, _) -> path },
                    valueTransform = { (_, row) -> row.getOrElse(TEST_COLUMN) { "" }.trim() },
                )
        return cells.mapValues { (_, texts) -> if (texts.any(String::isEmpty)) "" else texts.joinToString() }
    }

    /** A drawable has no KDoc, so NOTICE says of each one whether it is from Material Symbols or drawn for this app. */
    @Test
    fun `NOTICE lists each drawable one time`() {
        val icons = notice.mapNotNull { LISTED_ICON.find(it)?.run { groupValues[1] } }
        val drawings = notice.mapNotNull { OWN_DRAWING.find(it)?.run { groupValues[1] } }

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
