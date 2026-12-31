package org.dr460nf1r3.dragoneye.core.device.settings

import com.google.crypto.tink.Aead
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatStore
import org.dr460nf1r3.dragoneye.core.device.sealed.OwnedFolders
import org.dr460nf1r3.dragoneye.core.device.sealed.SealedFilesRule
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeClock
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.contract.ChatStoreContract
import org.dr460nf1r3.dragoneye.testing.fakes.contract.KEPT_AT
import org.dr460nf1r3.dragoneye.testing.fakes.sampleChat
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.IOException
import java.security.ProviderException

private val FULL = Outcome.Failure(StackError.StorageFailed)

/** The clock stands still, so the order of the chats does not depend on it. */
@RunWith(RobolectricTestRunner::class)
class FileChatStoreTest : ChatStoreContract() {
    @get:Rule
    internal val phone = SealedFilesRule()
    private val user = MutableStateFlow<String?>("dragon")
    private val directory get() = File(phone.root, "chats")
    private var isFull = false
    private lateinit var files: FileChatStore
    override val store: ChatStore get() = files

    @Before
    fun openStore() {
        files = open()
    }

    override fun breakWrites() {
        isFull = true
    }

    override fun repairWrites() {
        isFull = false
    }

    @Test
    fun `shows neither the content nor the names in a file, also after a restart`() =
        runTest {
            val chat = sampleChat("chat-id", home)
            store.save(chat)

            assertEquals(1, chatFiles().size)
            val texts = chatFiles().map { it.readBytes().decodeToString() + it.relativeTo(directory).path }
            val secrets = listOf(chat.title, "Nothing.", "model.example.org", "chat-id", "dragon", home.value)
            assertEquals(emptyList<String>(), secrets.filter { secret -> texts.any { secret in it } })
            openStore()
            assertEquals(listOf(chat), chats())
        }

    @Test
    fun `another user of the profile sees no chat, and the first one has none after it`() =
        runTest {
            store.save(sampleChat("a", home))

            user.value = "kim"
            assertEquals(emptyList<Chat>(), chats())
            store.save(sampleChat("b", home))
            assertEquals(listOf(sampleChat("b", home)), chats())

            user.value = "dragon"
            assertEquals(emptyList<Chat>(), chats())
        }

    @Test
    fun `nobody can read, keep, change or delete a chat without a session`() =
        runTest {
            store.save(sampleChat("a", home))

            user.value = null

            assertEquals(emptyList<Chat>(), chats())
            val signedOut = Outcome.Failure(StackError.SignedOut)
            assertEquals(signedOut, store.save(sampleChat("b", home)))
            assertEquals(signedOut, store.update(home, ChatId("a")) { it.copy(title = "Longer") })
            assertEquals(signedOut, store.delete(home, ChatId("a")))
            user.value = "dragon"
            assertEquals(listOf(sampleChat("a", home)), chats())
        }

    /** Each chat has the same ID and time, so only its user makes the difference. */
    @Test
    fun `an open list follows the user and each write`() =
        runTest {
            val mine = sampleChat("a", home)
            val longer = mine.copy(title = "Longer")
            val other = mine.copy(title = "Of kim")
            store.save(mine)
            val steps =
                listOf<suspend () -> Unit>(
                    { store.save(longer) },
                    { user.value = null },
                    {
                        user.value = "kim"
                        store.save(other)
                    },
                    { files.forget(home, ProfileEnd.SIGNED_OUT) },
                ).iterator()

            val seen =
                store
                    .chats(home)
                    .onEach { if (steps.hasNext()) steps.next()() }
                    .take(5)
                    .toList()

            assertEquals(listOf(listOf(mine), listOf(longer), emptyList(), listOf(other), emptyList()), seen)
        }

    @Test
    fun `each end deletes the chats of the profile without the key`() =
        runTest {
            ProfileEnd.entries.forEach { end ->
                store.save(sampleChat("a", home))
                store.save(sampleChat("b", work))
                phone.masterKey.fault = ProviderException("busy")
                val restarted = open()

                assertEquals("$end", Outcome.Success(Unit), restarted.forget(home, end))
                assertEquals("$end", 1, chatFiles().size)
                phone.masterKey.fault = null
                assertEquals("$end", emptyList<Chat>(), chats())
                assertEquals("$end", listOf(sampleChat("b", work)), store.chats(work).first())
            }
        }

    @Test
    fun `a deletion that fails says it`() =
        runTest {
            store.save(sampleChat("a", home))
            val stuck = open(delete = { false })

            assertEquals(FULL, stuck.deleteAll(home))
            assertEquals(FULL, stuck.forget(home, ProfileEnd.DELETED))
        }

    @Test
    fun `an open list gets the chats as soon as the phone can read them`() =
        runTest {
            store.save(sampleChat("a", home))
            phone.masterKey.fault = ProviderException("busy")

            val seen =
                open()
                    .chats(home)
                    .onEach { phone.masterKey.fault = null }
                    .take(2)
                    .toList()

            assertEquals(listOf(emptyList(), listOf(sampleChat("a", home))), seen)
        }

    /** The process can end during a write. */
    @Test
    fun `a damaged file and the rest of a write do not hide the other chats`() =
        runTest {
            store.save(sampleChat("a", home))
            val damaged = chatFiles().single()
            store.save(sampleChat("b", home))
            val whole = chatFiles().single { it != damaged }
            damaged.writeText("damaged")
            File("${whole.path}.new").writeText("rest")

            assertEquals(listOf(sampleChat("b", home)), chats())
            assertEquals(listOf(whole), chatFiles())
        }

    private suspend fun chats(): List<Chat> = store.chats(home).first()

    private fun open(delete: (File) -> Boolean = File::deleteRecursively): FileChatStore {
        val profiles = FakeProfileStore(SAMPLE_PROFILE.copy(id = home), SAMPLE_PROFILE.copy(id = work))
        return FileChatStore(
            folders = OwnedFolders(directory, phone.logger, delete),
            key = limited(phone.key()),
            owners = StoredProfileOwners(profiles, { user }),
            clock = FakeClock(KEPT_AT),
            logger = phone.logger,
        )
    }

    private fun limited(key: Aead) =
        object : Aead by key {
            override fun encrypt(
                plaintext: ByteArray,
                associatedData: ByteArray?,
            ): ByteArray = if (isFull) throw IOException("No space left") else key.encrypt(plaintext, associatedData)
        }

    private fun chatFiles(): List<File> = directory.walk().filter { it.isFile }.toList()
}
