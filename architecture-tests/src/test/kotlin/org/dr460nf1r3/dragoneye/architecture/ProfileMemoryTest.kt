package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.provider.KoParentProvider
import org.junit.Assert.assertEquals
import org.junit.Test

private fun KoClassDeclaration.isViewModel(): Boolean =
    parents().any { it.name.endsWith("ViewModel") || it.name == "RefreshableModel" }

private fun KoParentProvider.isOwnerlessKey(): Boolean = parents().any { it.name == "OwnerlessKey" }

/**
 * A value in memory stays when its user leaves. The next user of the profile must not get it, so each class that holds
 * one has a rule for the owner (section 4.7 of the specification).
 */
class ProfileMemoryTest {
    private val classes =
        productionFiles
            .filterNot { it.gradlePath == RELAY || it.gradlePath.startsWith(":testing:") }
            .flatMap { it.classes(includeNested = true) }

    private val typesWithProfile = typesWithProfile(classes)

    // AppShell takes the view models of each other screen away from the next user.
    private val modulesWithOwnerlessScreens =
        productionFiles
            .filter { file -> file.classesAndObjects().any { it.isOwnerlessKey() } }
            .mapTo(mutableSetOf()) { it.gradlePath } + ":app"

    private val holders =
        classes
            .asSequence()
            .filter { type -> !type.isViewModel() || type.containingFile.gradlePath in modulesWithOwnerlessScreens }
            .filterNot { type -> type.parents().any { it.name == "ProfileData" } }
            .filter { type -> type.memory().any { property -> words(property.text).any(typesWithProfile::contains) } }
            .map { it.name }
            .toSet()

    @Test
    fun `each holder of a value of a profile has a rule for its owner`() {
        assertEquals("Forget the value when the owner changes, and add the rule here", RULES.keys, holders)
    }

    private companion object {
        /** The class and why the next user of the profile gets nothing from it. */
        val RULES =
            mapOf(
                "KeptAttempt" to "Its memory has the owner, and another one gets nothing.",
                "AlertFeed" to "It has the last state of its KeptFeed, which starts again for another owner.",
                "OpenDashboard" to "noteOwner drops all of it.",
                "OpenDashboards" to "It only has the OpenDashboard of each open screen.",
                "WaitingWrites" to "KeptWriter is the ProfileData that drops them.",
                "AlertControl" to "It is a part of a view model, which AppShell takes from the next user.",
                "SilenceFormEditor" to "It is a part of a view model, which AppShell takes from the next user.",
                "AllProfileData" to "It has only the IDs of what must go.",
                "FilePendingEnds" to "It has only the IDs of what must go.",
                "ProfileFormViewModel" to "It has the settings of a profile, which belong to the phone and to no user.",
                "LoginViewModel" to "It has only the profile and the step or the end of the last login.",
                "SessionCredentials" to "It has only a lock for each profile.",
                "BrowserLogin" to "It has only the error of the last login, by the digest of its redirect.",
                "FcmPreferences" to "It has only the public values of the Firebase project.",
            )
    }
}
