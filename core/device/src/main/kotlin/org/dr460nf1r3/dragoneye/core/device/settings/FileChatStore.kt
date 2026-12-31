package org.dr460nf1r3.dragoneye.core.device.settings

import com.google.crypto.tink.Aead
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatStore
import org.dr460nf1r3.dragoneye.core.device.digestOf
import org.dr460nf1r3.dragoneye.core.device.sealed.KeptFiles
import org.dr460nf1r3.dragoneye.core.device.sealed.OwnedFolders
import org.dr460nf1r3.dragoneye.core.kept.KeptEntry
import org.dr460nf1r3.dragoneye.core.kept.KeptHeader
import org.dr460nf1r3.dragoneye.core.kept.KeptKind
import org.dr460nf1r3.dragoneye.core.kept.toHeader
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import java.io.File
import java.io.IOException
import java.time.Clock

/**
 * One encrypted file for each chat, because a chat can have megabytes and the app saves it again after each round of
 * tools. A folder of them can also go without the key. The [owners] say who can see the chats of a profile.
 */
internal class FileChatStore(
    private val folders: OwnedFolders,
    key: Aead,
    private val owners: StoredProfileOwners,
    private val clock: Clock,
    private val logger: Logger,
    private val disk: CoroutineDispatcher = Dispatchers.IO,
) : ChatStore,
    ProfileData {
    private val files = KeptFiles(folders, key, logger)
    private val lock = Mutex()
    private val writes = MutableStateFlow(0)

    override fun chats(profile: ProfileId): Flow<List<Chat>> =
        flow {
            var known = emptyMap<File, Pair<KeptHeader, Chat>>()
            combine(owners.owner(profile), writes, ::Pair).collect {
                known = onDisk { read(profile, known) }
                emit(known.values.map { (_, chat) -> chat })
            }
        }.whenReadable(logger, CONTENT, emptyList()).distinctUntilChanged()

    override suspend fun save(chat: Chat): Outcome<Unit> {
        val content = withContext(disk) { KIND.encode(chat) }
        return write(chat.profile) { folder -> keep(chat, content, folder) }
    }

    override suspend fun update(
        profile: ProfileId,
        id: ChatId,
        change: (Chat) -> Chat,
    ): Outcome<Chat?> =
        write(profile) { folder ->
            val before = files.read(folder.fileOf(id), KIND)?.second
            val after = before?.let(change)
            if (after != null && after != before) keep(after, KIND.encode(after), folder)
            before
        }

    override suspend fun delete(
        profile: ProfileId,
        id: ChatId,
    ): Outcome<Unit> =
        write(profile) { folder ->
            val file = folder.fileOf(id)
            files.delete(file)
            if (file.exists()) throw IOException("The chat is still there")
        }

    override suspend fun deleteAll(profile: ProfileId): Outcome<Unit> =
        onDisk { folders.deleteAll(profile).also { writes.update(Int::inc) } }

    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ): Outcome<Unit> =
        when (end) {
            ProfileEnd.DELETED, ProfileEnd.MOVED, ProfileEnd.SIGNED_OUT, ProfileEnd.SESSION_ENDED -> deleteAll(profile)
        }

    // Asks for the user in the lock, so a write cannot come after the deletion of a sign-out.
    private suspend fun <T> write(
        profile: ProfileId,
        work: (File) -> T,
    ): Outcome<T> =
        onDisk {
            val folder = folderOf(profile)
            if (folder == null) {
                Outcome.Failure(StackError.SignedOut)
            } else {
                outcomeOf(logger, CONTENT) { work(folder) }.also { writes.update(Int::inc) }
            }
        }

    // The clock of a phone can go back, and the order of the chats must not.
    private fun keep(
        chat: Chat,
        content: String,
        folder: File,
    ) {
        val file = folder.fileOf(chat.id)
        val saved = files.headersIn(folder)
        val now = clock.instant()
        val afterLast = saved.values.maxOfOrNull { it.readAt.plusMillis(1) } ?: now
        val entry = KeptEntry(KIND, chat.id.value, Dated(chat, maxOf(a = now, b = afterLast)))
        files.write(file, entry.toHeader(), content)
        (saved.keys - file).drop(AssistantLimits.KEPT_CHATS - 1).forEach(files::delete)
    }

    // Only decrypts a chat that is new since the [known] ones, because an open list reads after each write.
    private suspend fun read(
        profile: ProfileId,
        known: Map<File, Pair<KeptHeader, Chat>>,
    ): Map<File, Pair<KeptHeader, Chat>> =
        buildMap {
            folderOf(profile)?.let(files::headersIn).orEmpty().forEach { (file, header) ->
                val chat = known[file]?.takeIf { it.first == header } ?: files.read(file, KIND)
                if (chat != null) put(file, chat)
            }
        }

    private suspend fun folderOf(profile: ProfileId): File? =
        owners.owner(profile).first()?.let { folders.ofOwner(profile, it) }

    private suspend fun <T> onDisk(work: suspend () -> T): T = withContext(disk) { lock.withLock { work() } }

    private companion object {
        const val CONTENT = "chats"
        val KIND = KeptKind(name = "chat", version = 1, serializer = Chat.serializer())
    }
}

private fun File.fileOf(id: ChatId) = File(this, digestOf(id.value))
