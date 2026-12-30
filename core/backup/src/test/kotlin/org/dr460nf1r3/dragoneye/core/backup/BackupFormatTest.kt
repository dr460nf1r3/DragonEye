package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.jsonIn
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.util.Base64

private const val PASSWORD = "correct horse" // trufflehog:ignore

class BackupFormatTest {
    private val phone = filledPhone()
    private val backups = phone.backups()

    @Test
    fun `the user sees what is in the file before the restore`() =
        runTest {
            val backup = backups.opened(created(), PASSWORD)

            assertEquals(Instant.parse("2026-12-27T14:30:00Z") to "0.3.0", backup.createdAt to backup.appVersion)
            assertEquals(
                listOf(Backup.Entry("Home", hasLogin = false), Backup.Entry("Work", hasLogin = true)),
                backup.profiles,
            )
            assertFalse("the text form can get into a log", "token-of-work" in OpenedBackup.Ready(backup).toString())
        }

    @Test
    fun `a file with a password has nothing that can be read`() =
        runTest {
            val parts = listOf("Work", "grafana.work.example", "token-of-work", "node_load1", "appearance", "work")
            val plain = created(password = null).decodeToString()
            val sealed = created().decodeToString()

            assertEquals(parts - "work", (parts - "work").filter { it in plain })
            assertEquals(emptyList<String>(), parts.filter { it in sealed })
            assertEquals(setOf("format", "key", "sealed"), fileOf(created()).keys)
            assertFalse("the file has an ID", Regex(""""(work|home)"""").containsMatchIn(plain))
        }

    @Test
    fun `an encrypted file needs its password`() =
        runTest {
            val file = created()

            assertEquals(OpenedBackup.PasswordNeeded, backups.open(file, password = null))
            assertEquals(OpenedBackup.NotDecrypted, backups.open(file, password = "wrong"))
            assertEquals(OpenedBackup.NotDecrypted, backups.open(file, password = ""))
            assertTrue(backups.open(file, PASSWORD) is OpenedBackup.Ready)
        }

    @Test
    fun `each change of an encrypted file is found`() =
        runTest {
            val file = created()
            val changes =
                listOf(
                    listOf("key", "salt") to 0,
                    listOf("sealed", "nonce") to 11,
                    listOf("sealed", "content") to 5,
                    listOf("sealed", "content") to -1,
                )
            changes.forEach { (path, byte) ->
                val changed = file.with(path) { JsonPrimitive(it.jsonPrimitive.content.flipped(byte)) }
                assertEquals("$path", OpenedBackup.NotDecrypted, backups.open(changed, PASSWORD))
            }
            val otherRounds = file.with(listOf("key", "rounds")) { JsonPrimitive(2) }
            assertEquals(OpenedBackup.NotDecrypted, backups.open(otherRounds, PASSWORD))
        }

    /** A test that calculated the key would run for minutes. */
    @Test(timeout = 5_000)
    fun `a file that asks for too much is refused before the key is calculated`() =
        runTest {
            val rounds = listOf(10_000_001, Int.MAX_VALUE, 0, -1)
            rounds.forEach { number ->
                val changed = created().with(listOf("key", "rounds")) { JsonPrimitive(number) }
                assertEquals("$number rounds", OpenedBackup.Unreadable, backups.open(changed, PASSWORD))
            }
            val large = created(password = null) + ByteArray(16 * 1024 * 1024) { ' '.code.toByte() }
            assertEquals(OpenedBackup.Unreadable, backups.open(large, password = null))
        }

    @Test
    fun `a file of a newer app is not called damaged`() =
        runTest {
            val newer = """{"format":2,"key":"another form","content":[]}""".encodeToByteArray()

            assertEquals(OpenedBackup.TooNew, backups.open(newer, PASSWORD))
            assertEquals(OpenedBackup.TooNew, backups.open(created().with(listOf("format")) { JsonPrimitive(2) }, null))
        }

    @Test
    fun `what is no backup is unreadable`() =
        runTest {
            val sealed = created()
            val plain = created(password = null)
            val others =
                listOf(
                    "",
                    "not a backup",
                    "[]",
                    "{}",
                    """{"format":0}""",
                    """{"format":1}""",
                    "[".repeat(100_000),
                    """{"format":1,"content":${"[".repeat(5_000)}${"]".repeat(5_000)}}""",
                ).map { it.encodeToByteArray() }
            val damaged =
                listOf(
                    sealed.copyOf(sealed.size / 2),
                    plain.copyOf(plain.size - 1),
                    sealed.with(listOf("key", "salt")) { JsonPrimitive("") },
                    sealed.with(listOf("key", "salt")) { JsonPrimitive("*") },
                    sealed.with(listOf("sealed", "nonce")) { JsonPrimitive("AAAA") },
                    JsonObject(fileOf(sealed) - "key").bytes(),
                    JsonObject(fileOf(sealed) + ("content" to fileOf(plain).getValue("content"))).bytes(),
                )

            (others + damaged).forEachIndexed { index, file ->
                assertEquals("file $index", OpenedBackup.Unreadable, backups.open(file, PASSWORD))
            }
        }

    /** Anybody can write a file without a password. */
    @Test
    fun `a value that the app would not write makes the file unreadable`() =
        runTest {
            val changes =
                listOf(
                    listOf("createdAt") to JsonPrimitive("yesterday"),
                    listOf("active") to JsonPrimitive(2),
                    listOf("settings", "appearance") to JsonPrimitive("invalid"),
                    listOf("profiles", "1", "parts", "queries") to JsonPrimitive("invalid"),
                    listOf("profiles", "1", "parts", "queries") to JsonObject(emptyMap()),
                    listOf("profiles", "1", "profile", "name") to JsonPrimitive(" "),
                    listOf("profiles", "1", "profile", "grafanaUrl") to JsonPrimitive("http://grafana.work.example"),
                    listOf("profiles", "1", "profile", "relayUrl") to JsonPrimitive("http://relay.work.example"),
                    listOf("profiles", "1", "profile", "relayUrl") to
                        JsonPrimitive("https://GRAFANA.work.example:443/x"),
                    listOf("profiles", "1", "profile", "silenceRules", "acknowledgementMinutes") to JsonPrimitive(0),
                    listOf("profiles", "1", "profile", "silenceRules", "confirmationLimit") to JsonPrimitive(1_001),
                    listOf("profiles", "0", "profile", "login", "issuer") to JsonPrimitive("http://auth.example.org"),
                    listOf("profiles", "0", "profile", "login", "clientId") to JsonPrimitive(""),
                    listOf("profiles", "0", "profile", "login", "scopes", "0") to JsonPrimitive("profile"),
                    listOf("profiles", "0", "profile", "login", "parameters", " ") to JsonPrimitive("x"),
                )
            changes.forEach { (path, value) ->
                val changed = created(password = null).with(listOf("content") + path) { value }
                assertEquals("$path $value", OpenedBackup.Unreadable, backups.open(changed, password = null))
            }
        }

    /** A later version has more parts, and an older one had fewer. */
    @Test
    fun `an unknown part is ignored, and a missing one leaves the setting of the phone`() =
        runTest {
            val file =
                created(password = null)
                    .with(listOf("content", "settings", "later")) { JsonPrimitive(1) }
                    .with(listOf("content", "settings", "appearance")) { null }
            phone.settings["appearance"] = "own"

            assertEquals(Outcome.Success(Unit), backups.restore(backups.opened(file)))
            assertEquals("own", phone.settings["appearance"])
        }

    /** The user would find out too late that the logins are not in the file. */
    @Test
    fun `a store that cannot be read gives no backup`() =
        runTest {
            phone.isLocked = true

            assertEquals(Outcome.Failure(StackError.StorageFailed), backups.create(PASSWORD))
        }

    @Test
    fun `a backup that the app could not read again is not written`() =
        runTest {
            phone.settings["appearance"] = "invalid"

            assertTrue(backups.create(PASSWORD) is Outcome.Failure)
        }

    @Test
    fun `two files with the same password have nothing in common`() =
        runTest {
            val (first, second) = List(2) { fileOf(created()) - "format" }

            assertEquals(emptySet<JsonElement>(), leaves(first) intersect leaves(second))
        }

    private fun leaves(file: Map<String, JsonElement>) =
        file.values.flatMap { (it.jsonObject - "rounds").values }.toSet()

    private suspend fun created(password: String? = PASSWORD) = backups.create(password).expectSuccess()

    private fun fileOf(bytes: ByteArray): JsonObject = checkNotNull(jsonIn(bytes.decodeToString())).jsonObject

    private fun JsonElement.bytes() = toString().encodeToByteArray()

    private fun ByteArray.with(
        path: List<String>,
        change: (JsonElement) -> JsonElement?,
    ): ByteArray = fileOf(this).changed(path, change).bytes()

    private fun String.flipped(byte: Int): String {
        val bytes = Base64.getDecoder().decode(this)
        val index = if (byte < 0) bytes.size + byte else byte
        bytes[index] = (bytes[index].toInt() xor 1).toByte()
        return Base64.getEncoder().encodeToString(bytes)
    }
}
