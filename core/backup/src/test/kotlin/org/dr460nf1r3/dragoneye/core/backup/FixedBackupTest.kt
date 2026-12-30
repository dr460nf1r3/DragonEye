package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

// The umlaut is two signs here, and one sign in the password that encrypted the file.
private const val PASSWORD = "Dra\u0308chen feuer 1" // trufflehog:ignore

/**
 * Another implementation of the format wrote the file, with the library `cryptography` of Python. A user can have such
 * a file for years, so this test may only get more files and never another one.
 */
class FixedBackupTest {
    private val file = checkNotNull(javaClass.getResource("/format-1.dragoneye")).readBytes()

    @Test
    fun `a file of the first format stays readable`() =
        runTest {
            val phone = MemoryPhone()
            val backup = phone.backups().opened(file, PASSWORD)
            phone.backups().restore(backup)

            assertEquals(Instant.parse("2027-01-02T03:04:05Z") to "0.3.0", backup.createdAt to backup.appVersion)
            assertEquals(mapOf("appearance" to "light", "app-lock" to "off"), phone.settings)
            assertEquals(
                FULL_PROFILE.copy(login = LOGIN).toEntry(),
                phone.list.profiles
                    .single()
                    .toEntry(),
            )
            assertEquals(listOf("token-of-work", "up"), phone.sessions.values + phone.queries.values)
        }

    /** The usual number of rounds is a part of the protection of the logins. */
    @Test
    fun `a new file has the rounds of the specification`() =
        runTest {
            val text = String(checkNotNull(BackupFormat(MemoryPhone().parts(), BackupCipher()).write(EMPTY, PASSWORD)))

            assertEquals(true, "\"rounds\":600000" in text)
        }

    private companion object {
        val LOGIN = LoginMethod.Oidc(issuer = "https://auth.work.example", clientId = "app")
        val EMPTY =
            BackupContent(version = "0.3.0", createdAt = Instant.EPOCH, settings = emptyMap(), profiles = emptyList())
    }
}
