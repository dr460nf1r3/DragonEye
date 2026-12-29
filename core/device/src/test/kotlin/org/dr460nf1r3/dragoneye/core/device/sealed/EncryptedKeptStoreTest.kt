package org.dr460nf1r3.dragoneye.core.device.sealed

import com.google.crypto.tink.Aead
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.kept.KeptKind
import org.dr460nf1r3.dragoneye.core.kept.KeptStore
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.contract.KEPT_AT
import org.dr460nf1r3.dragoneye.testing.fakes.contract.KEPT_TEXT
import org.dr460nf1r3.dragoneye.testing.fakes.contract.KeptStoreContract
import org.dr460nf1r3.dragoneye.testing.fakes.contract.keptText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.security.ProviderException
import java.time.Clock
import java.time.Duration
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class EncryptedKeptStoreTest : KeptStoreContract() {
    @get:Rule
    internal val phone = SealedFilesRule()
    private lateinit var directory: File

    @Before
    fun open() {
        directory = File(phone.root, "kept")
    }

    /** A new one each time, so each test of the contract also proves the start of the app. */
    override fun store(): KeptStore = store(KeptLimits())

    @Test
    fun `shows neither the content nor the names in a file`() =
        runTest {
            val secrets = listOf("disk of server-1", "node-uid", "Title of node-uid", "dragon", SAMPLE_PROFILE.id.value)
            store().write(SAMPLE_PROFILE, keptText("disk of server-1", id = "node-uid"))

            assertEquals(1, files().size)
            val texts = files().map { it.readBytes().decodeToString() + it.relativeTo(directory).path }
            assertEquals(emptyList<String>(), secrets.filter { secret -> texts.any { secret in it } })
        }

    @Test
    fun `deletes a damaged, a cut and a moved file`() =
        runTest {
            listOf<(File, File) -> Unit>(
                { file, _ -> file.writeText("damaged") },
                { file, _ -> file.writeBytes(ByteArray(0)) },
                { file, _ -> file.writeBytes(file.readBytes().dropLast(1).toByteArray()) },
                { file, other -> file.writeBytes(other.readBytes()) },
                { file, other -> file.writeBytes(withContentOf(file, other)) },
            ).forEachIndexed { index, damage ->
                store().write(SAMPLE_PROFILE, keptText("other", id = "b"))
                val other = files().single()
                store().write(SAMPLE_PROFILE, keptText("one"))
                val file = files().single { it != other }
                damage(file, other)

                assertNull("$index", store().read(SAMPLE_PROFILE, KEPT_TEXT, "a"))
                assertEquals("$index", listOf(other), files())
                store().deleteAll(SAMPLE_PROFILE.id)
            }
        }

    @Test
    fun `a damaged file is not in the list and does not hide the others`() =
        runTest {
            val store = store()
            store.write(SAMPLE_PROFILE, keptText("one"))
            val first = files().single()
            store.write(SAMPLE_PROFILE, keptText("two", id = "b"))
            first.writeText("damaged")

            assertEquals(listOf("b"), store.headers(SAMPLE_PROFILE, KEPT_TEXT).map { it.id })
        }

    @Test
    fun `deletes an entry of another version and of a lost key`() =
        runTest {
            store().write(SAMPLE_PROFILE, keptText("one"))
            store().read(SAMPLE_PROFILE, KeptKind("text", version = 2, serializer = serializer<String>()), "a")
            assertEquals(emptyList<File>(), files())

            store().write(SAMPLE_PROFILE, keptText("one"))
            phone.masterKey.create()
            assertNull(store().read(SAMPLE_PROFILE, KEPT_TEXT, "a"))
            assertEquals(emptyList<File>(), files())
        }

    @Test
    fun `keeps the entries when the Keystore has a fault that ends`() =
        runTest {
            store().write(SAMPLE_PROFILE, keptText("one"))
            phone.masterKey.fault = ProviderException("busy")
            assertNull(store().read(SAMPLE_PROFILE, KEPT_TEXT, "a"))

            phone.masterKey.fault = null
            assertEquals("one", store().read(SAMPLE_PROFILE, KEPT_TEXT, "a")?.value)
        }

    @Test
    fun `a full storage keeps the old entry with its old time`() =
        runTest {
            store().write(SAMPLE_PROFILE, keptText("old", readAt = KEPT_AT.minusSeconds(60)))
            val store = store()
            assertEquals("old", store.read(SAMPLE_PROFILE, KEPT_TEXT, "a")?.value)
            val full =
                object : Aead by phone.key() {
                    override fun encrypt(
                        plaintext: ByteArray,
                        associatedData: ByteArray?,
                    ): ByteArray = throw IOException("No space left")
                }
            store(KeptLimits(), full).write(SAMPLE_PROFILE, keptText("new"))

            assertEquals(KEPT_AT.minusSeconds(60), store.read(SAMPLE_PROFILE, KEPT_TEXT, "a")?.readAt)
            assertTrue("the user must find the reason", phone.logger.lines.isNotEmpty())
        }

    @Test
    fun `an entry over the limit is not written, and the log has no content`() =
        runTest {
            val small = store(KeptLimits(entry = 20))
            small.write(SAMPLE_PROFILE, keptText("short"))
            small.write(SAMPLE_PROFILE, keptText("server-1".repeat(10)))

            assertEquals("short", small.read(SAMPLE_PROFILE, KEPT_TEXT, "a")?.value)
            assertTrue(
                phone.logger.lines
                    .single()
                    .contains("text is too large to keep: 82 bytes"),
            )
        }

    /** The ids and the texts of the dashboards have equal lengths, so exactly one of them has to go. */
    @Test
    fun `the oldest dashboards of all profiles make room, and never another kind`() =
        runTest {
            val kind = KeptKind(name = "dashboard", version = 1, serializer = serializer<String>(), isEvictable = true)
            val work = SAMPLE_PROFILE.copy(id = ProfileId("work"))
            store().write(SAMPLE_PROFILE, keptText("alerts", readAt = KEPT_AT.minusSeconds(900)))
            val oldest = keptText(text = "1", id = "old", kind = kind, readAt = KEPT_AT.minusSeconds(600))
            store().write(work, oldest)
            listOf("one", "two").forEach { store().write(SAMPLE_PROFILE, keptText("1", id = it, kind = kind)) }

            val limited = store(KeptLimits(total = files().sumOf { it.length() }))
            limited.write(SAMPLE_PROFILE, keptText("1", id = "new", kind = kind))

            assertEquals("alerts", limited.read(SAMPLE_PROFILE, KEPT_TEXT, "a")?.value)
            assertNull(limited.read(work, kind, "old"))
            assertEquals(setOf("one", "two", "new"), limited.headers(SAMPLE_PROFILE, kind).map { it.id }.toSet())
        }

    @Test
    fun `an entry of more than 30 days is deleted after the start`() =
        runTest {
            store().write(SAMPLE_PROFILE, keptText("old", readAt = KEPT_AT - Duration.ofDays(31)))
            store().write(SAMPLE_PROFILE, keptText("new", id = "b", readAt = KEPT_AT - Duration.ofDays(29)))

            assertEquals(listOf("b"), store().headers(SAMPLE_PROFILE, KEPT_TEXT).map { it.id })
            assertEquals(1, files().size)
        }

    @Test
    fun `each end except the one of a session deletes the entries`() =
        runTest {
            val left =
                ProfileEnd.entries.filter { end ->
                    store().write(SAMPLE_PROFILE, keptText("one"))
                    store(KeptLimits()).forget(SAMPLE_PROFILE.id, end)
                    files().isNotEmpty()
                }

            assertEquals(listOf(ProfileEnd.SESSION_ENDED), left)
        }

    /** The Keystore of a phone can be busy, and the user signs out all the same. */
    @Test
    fun `a deletion needs neither the key nor a readable file`() =
        runTest {
            store().write(SAMPLE_PROFILE, keptText("one"))
            phone.masterKey.fault = ProviderException("busy")

            val deleted = store(KeptLimits()).forget(SAMPLE_PROFILE.id, ProfileEnd.SIGNED_OUT)

            assertEquals(Outcome.Success(Unit) to emptyList<File>(), deleted to files())
        }

    @Test
    fun `a deletion that fails says it, and the size counts what is left`() =
        runTest {
            store().write(SAMPLE_PROFILE, keptText("one"))
            phone.masterKey.fault = ProviderException("busy")
            val stuck = store(KeptLimits(), delete = { false })

            val failure = Outcome.Failure(StackError.StorageFailed)
            assertEquals(failure, stuck.forget(SAMPLE_PROFILE.id, ProfileEnd.DELETED))
            assertEquals(failure, stuck.deleteAll())
            assertEquals(files().single().length(), stuck.size())
        }

    private fun store(
        limits: KeptLimits,
        key: Aead = phone.key(),
        delete: (File) -> Boolean = File::deleteRecursively,
    ): EncryptedKeptStore {
        val folders = KeptFolders(directory, phone.logger, delete) { if (it.grafanaUrl == grafanaUrl) user else null }
        return EncryptedKeptStore(
            folders = folders,
            files = KeptFiles(folders, key, phone.logger),
            clock = Clock.fixed(KEPT_AT, ZoneOffset.UTC),
            logger = phone.logger,
            limits = limits,
        )
    }

    private fun files(): List<File> = directory.walk().filter { it.isFile }.toList()

    private fun withContentOf(
        file: File,
        other: File,
    ): ByteArray = headOf(file) + other.readBytes().drop(headOf(other).size)

    private fun headOf(file: File): ByteArray {
        val bytes = file.readBytes()
        val length = ByteBuffer.wrap(bytes).int
        return bytes.copyOf(Int.SIZE_BYTES + length)
    }
}
