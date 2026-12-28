package org.dr460nf1r3.dragoneye.architecture

import org.junit.Assert.assertEquals
import org.junit.Test

private val USER_OF_GOOGLE_MODULE =
    mapOf(
        ":push:fcm" to (":app" to "fullImplementation"),
        ":wear:phone" to (":app" to "fullImplementation"),
        ":wear:watch" to (":wear:app" to "implementation"),
    )
private val GOOGLE_LIBRARY =
    Regex(
        """com\.google\.(firebase|android\.gms|android\.play)|""" +
            """libs\.(firebase|play|kotlinx\.coroutines\.play|androidx\.wear\.remote)\b""",
    )
private const val WATCH_APP = ":wear:app"

/** The flavor `foss` has no code of Google, so few modules can have it, and only `full` and the watch these modules. */
class FlavorTest {
    @Test
    fun `only the modules for it use a library of Google Play`() {
        val others = productionFiles.filterNot { it.gradlePath in USER_OF_GOOGLE_MODULE }
        others.assertNone("Move the code to one of ${USER_OF_GOOGLE_MODULE.keys}") {
            it.importsAnyOf("com.google.firebase.", "com.google.android.gms.", "com.google.android.play.")
        }
        val users = buildScripts.filterValues { script -> script.any(GOOGLE_LIBRARY::containsMatchIn) }.keys
        val correction = "Declare the library in one of ${USER_OF_GOOGLE_MODULE.keys}"
        assertEquals(correction, emptySet<String>(), users - USER_OF_GOOGLE_MODULE.keys)
    }

    @Test
    fun `only the flavor full and the watch get a module of Google`() {
        val uses = USER_OF_GOOGLE_MODULE.mapValues { (module, _) -> usesOf(module) }
        assertEquals("Use fullImplementation in the app", USER_OF_GOOGLE_MODULE.mapValues { setOf(it.value) }, uses)
    }

    /** The phone has the flavors, so a module of the watch in the phone app would also be in `foss`. */
    @Test
    fun `no other module uses the watch app`() {
        assertEquals("The watch app is an APK of its own", emptySet<Any>(), usesOf(WATCH_APP))
    }

    private fun usesOf(module: String): Set<Pair<String, String>> =
        buildScripts.flatMapTo(mutableSetOf()) { (user, script) ->
            script.filter { "\"$module\"" in it }.map { user to it.trim().substringBefore("(").trim('"') }
        }
}
