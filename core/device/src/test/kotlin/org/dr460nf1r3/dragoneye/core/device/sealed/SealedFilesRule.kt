package org.dr460nf1r3.dragoneye.core.device.sealed

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.junit.rules.TemporaryFolder
import java.io.File

/** The encrypted files of a phone, whose app the test can end and start again. */
internal class SealedFilesRule(
    val disk: CoroutineDispatcher = Dispatchers.IO,
) : TemporaryFolder() {
    val masterKey = MemoryMasterKey()
    val logger = FakeLogger()
    val plainFile get() = File(root, "settings/moved.json")
    private var process = Job()
    private var storage: EncryptedStorage? = null
    private var keySet: KeySetFile? = null

    /** The key that the open files use. */
    val openKey get() = keySet ?: key().also { keySet = it }

    fun key() = KeySetFile(File(root, "keys"), masterKey, logger)

    suspend fun restart() {
        process.cancelAndJoin()
        process = Job()
        storage = null
        keySet = null
    }

    suspend fun save(
        text: String,
        name: String = "sessions",
    ) {
        open(name).updateData { text }
    }

    suspend fun load(name: String = "sessions"): String = open(name).data.first()

    /** A directory in the place of the file that is written first has the same effect as a full disk. */
    fun blockWrites(name: String) = File(root, "sealed/$name.tmp").mkdirs()

    fun permitWrites(name: String) = File(root, "sealed/$name.tmp").deleteRecursively()

    fun storage(): EncryptedStorage {
        val opened = storage ?: openStorage()
        storage = opened
        return opened
    }

    private fun open(name: String) = storage().open(name, JsonDataSerializer(serializer<String>(), "empty"))

    private fun openStorage() =
        EncryptedStorage(
            directory = File(root, "sealed"),
            key = openKey,
            scope = CoroutineScope(process),
            logger = logger,
            plainFiles = mapOf("moved" to plainFile),
        )

    /** The name and the content of each file. */
    fun content(): List<String> =
        root
            .walk()
            .filter { it.isFile }
            .map { it.readBytes().decodeToString() + it.path }
            .toList()
}
