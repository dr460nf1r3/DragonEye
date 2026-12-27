package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

private const val GOOGLE_MODULE = ":push:fcm"
private val GOOGLE_LIBRARY = Regex("""com\.google\.(firebase|android\.gms|android\.play)|libs\.(firebase|play)\b""")

/** The flavor `foss` has no code of Google, so only one module can have it, and only the flavor `full` that module. */
class FlavorTest {
    private val root = File(Konsist.projectRootPath)
    private val lines: Map<String, List<String>> =
        root
            .walk()
            .onEnter { it.name !in setOf("build", "src", "build-logic") && !it.name.startsWith(".") }
            .filter { it.name == "build.gradle.kts" }
            .associate { file ->
                ":${file.parentFile.relativeTo(root).invariantSeparatorsPath.replace(oldChar = '/', newChar = ':')}" to
                    file.readLines()
            }

    @Test
    fun `only the module of FCM uses a library of Google Play`() {
        productionFiles.filterNot { it.gradlePath == GOOGLE_MODULE }.assertNone("Move the code to $GOOGLE_MODULE") {
            it.importsAnyOf("com.google.firebase.", "com.google.android.gms.", "com.google.android.play.")
        }
        val users = lines.filterValues { script -> script.any(GOOGLE_LIBRARY::containsMatchIn) }.keys
        assertEquals("Declare the library in $GOOGLE_MODULE", emptySet<String>(), users - GOOGLE_MODULE)
    }

    @Test
    fun `only the flavor full gets the module of FCM`() {
        val uses =
            lines.flatMap { (module, script) ->
                script.filter { "\"$GOOGLE_MODULE\"" in it }.map { module to it.trim().substringBefore("(") }
            }
        val permitted = setOf(":app" to "\"fullImplementation\"", ":app" to "fullImplementation")
        assertEquals("Use fullImplementation in the app", emptySet<Any>(), uses.toSet() - permitted)
    }
}
