package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration

// Each way to a file of the phone, also over the helpers of core:auth and core:device.
private val STORAGE =
    Regex(
        listOf(
            """androidx\.(datastore|room|sqlite)\b""",
            """java\.io\.(File|RandomAccessFile|FileOutputStream|FileWriter)\b""",
            """java\.nio\.(file|channels)\b""",
            """kotlin\.io\.path\b""",
            """android\.database\.sqlite\b""",
            """\b(SharedPreferences|getSharedPreferences|openFileOutput|openOrCreateDatabase)\b""",
            """\b(SealedStorage|KeptFolders|KeptFiles)\b""",
        ).joinToString("|"),
    )

// The key ends at the first comma that is not in the angle brackets of its own type.
private val MAP_KEY = Regex("""Map(?:Of)?<((?:[^<>,]|<[^<>]*>)+),""")

/** Nobody can read from the source what is in a file, so each class with a file counts. */
internal val KoFileDeclaration.hasStorage: Boolean get() = STORAGE.containsMatchIn(text)

/** True for a contract with the suffix `Store` and a profile, and for a map with one of the [types] in its key. */
internal fun KoClassDeclaration.isStoreOfProfiles(types: Set<String>): Boolean =
    implementsStoreWithProfile() || keepsMapBy(types)

private fun KoClassDeclaration.implementsStoreWithProfile(): Boolean {
    val parameters = functions().flatMap { it.parameters }
    return parents().any { it.name.endsWith("Store") } &&
        parameters.any { it.type.name in setOf("ProfileId", "Profile") }
}

private fun KoClassDeclaration.keepsMapBy(types: Set<String>): Boolean =
    !hasDataModifier &&
        properties().any { property ->
            property.hasPrivateModifier &&
                MAP_KEY.findAll(property.text).any { key -> words(key.groupValues[1]).any(types::contains) }
        }
