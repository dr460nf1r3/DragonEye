package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.Clock
import java.time.LocalDate

private const val EXCEPTIONS = "architecture-tests/screens-without-image"
private val EXCEPTION = Regex("""(\w+) # until (\d{4}-\d{2}-\d{2}), .+""")

/**
 * What a user sees as a place of its own: a screen, a sheet or a dialog of a feature or of an app.
 *
 * A private composable belongs to the one that calls it. `core:ui` and `core:chart` have the shared parts, whose tests
 * show several of them in one image. An image test cannot draw each window, so an image of its content from the same
 * package counts too.
 */
class ScreenTest {
    private val composables =
        (filesIn(":feature:") + filesIn(":app") + filesIn(":wear:app"))
            .flatMap { it.functions() }
            .filter { it.isComposable() && !it.hasPrivateModifier }
            .associateWith { it.calls() }
    private val screens = composables.keys.filter { it.name.endsWith("Screen") }
    private val windows =
        composables.filter { (function, calls) -> function.isWindow() || calls.any(WINDOWS::contains) }.keys
    private val imageTests =
        Konsist
            .scopeFromTest()
            .files
            .filter { it.name.endsWith("ScreenshotTest") }
    private val exceptions =
        File(Konsist.projectRootPath, EXCEPTIONS).readLines().filterNot { it.isBlank() || it.startsWith("#") }

    @Test
    fun `each destination shows a screen`() {
        val entries = filesIn(":feature:").filter { "/navigation/" in it.projectPath }
        val routes = entries.flatMap { ENTRY.findAll(it.text) }.map { it.groupValues[1] }
        assertTrue("Konsist found no destination", routes.isNotEmpty())
        val withScreen = composables.filterValues { calls -> calls.any { it.endsWith("Screen") } }.keys.map { it.name }
        val correction = "Let the entry call a Route that gives the state to a composable with the suffix Screen"
        assertEquals(correction, emptyList<String>(), routes - withScreen.toSet())
    }

    @Test
    fun `each screen has a preview`() {
        assertTrue("Konsist found no screen", screens.isNotEmpty())
        screens.assertNone("Add a preview with the suffix Preview") { !it.hasPreview() }
    }

    @Test
    fun `each screen, sheet and dialog has a screenshot test`() {
        assertTrue("Konsist found no sheet and no dialog", windows.isNotEmpty())
        val excepted = exceptions.map { it.substringBefore(" ") }
        val missing =
            (
                screens.filterNot { it.hasImage() } +
                    (windows - screens).filterNot { it.hasImage() || it.hasImageOfContent() }
            ).map { it.name }
        val correction = "Add a test with the suffix ScreenshotTest that shows it, or its content"
        assertEquals(correction, emptyList<String>(), missing - excepted.toSet())
        assertEquals("It has an image. Remove it from $EXCEPTIONS", emptyList<String>(), excepted - missing.toSet())
    }

    @Test
    fun `each exception has a reason and a date that is not over`() {
        val today = LocalDate.now(Clock.systemUTC())
        val expired =
            exceptions.filterNot { line ->
                EXCEPTION.matchEntire(line)?.let { LocalDate.parse(it.groupValues[2]) >= today } ?: false
            }
        val correction = "Add the image, or write the line as: Name # until YYYY-MM-DD, reason"
        assertEquals(correction, emptyList<String>(), expired)
    }

    private fun KoFunctionDeclaration.isWindow() = name.endsWith("Sheet") || name.endsWith("Dialog")

    private fun KoFunctionDeclaration.isComposable(): Boolean = annotations.any { it.name == "Composable" }

    private fun KoFunctionDeclaration.calls(): Set<String> {
        val parts = containingFile.functions().filter { it.isComposable() && it.hasPrivateModifier }
        val names = namesCalledIn(this).toMutableSet()
        val open = ArrayDeque(names)
        while (open.isNotEmpty()) {
            val called = open.removeFirst()
            open += parts.filter { it.name == called }.flatMapTo(mutableSetOf(), ::namesCalledIn).filter(names::add)
        }
        return names
    }

    private fun namesCalledIn(function: KoFunctionDeclaration): Set<String> =
        CALL.findAll(function.text.substringAfter(function.name)).mapTo(mutableSetOf()) { it.value }

    private fun KoFunctionDeclaration.hasImage(): Boolean =
        imageTests.any { it.name == "${name}ScreenshotTest" || it.text.calls(name) }

    private fun KoFunctionDeclaration.hasImageOfContent(): Boolean {
        val content = composables.keys.filter { it.packagee?.name == packagee?.name }.map { it.name }
        return composables.getValue(this).intersect(content.toSet()).any { part ->
            imageTests.any { it.text.calls(part) }
        }
    }

    private fun String.calls(name: String) = Regex("""\b$name\s*[({]""").containsMatchIn(this)

    private fun KoFunctionDeclaration.hasPreview(): Boolean =
        containingFile.functions().any { function ->
            function.name == "${name}Preview" && function.annotations.any { it.name.startsWith("Preview") }
        }

    private companion object {
        /** The argument of an entry can have a composable too, for example the text next to a list on a tablet. */
        const val ARGUMENTS = """(?:\((?:[^()]|\((?:[^()]|\([^()]*\))*\))*\))?"""
        val ENTRY = Regex("""\bentry<\w+>$ARGUMENTS\s*\{[\s\S]*?\b([A-Z]\w*)\(""")
        val CALL = Regex("""\b[A-Z]\w*(?=\s*[({])""")

        /** The composables that open a window over the screen. */
        val WINDOWS =
            setOf(
                "AlertDialog",
                "BasicAlertDialog",
                "ChoiceSheet",
                "DatePickerDialog",
                "Dialog",
                "ModalBottomSheet",
                "TimePickerDialog",
            )
    }
}
