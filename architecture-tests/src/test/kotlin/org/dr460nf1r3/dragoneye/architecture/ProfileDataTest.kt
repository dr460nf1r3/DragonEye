package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import org.junit.Assert.assertEquals
import org.junit.Test

private val BINDING = listOf("Binds", "IntoSet")

private fun KoClassDeclaration.isProfileData(): Boolean = parents().any { it.name == "ProfileData" }

/**
 * Each store with data of a profile must hear of a sign-out, of the end of a session, of another Grafana and of the
 * removal of the profile (section 4.7 of the specification).
 */
class ProfileDataTest {
    private val files = productionFiles.filterNot { it.gradlePath == RELAY || it.gradlePath.startsWith(":testing:") }
    private val classes = files.flatMap { it.classes(includeNested = true) }
    private val registered = classes.filter { it.isProfileData() }

    @Test
    fun `each store of a profile is a ProfileData`() {
        val types = typesWithProfile(classes)
        classes
            .filter { it.isStoreOfProfiles(types) }
            .filterNot { it.name in EXCEPTIONS }
            .assertNone("Implement ProfileData, and register the class with @Binds and @IntoSet") {
                !it.isProfileData()
            }
    }

    @Test
    fun `each user of a file is a ProfileData or has nothing of a profile`() {
        val others = files.filter { file -> file.hasStorage && file.classes().none { it.isProfileData() } }

        assertEquals(
            "Implement ProfileData, or add the reason why no data of a profile is in the file",
            FILES.keys,
            others.map { it.name }.toSet(),
        )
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
                "AllProfileData" to "It tells the stores, and has only the IDs of what must go.",
                "CascadingProfileStore" to "It tells the stores.",
                "SavedStates" to "It only reads and writes for FileNotificationStore and FileOfflineStore.",
                "WaitingWrites" to "KeptWriter is the ProfileData that drops them.",
                "StoredLogins" to "The sign-out of core:auth deletes the login and the token of the relay.",
                "SessionCredentials" to "It has only a lock for each profile.",
                "GuardedProfiles" to "It has only the owners, and it is the rule of an open screen.",
                "WatchPublisher" to "It has only IDs and times, and WatchItems is the ProfileData.",
                "ActionViewModel" to "It ends with the screen of the watch.",
                "ListFeed" to "It ends with the alert list, and its parts keep nothing for another owner.",
                "PromqlCompletion" to "It ends with the screen of the console.",
            )

        /** The files with a way to the storage, without the ending, and the reason. */
        val FILES =
            mapOf(
                "Authentication" to "It gives the vault its file.",
                "AuthenticationModule" to "It gives the vault its file.",
                "JsonDataSerializer" to "It is only a format.",
                "SealedStorage" to "It is only a contract, and each user of it is in this search.",
                "SessionVault" to "The sign-out of core:auth deletes the login and the token of the relay.",
                "DeviceFiles" to "It only connects the stores.",
                "DeviceModule" to "It only connects the stores.",
                "EncryptedStorage" to "It has the file of the SessionVault.",
                "KeptFiles" to "EncryptedKeptStore and FileChatStore are the ProfileData.",
                "KeptFolders" to "EncryptedKeptStore is the ProfileData.",
                "OwnedFolders" to "EncryptedKeptStore and FileChatStore are the ProfileData.",
                "PlainFile" to "It moves a file of an older version into the encrypted file of a store in this search.",
                "SealedEntry" to "EncryptedKeptStore is the ProfileData.",
                "KeySetFile" to "It has only the key of all files.",
                "FileAlertListSettings" to "The setting belongs to the phone.",
                "FileAppLockSettings" to "The setting belongs to the phone.",
                "FileAppearanceSettings" to "The setting belongs to the phone.",
                "FileJournal" to "It has only the IDs and the settings of one restore, and AppBackups deletes it.",
                "FileLogSettingsStore" to "The settings of the log screen belong to the phone.",
                "FileUpdateSettings" to "The setting belongs to the phone.",
                "FilePendingEnds" to "It has only the IDs of what must go.",
                "FileSurfaceStore" to "SurfaceReadings is the ProfileData.",
                "SavedStates" to "It only reads and writes for FileNotificationStore and FileOfflineStore.",
                "OwnedFile" to
                    "It only reads and writes for FileQueryLogStore, FileSilenceTemplateStore and " +
                    "FileInvestigationStore.",
                "JsonFiles" to "It opens the files, and each store that gets one is in this search.",
                "SettingsFiles" to "It opens the files, and each store that gets one is in this search.",
                "WriteOutcome" to "It only turns an exception into an Outcome.",
                "FcmPreferences" to "It has only the public values of the Firebase project.",
            )
    }
}
