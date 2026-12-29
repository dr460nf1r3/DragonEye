package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val STORES = """
# a contract with the suffix Store
class Foo : FooStore { override fun read(profile: ProfileId) = 1 }

# a map for each profile
class Foo { private val all = ConcurrentHashMap<ProfileId, String>() }

# a map with a composite key
class Foo { private val all = mutableMapOf<Pair<ProfileId, String>, String>() }

# a map with a key that has a profile
data class Key(val profile: ProfileId)
class Foo { private var all: Map<Key, String> = emptyMap() }

# a DataStore with a list of entries
class Foo(private val file: androidx.datastore.core.DataStore<List<Entry>>)

# a file for each profile
class FooCache(private val directory: java.io.File) { fun of(profile: ProfileId) = directory.resolve(profile.value) }

# an encrypted file
class Foo(sealed: SealedStorage) { private val file = sealed.open("foo", FooFormat) }

# a path
class Foo { fun save(path: String) = kotlin.io.path.Path(path).toFile() }

# preferences
class Foo(private val preferences: SharedPreferences)

# a file of the context
class Foo(context: Context) { private val out = context.openFileOutput("foo", 0) }

# a database
class Foo(private val all: android.database.sqlite.SQLiteDatabase)
"""

private const val OTHERS = """
# a contract without a profile
class Foo : FooStore { override fun read(name: String) = 1 }

# a map without a profile in its key
class Foo { private val all = mutableMapOf<String, Profile>() }

# a class that only has the word
/** The File of the user. */
class FileFoo { private val name = "File" }
"""

/** The search of [ProfileDataTest] is only good if it finds each form of a store. */
class ProfileStoresTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `finds each form of a store and nothing else`() {
        val stores = examples(STORES)

        assertEquals(stores.keys, (stores + examples(OTHERS)).filterValues(::isStore).keys)
    }

    private fun examples(text: String): Map<String, String> =
        text.split("\n# ").drop(1).associate { it.substringBefore('\n') to it.substringAfter('\n') }

    private fun isStore(source: String): Boolean {
        val files = parsed(source)
        val classes = files.flatMap { it.classes() }
        return files.any { it.hasStorage } || classes.any { it.isStoreOfProfiles(typesWithProfile(classes)) }
    }

    private fun parsed(source: String): List<KoFileDeclaration> {
        val directory = folder.newFolder()
        directory.resolve("Sample.kt").writeText(source)
        return Konsist.scopeFromExternalDirectory(directory.path).files
    }
}
