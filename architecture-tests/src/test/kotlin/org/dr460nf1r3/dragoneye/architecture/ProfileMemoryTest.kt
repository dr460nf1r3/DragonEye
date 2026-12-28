package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoPropertyDeclaration
import org.junit.Assert.assertEquals
import org.junit.Test

private val CHANGEABLE =
    Regex("""\bvar\b|Mutable(State|Shared)Flow|[mM]utable(Map|List|Set)|ConcurrentHashMap|Atomic""")
private val WORD = Regex("""\w+""")

private fun words(text: String): Set<String> = WORD.findAll(text).map { it.value }.toSet()

private fun KoClassDeclaration.memory(): List<KoPropertyDeclaration> =
    if (hasDataModifier) emptyList() else properties().filter { CHANGEABLE.containsMatchIn(it.text) }

private fun KoClassDeclaration.contents(): List<String> =
    if (hasDataModifier) {
        primaryConstructor?.parameters.orEmpty().map { it.type.text }
    } else {
        memory().map { it.text }
    }

/**
 * A value in memory stays when its user leaves. The next user of the profile must not get it, so each class that holds
 * one has a rule for the owner (section 4.7 of the specification).
 */
class ProfileMemoryTest {
    private val classes =
        productionFiles
            .filterNot { it.gradlePath == RELAY || it.gradlePath.startsWith(":testing:") }
            .flatMap { it.classes(includeNested = true) }

    // Also a type that has such a type in it.
    private val typesWithProfile: Set<String> =
        generateSequence(setOf("Profile", "ProfileId")) { known ->
            val more = classes.filter { type -> type.contents().any { words(it).any(known::contains) } }
            (known + more.map { it.name }).takeIf { it != known }
        }.last()

    // A view model belongs to its place in the navigation, so this rule is only for what is below it.
    private val holders =
        classes
            .asSequence()
            .filterNot { type -> type.parents().any { it.name.endsWith("ViewModel") || it.name == "RefreshableModel" } }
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
                "AlertControl" to "It is a part of the view model of one screen.",
                "SilenceFormEditor" to "It is a part of the view model of one screen.",
                "AllProfileData" to "It has only the IDs of what must go.",
                "FilePendingEnds" to "It has only the IDs of what must go.",
                "SessionCredentials" to "It has only a lock for each profile.",
                "BrowserLogin" to "It has only the error of the last login, by the digest of its redirect.",
                "FcmPreferences" to "It has only the public values of the Firebase project.",
            )
    }
}
