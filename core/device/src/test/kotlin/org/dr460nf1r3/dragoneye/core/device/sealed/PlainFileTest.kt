package org.dr460nf1r3.dragoneye.core.device.sealed

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.KeyStoreException
import java.security.ProviderException

/** An older version of the app wrote the file without encryption. */
@RunWith(RobolectricTestRunner::class)
class PlainFileTest {
    @get:Rule
    internal val phone = SealedFilesRule()

    @Test
    fun `the first read moves the content into the encrypted file`() =
        runTest {
            writePlain("web-1")
            File("${phone.plainFile.path}.tmp").writeText("web-1")

            assertEquals("web-1", phone.load("moved"))

            assertEquals(emptyList<String>(), phone.content().filter { "web-1" in it || "moved.json" in it })
            phone.restart()
            assertEquals("web-1", phone.load("moved"))
        }

    @Test
    fun `the start of the app moves the content without a read`() =
        runTest {
            writePlain("web-1")

            phone.storage().movePlainFiles()

            assertEquals(false, phone.plainFile.exists())
            phone.restart()
            assertEquals("web-1", phone.load("moved"))
        }

    /** DataStore of the older version wrote it first, and the app can end before the file has its name. */
    @Test
    fun `the start of the app deletes what a write without encryption left`() =
        runTest {
            val leftover = File("${phone.plainFile.path}.tmp")
            leftover.parentFile?.mkdirs()
            leftover.writeText("web-1")

            phone.storage().movePlainFiles()

            assertEquals(false, leftover.exists())
        }

    /** The app can end between the write and the delete. */
    @Test
    fun `a plain file that stayed does not replace what is newer`() =
        runTest {
            phone.save("new", name = "moved")
            phone.restart()
            writePlain("old")

            assertEquals("new", phone.load("moved"))
            assertEquals(false, phone.plainFile.exists())
        }

    @Test
    fun `the plain file stays until the keystore works`() =
        runTest {
            writePlain("web-1")
            phone.masterKey.fault = ProviderException("busy")
            phone.storage().movePlainFiles()
            assertEquals(true, phone.plainFile.exists())

            phone.masterKey.fault = null
            phone.restart()
            phone.storage().movePlainFiles()

            assertEquals("web-1", phone.load("moved"))
            assertEquals(false, phone.plainFile.exists())
        }

    @Test
    fun `a damaged plain file goes and leaves the default value`() =
        runTest {
            phone.plainFile.parentFile?.mkdirs()
            phone.plainFile.writeText("{")

            assertEquals("empty", phone.load("moved"))
            assertEquals(false, phone.plainFile.exists())
        }

    @Test
    fun `without a plain file, the start writes nothing`() =
        runTest {
            phone.storage().movePlainFiles()

            assertEquals(emptyList<String>(), phone.content())
        }

    @Test(expected = IOException::class)
    fun `a phone that makes no key gives the error of a file`() =
        runTest {
            phone.masterKey.fault = KeyStoreException("no keystore")

            phone.save("secret")
        }

    @Test(expected = IOException::class)
    fun `a phone that cannot use its new key gives the error of a file`() =
        runTest {
            phone.masterKey.encryptionFault = GeneralSecurityException("no answer")

            phone.save("secret")
        }

    private fun writePlain(text: String) {
        phone.plainFile.parentFile?.mkdirs()
        phone.plainFile.writeText("\"$text\"")
    }
}
