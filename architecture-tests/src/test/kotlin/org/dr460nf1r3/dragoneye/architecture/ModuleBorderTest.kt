package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import org.junit.Assert.assertTrue
import org.junit.Test

/** The import rules find a module by its package, so the package must follow the module. */
class ModuleBorderTest {
    @Test
    fun `the package of a file starts with its module`() {
        assertTrue("Konsist found no source file", productionFiles.isNotEmpty())
        productionFiles.assertNone("Move the file to the package of its module") { file ->
            val name = file.packagee?.name.orEmpty()
            name != file.modulePackage && !name.startsWith("${file.modulePackage}.")
        }
    }

    @Test
    fun `a feature module does not depend on another feature module`() {
        filesIn(":feature:").assertNone("Move the shared part to a core module") { file ->
            file.imports.any { it.name.startsWith(FEATURES) && !it.name.startsWith("${file.modulePackage}.") }
        }
    }

    @Test
    fun `a feature does not build a row that wraps`() {
        filesIn(":feature:").assertNone("Use ChipRow of core:ui, which has the same visible gap in both directions") {
            it.importsAnyOf("androidx.compose.foundation.layout.FlowRow")
        }
    }

    /** One APK must not have the Material library of the phone and the one of the watch. */
    @Test
    fun `the watch and what it shares with the phone do not use the Material library of the phone`() {
        val shared = filesIn(":core:look") + filesIn(":core:wear") + filesIn(":wear:")
        shared.assertNone("Give the colours as values of core:look, as SeverityPalette does") {
            it.importsAnyOf("androidx.compose.material3.", "org.dr460nf1r3.dragoneye.core.ui.")
        }
        filesIn(":core:look").assertNone("Use the Material library of the watch in wear:app") {
            it.importsAnyOf("androidx.wear.")
        }
    }

    /** The usual colour of this button has too little contrast on an area with a meaning. */
    @Test
    fun `a file with an area that has a meaning uses the button for it`() {
        val areas =
            productionFiles.filter { it.importsAnyOf("$CORE_UI.state.NoticeCard", "$CORE_UI.status.containerOf") }
        areas.assertNone("Use NoticeButton of core:ui, which has the colour of the text around it") {
            it.importsAnyOf("androidx.compose.material3.OutlinedButton")
        }
    }

    @Test
    fun `a data module depends on neither Compose nor a feature module`() {
        filesIn(":data:").assertNone("Return a model and draw it in the feature module") {
            it.importsAnyOf("androidx.compose.", FEATURES)
        }
    }

    @Test
    fun `the model has no Android class`() {
        filesIn(":core:model").assertNone("Use a Kotlin or Java type in core:model") {
            it.importsAnyOf("android.", "androidx.")
        }
    }

    @Test
    fun `only data and core auth use the HTTP client`() {
        productionFiles.assertNone("Call the server from a data module") {
            !it.isNetworkModule() && it.importsAnyOf("okhttp3.", "java.net.HttpURLConnection", "java.net.http.")
        }
    }

    /** The app shares only the types of `core:alerts` with the relay. */
    @Test
    fun `only the relay uses the server and the database`() {
        productionFiles.filterNot { it.gradlePath == RELAY }.assertNone("Move the code to the relay") {
            it.importsAnyOf("io.ktor.", "java.sql.")
        }
    }

    /** A write that waits for the connection would change the stack at a time that the user does not expect. */
    @Test
    fun `no work in the background changes a silence`() {
        val appFiles = productionFiles.filterNot { it.gradlePath.startsWith(":testing:") }
        val classes = appFiles.flatMap { it.classesAndInterfaces() }
        val works = classes.filter { it.name.endsWith("Worker") || it.hasAnnotationWithName("EntryPoint") }
        assertTrue("Konsist found no work", works.any { it.name.endsWith("Worker") })
        works.assertNone("Refuse the write and tell the user, because no write waits for the connection") { work ->
            WRITERS.any(work.text::contains)
        }
    }

    @Test
    fun `the app does not depend on a testing module`() {
        val appFiles = productionFiles.filterNot { it.gradlePath.startsWith(":testing:") }
        appFiles.assertNone("Use it in a test only") { it.importsAnyOf("org.dr460nf1r3.dragoneye.testing.") }
    }

    @Test
    fun `the calculations of a chart use neither Compose nor Android`() {
        val calculations = CHART_LOGIC.flatMap(::filesInPackage)
        calculations.assertNone("Draw in another package of core:chart") { it.importsAnyOf("android.", "androidx.") }
    }

    private fun filesInPackage(name: String) = productionFiles.filter { file -> file.isInPackage(name) }

    private fun KoFileDeclaration.isInPackage(name: String) = packagee?.name.orEmpty().startsWith(name)

    private fun KoFileDeclaration.isNetworkModule() = gradlePath.startsWith(":data:") || gradlePath in LOGIN_MODULES

    private companion object {
        const val CORE_UI = "org.dr460nf1r3.dragoneye.core.ui"
        const val FEATURES = "org.dr460nf1r3.dragoneye.feature."
        val WRITERS = listOf("RemoteControl", "SilenceControl", "SilenceRestore")
        val CHART_LOGIC = listOf("math", "format").map { "org.dr460nf1r3.dragoneye.core.chart.$it" }
        val LOGIN_MODULES = setOf(":core:auth", RELAY, TEST_STACK)
    }
}
