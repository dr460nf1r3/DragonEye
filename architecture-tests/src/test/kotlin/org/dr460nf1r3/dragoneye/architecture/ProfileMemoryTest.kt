package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import org.junit.Assert.assertEquals
import org.junit.Test

private fun KoClassDeclaration.isViewModel(): Boolean =
    parents().any { it.name.endsWith("ViewModel") || it.name == "RefreshableModel" }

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

    private val holders =
        classes
            .asSequence()
            .filter { type -> !type.isViewModel() || type.containingFile.gradlePath in MODULES_FOR_ALL_USERS }
            .filterNot { type -> type.parents().any { it.name == "ProfileData" } }
            .filter { type -> type.memory().any { property -> words(property.text).any(typesWithProfile::contains) } }
            .map { it.name }
            .toSet()

    @Test
    fun `each holder of a value of a profile has a rule for its owner`() {
        assertEquals("Forget the value when the owner changes, and add the rule here", RULES.keys, holders)
    }

    private companion object {
        /** Their view models can live longer than a screen. OwnedScreens closes each other screen for the next user. */
        val MODULES_FOR_ALL_USERS = setOf(":app", ":feature:settings")

        /** The class and why the next user of the profile gets nothing from it. */
        val RULES =
            mapOf(
                "GuardedProfile" to "It is the rule of the open screens, and gives nothing after another owner.",
                "GuardedProfiles" to "It has the rule of GuardedProfile for each profile.",
                "LogRuns" to "It is a part of a view model, which OwnedScreens closes for the next user.",
                "SurroundingRuns" to "It is a part of a view model, which OwnedScreens closes for the next user.",
                "KeptAttempt" to "Its memory has the owner, and another one gets nothing.",
                "ProfileAlerts" to "It has the last state of its KeptFeed, which starts again for another owner.",
                "ListFeed" to "It has only profiles that OwnProfiles gives, and drops the parts of each other one.",
                "OpenDashboard" to "OwnProfile ends for another owner, and forget drops all of it.",
                "OpenDashboards" to "It only has the OpenDashboard of each open screen.",
                "WaitingWrites" to "KeptWriter is the ProfileData that drops them.",
                "ActionStates" to "It is a part of a view model, which OwnedScreens closes for the next user.",
                "SilenceFormEditor" to "It is a part of a view model, which OwnedScreens closes for the next user.",
                "SilenceProblems" to "Each problem has the owner, and another one does not see it.",
                "AllProfileData" to "It has only the IDs of what must go.",
                "FilePendingEnds" to "It has only the IDs of what must go.",
                "ProfileFormViewModel" to "It has the settings of a profile, which belong to the phone and to no user.",
                "LoginViewModel" to "It has only the profile and the step or the end of the last login.",
                "SessionCredentials" to "It has only a lock for each profile.",
                "BrowserLogin" to "It has only the error of the last login, by the digest of its redirect.",
                "WatchPublisher" to "It has only IDs and times.",
                "WatchActions" to "It has only the IDs of actions, which end after some seconds.",
                "HttpFeedReader" to "It has only public feeds, by their address.",
                "PostedNotifications" to "It gives nobody its last changes, and only the profile ID and name leave it.",
                "Selection" to "It is a part of an open screen, and has only the name of an element.",
                "PlaneState" to "It is a part of an open screen, and has only a zoom and sizes.",
                "Tokenizer" to "It has only a place in a text, during one run of the parser.",
                "QueryPlace" to "It has only a place in a text, while somebody writes a query.",
                "PanelSetup" to
                    "It is a part of the setup of one widget, and each dashboard that the user opens replaces it.",
                "FcmPreferences" to "It has only the public values of the Firebase project.",
                "Conversation" to
                    "It is a part of a view model or an investigation of one owner, and both forget it for the next.",
            )
    }
}
