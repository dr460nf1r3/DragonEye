package org.dr460nf1r3.dragoneye.architecture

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
}
