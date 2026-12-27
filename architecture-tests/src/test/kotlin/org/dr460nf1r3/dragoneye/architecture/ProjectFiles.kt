package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.provider.KoNameProvider
import org.junit.Assert.assertEquals
import java.io.File

private const val BASE_PACKAGE = "org.dr460nf1r3.dragoneye"

/** Has its own login, so a data module can test against the stack without `core:auth`. */
internal const val TEST_STACK = ":testing:stack"

/** A service of its own, which checks its own secrets and asks Alertmanager directly. */
internal const val RELAY = ":relay"

private val BUILD_TOOLS = setOf(":build-logic", ":lint-rules")

/** The source of the app. The rules of the specification are not about the build tools. */
internal val productionFiles: List<KoFileDeclaration> =
    Konsist.scopeFromProduction().files.filterNot { it.gradlePath in BUILD_TOOLS }

/** The lines of the build script of each module. */
internal val buildScripts: Map<String, List<String>> by lazy {
    val root = File(Konsist.projectRootPath)
    root
        .walk()
        .onEnter { it.name !in setOf("build", "src", "build-logic") && !it.name.startsWith(".") }
        .filter { it.name == "build.gradle.kts" }
        .associate { file ->
            ":${file.parentFile.relativeTo(root).invariantSeparatorsPath.replace(oldChar = '/', newChar = ':')}" to
                file.readLines()
        }
}

/** The drawables of all modules, sorted by their path. */
internal val drawables: List<File> by lazy {
    File(Konsist.projectRootPath)
        .walk()
        .onEnter { it.name != "build" && !it.name.startsWith(".") }
        .filter { it.isFile && it.parentFile.endsWith("src/main/res/drawable") }
        .sortedBy { it.pathInProject }
        .toList()
}

internal val File.pathInProject: String get() = toRelativeString(File(Konsist.projectRootPath))

/** The module path in the form of Gradle, for example `:core:ui`. */
internal val KoFileDeclaration.gradlePath: String
    get() = projectPath.substringBefore("/src/").split("/").joinToString(":")

/** The start of each package name in the module. */
internal val KoFileDeclaration.modulePackage: String
    get() = (BASE_PACKAGE + gradlePath.removePrefix(":app")).split(":").joinToString(".")

internal fun KoFileDeclaration.importsAnyOf(vararg prefixes: String): Boolean =
    imports.any { import -> prefixes.any(import.name::startsWith) }

internal fun filesIn(modules: String): List<KoFileDeclaration> =
    productionFiles.filter { it.gradlePath.startsWith(modules) }

/** Fails with the names of the declarations that need the [correction]. */
internal fun <T : KoNameProvider> List<T>.assertNone(
    correction: String,
    isForbidden: (T) -> Boolean,
) = assertEquals(correction, emptyList<String>(), filter(isForbidden).map { it.name })
