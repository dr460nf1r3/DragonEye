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

    private fun KoFileDeclaration.isNetworkModule() = gradlePath.startsWith(":data:") || gradlePath == ":core:auth"

    private companion object {
        const val FEATURES = "org.dr460nf1r3.dragoneye.feature."
    }
}
