package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration
import org.junit.Test

/** The conventions of section 4.5 of the specification that detekt cannot see. */
class ConventionTest {
    @Test
    fun `a class does not expose a flow that others can change`() {
        productionFiles
            .asSequence()
            .filterNot { it.gradlePath.startsWith(":testing:") }
            .flatMap { it.classes() }
            .flatMap { it.properties() }
            .filterNot { it.hasPrivateModifier }
            .toList()
            .assertNone("Expose a StateFlow, and keep the MutableStateFlow in a private property") { property ->
                MUTABLE_FLOW.containsMatchIn(property.text.substringBefore("get()"))
            }
    }

    @Test
    fun `core and data report an error as a value`() {
        (filesIn(":core:") + filesIn(":data:"))
            .flatMap { it.functions(includeNested = true) }
            .filter { it.hasPublicModifier }
            .assertNone("Return Outcome or a sealed type, so the caller must handle the error") { it.hidesError() }
    }

    @Test
    fun `a test lets the main thread run while it waits`() {
        Konsist
            .scopeFromTest()
            .files
            .assertNone("Use waitFor of testing:screens, because waitUntil does not let the main thread run") { file ->
                WAIT_OF_COMPOSE.containsMatchIn(file.text)
            }
    }

    @Test
    fun `a helper of the tests waits longer than the default of Compose`() {
        filesIn(":testing:")
            .assertNone("Give waitUntil the limit LONGEST_WAIT_MILLIS, because one second is too short") {
                WAIT_WITHOUT_LIMIT.containsMatchIn(it.text)
            }
    }

    private fun KoFunctionDeclaration.hidesError(): Boolean =
        annotations.any { it.name == "Throws" } || returnType?.text.orEmpty().startsWith("Result<")

    private companion object {
        val WAIT_OF_COMPOSE = Regex("""\bwaitUntil\s*[({]""")
        val WAIT_WITHOUT_LIMIT = Regex("""\bwaitUntil\s*\{""")
        val MUTABLE_FLOW =
            Regex("""\b(MutableStateFlow|MutableSharedFlow|getMutableStateFlow)\b(?!.*\.as(State|Shared)Flow)""")
    }
}
