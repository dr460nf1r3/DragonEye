package org.dr460nf1r3.dragoneye.architecture

import org.junit.Assert.assertEquals
import org.junit.Test

private val NEW_GUARD = Regex("""(?<!class )\bGuardedProfiles?\(|::GuardedProfiles?\b""")
private const val STORE = "org.dr460nf1r3.dragoneye.core.model.ProfileStore"

/** The settings manage all profiles. Each other screen belongs to the user that opened it. */
class OwnProfileTest {
    @Test
    fun `a feature reads the profile from its guard`() {
        filesIn(":feature")
            .filterNot { it.gradlePath == ":feature:settings" }
            .assertNone("Use OwnProfile, which ends when another user follows") { it.importsAnyOf(STORE) }
    }

    /** A second guard of a screen could start later, and then with another owner. */
    @Test
    fun `a view model and all its parts have the same guard`() {
        val app = productionFiles.filterNot { it.gradlePath.startsWith(":testing:") }
        val places = app.flatMap { file -> NEW_GUARD.findAll(file.text).map { file.name } }
        val providers = app.flatMap { it.functions(includeNested = true) }.filter { NEW_GUARD in it.text }

        assertEquals("Create it only in the module of Hilt", setOf("OwnProfileModule"), places.toSet())
        assertEquals("One is for the active profile and one for all", 2, providers.size)
        providers.assertNone("Add @ViewModelScoped") { it.annotations.none { mark -> mark.name == "ViewModelScoped" } }
    }
}
