package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import org.junit.Assert.assertEquals
import org.junit.Test

private val BINDING = listOf("Binds", "IntoSet")
private val KEYED = Regex("""Map<ProfileId\b""")

private fun KoClassDeclaration.isProfileData(): Boolean = parents().any { it.name == "ProfileData" }

private fun KoClassDeclaration.implementsStoreWithProfile(): Boolean {
    val parameters = functions().flatMap { it.parameters }
    return parents().any { it.name.endsWith("Store") } &&
        parameters.any { it.type.name in setOf("ProfileId", "Profile") }
}

private fun KoClassDeclaration.keepsMapOfProfiles(): Boolean =
    !hasDataModifier && properties().any { it.hasPrivateModifier && KEYED.containsMatchIn(it.text) }

/**
 * Each store with data of a profile must hear of a sign-out, of the end of a session, of another Grafana and of the
 * removal of the profile (section 4.7 of the specification).
 */
class ProfileDataTest {
    private val classes =
        productionFiles
            .filterNot { it.gradlePath == RELAY || it.gradlePath.startsWith(":testing:") }
            .flatMap { it.classes(includeNested = true) }
    private val registered = classes.filter { it.isProfileData() }

    @Test
    fun `each store of a profile is a ProfileData`() {
        classes
            .filter { it.implementsStoreWithProfile() || it.keepsMapOfProfiles() }
            .filterNot { it.name in EXCEPTIONS }
            .assertNone("Implement ProfileData, and register the class with @Binds and @IntoSet") {
                !it.isProfileData()
            }
    }

    @Test
    fun `each file with data of a profile has a ProfileData`() {
        classes
            .filter { file -> file.annotations.any { it.name == "Serializable" } && KEYED.containsMatchIn(file.text) }
            .filterNot { it.name in EXCEPTIONS }
            .assertNone("Implement ProfileData in the class that writes this type") { file ->
                registered.none { Regex("\\b${file.name}\\b").containsMatchIn(it.text) }
            }
    }

    @Test
    fun `each ProfileData is in the set of the app`() {
        val inSet =
            productionFiles
                .asSequence()
                .flatMap { it.functions(includeNested = true) }
                .filter { it.returnType?.name == "ProfileData" }
                .filter { it.annotations.map { annotation -> annotation.name }.containsAll(BINDING) }
                .flatMap { it.parameters }
                .map { it.type.name }
                .toSet()

        registered.assertNone("Register the class with @Binds and @IntoSet") { it.name !in inSet }
    }

    @Test
    fun `each ProfileData refuses what comes too late`() {
        val tests =
            Konsist.scopeFromTest().classes().filter { test ->
                test.parents(indirectParents = true).any { it.name == "ProfileDataContract" }
            }

        registered.assertNone("Add a subclass of ProfileDataContract for the class") { store ->
            tests.none { Regex("\\b${store.name}\\(").containsMatchIn(it.text) }
        }
    }

    @Test
    fun `each exception is still necessary`() {
        assertEquals(emptySet<String>(), EXCEPTIONS.keys - classes.map { it.name }.toSet())
    }

    private companion object {
        /** The class and the reason. */
        val EXCEPTIONS =
            mapOf(
                "FileProfileStore" to "It has the profiles, which the user removes one by one.",
                "CascadingProfileStore" to "It tells the stores.",
                "StoredLogins" to "The sign-out of core:auth deletes the login and the token of the relay.",
                "SessionCredentials" to "It has only a lock for each profile.",
                "PromqlCompletion" to "It ends with the screen of the console.",
            )
    }
}
