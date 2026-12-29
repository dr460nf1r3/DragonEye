package org.dr460nf1r3.dragoneye.core.device.sealed

import android.security.KeyStoreException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.IOException
import java.security.InvalidKeyException
import java.security.ProviderException

@RunWith(RobolectricTestRunner::class)
class EncryptedStorageTest {
    @get:Rule
    internal val phone = SealedFilesRule()

    @Test
    fun `keeps a value after a restart and shows it in no file`() =
        runTest {
            assertEquals("empty", phone.load())

            phone.save("refresh-secret")
            phone.restart()

            assertEquals("refresh-secret", phone.load())
            assertTrue(phone.content().isNotEmpty())
            assertEquals(emptyList<String>(), phone.content().filter { "refresh-secret" in it })
        }

    @Test
    fun `gives the same store for the same name`() =
        runTest {
            phone.save("one")
            phone.save("two", name = "other")

            assertEquals(listOf("one", "two"), listOf(phone.load(), phone.load("other")))
        }

    @Test
    fun `a damaged file has the default value and can be used again`() =
        runTest {
            phone.save("secret")
            phone.restart()
            File(phone.root, "sealed/sessions").writeText("damaged")

            assertEquals("empty", phone.load())

            phone.save("next")
            phone.restart()
            assertEquals("next", phone.load())
        }

    @Test
    fun `refuses the content of another file`() =
        runTest {
            phone.save("secret")
            phone.restart()
            File(phone.root, "sealed/sessions").copyTo(File(phone.root, "sealed/other"))

            assertEquals("empty", phone.load("other"))
        }

    @Test
    fun `starts empty when the content has the form of another version`() =
        runTest {
            phone.save("text")
            val storage = phone.storage()

            val number = storage.open("sessions", JsonDataSerializer(serializer<Int>(), 7))

            assertEquals(7, number.updateData { it })
        }

    /** The Keystore can also give this answer during a fault, so it does not prove that the key is lost. */
    @Test
    fun `keeps the content and gives an error while the keystore does not know the master key`() =
        runTest {
            phone.save("secret")
            phone.restart()

            phone.masterKey.isHidden = true
            assertTrue(phone.isUnreadable())
            phone.masterKey.isHidden = false

            assertEquals("secret", phone.load())
        }

    @Test
    fun `asks a keystore that does not know the master key one more time`() =
        runTest {
            phone.save("secret")
            phone.restart()
            phone.masterKey.missedAnswers = 1

            assertEquals("secret", phone.load())
        }

    @Test
    fun `starts empty and says so when another master key is in the place of the first one`() =
        runTest {
            phone.save("secret")
            phone.restart()
            phone.masterKey.create()

            assertEquals("empty", phone.load())
            assertEquals(1, phone.logger.lines.count { "is lost" in it })

            phone.save("next")
            phone.restart()
            assertEquals("next", phone.load())
        }

    @Test
    fun `starts empty when the key set is damaged`() =
        runTest {
            phone.save("secret")
            phone.restart()
            File(phone.root, "keys").writeText("damaged")

            assertEquals("empty", phone.load())
        }

    @Test
    fun `keeps the content when the keystore has a fault that ends`() =
        runTest {
            listOf(ProviderException("busy"), InvalidKeyException(hardwareBusy())).forEach { fault ->
                phone.save("secret")
                phone.restart()

                phone.masterKey.fault = fault
                assertTrue("$fault", phone.isUnreadable())
                phone.masterKey.fault = null

                assertEquals("secret", phone.load())
            }
        }

    /** For example when the user deletes a profile that has no kept choices. */
    @Test
    fun `a change without a new value needs no key and writes nothing`() =
        runTest {
            phone.save("empty")

            assertEquals(emptyList<String>(), phone.content())
        }

    private suspend fun SealedFilesRule.isUnreadable(): Boolean =
        try {
            load().isEmpty()
        } catch (_: IOException) {
            true
        }

    private fun hardwareBusy(): KeyStoreException =
        KeyStoreException::class.java
            .getConstructor(Int::class.javaPrimitiveType, String::class.java)
            .newInstance(HARDWARE_BUSY, "busy")

    private companion object {
        /** `KM_ERROR_SECURE_HW_BUSY`, which is not public. */
        const val HARDWARE_BUSY = -48
    }
}
