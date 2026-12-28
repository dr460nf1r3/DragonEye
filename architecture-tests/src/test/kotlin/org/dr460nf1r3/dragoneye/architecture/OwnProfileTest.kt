package org.dr460nf1r3.dragoneye.architecture

import org.junit.Assert.assertEquals
import org.junit.Test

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
        val providers =
            productionFiles
                .asSequence()
                .filterNot { it.gradlePath.startsWith(":testing:") }
                .flatMap { it.functions(includeNested = true) }
                .filter { "GuardedProfile(" in it.text }
                .toList()

        assertEquals("Create it only in the module of Hilt", 1, providers.size)
        providers.assertNone("Add @ViewModelScoped") { it.annotations.none { mark -> mark.name == "ViewModelScoped" } }
    }
}
