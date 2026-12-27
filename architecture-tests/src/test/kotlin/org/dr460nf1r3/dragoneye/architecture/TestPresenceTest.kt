package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFunctionDeclaration
import org.junit.Assert.assertTrue
import org.junit.Test

class TestPresenceTest {
    private val testClasses =
        Konsist
            .scopeFromTest()
            .classes()
            .map { it.name }
            .toSet()
    private val screens =
        productionFiles.flatMap { it.functions() }.filter { it.isComposable() && it.name.endsWith("Screen") }

    @Test
    fun `each view model and each parser has a test`() {
        productionFiles.flatMap { it.classes() }.assertNone("Add a test class with the suffix Test") {
            (it.name.endsWith("ViewModel") || it.name.endsWith("Parser")) && "${it.name}Test" !in testClasses
        }
    }

    @Test
    fun `each screen has a preview`() {
        assertTrue("Konsist found no screen", screens.isNotEmpty())
        screens.assertNone("Add a preview with the suffix Preview") { !it.hasPreview() }
    }

    @Test
    fun `each screen has a screenshot test`() {
        screens.assertNone("Add a test class with the suffix ScreenshotTest") {
            "${it.name}ScreenshotTest" !in testClasses
        }
    }

    private fun KoFunctionDeclaration.isComposable(): Boolean = annotations.any { it.name == "Composable" }

    private fun KoFunctionDeclaration.hasPreview(): Boolean =
        containingFile.functions().any { function ->
            function.name == "${name}Preview" && function.annotations.any { it.name.startsWith("Preview") }
        }
}
