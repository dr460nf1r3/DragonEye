package org.dr460nf1r3.dragoneye.relay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.nio.file.attribute.PosixFilePermissions
import kotlin.io.path.setPosixFilePermissions
import kotlin.io.path.writeText

class SharedSecretTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val text = "0123456789abcdef".repeat(2)

    @Test
    fun `accepts only the secret of the file`() {
        val secret = read("$text\n")

        assertTrue(secret.accepts("Bearer $text"))
        listOf(null, "", "Bearer ", text, "Bearer ${text}0", "Bearer ${text.dropLast(1)}", "Basic $text")
            .forEach { assertFalse(it.orEmpty(), secret.accepts(it)) }
    }

    @Test
    fun `refuses a secret that somebody can guess`() {
        listOf("", "\n", text.dropLast(1)).forEach { content ->
            val error = assertThrows(IllegalArgumentException::class.java) { read(content) }
            assertFalse(content.isNotBlank() && content in error.message.orEmpty())
        }
    }

    /** Alertmanager can read the file through a group, but not each user of the machine. */
    @Test
    fun `refuses a file that everybody can read`() {
        listOf("rw-------", "r--r-----").forEach { read(text, permissions = it) }

        listOf("rw-r--r--", "rw-----w-").forEach { permissions ->
            val error = assertThrows(IllegalArgumentException::class.java) { read(text, permissions) }
            assertTrue(error.message, "chmod o=" in error.message.orEmpty())
        }
    }

    /** Alertmanager could read the history with the token, and each phone could write to it with the secret. */
    @Test
    fun `the webhook and the app need different secrets`() {
        val other = read(text.reversed())
        RelaySecrets(webhook = read(text), access = other)

        assertThrows(IllegalArgumentException::class.java) { RelaySecrets(webhook = read(text), access = read(text)) }
    }

    @Test
    fun `does not show its value`() {
        assertEquals(false, text in "${read(text)}")
    }

    private fun read(
        content: String,
        permissions: String = "rw-------",
    ): SharedSecret {
        val file = folder.newFile().toPath()
        file.writeText(content)
        file.setPosixFilePermissions(PosixFilePermissions.fromString(permissions))
        return SharedSecret.read(file)
    }
}
