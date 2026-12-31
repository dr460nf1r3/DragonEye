package org.dr460nf1r3.dragoneye.core.device.sealed

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.IOException
import java.security.InvalidKeyException
import java.security.ProviderException
import java.security.UnrecoverableKeyException

private val DONE = Outcome.Success(Unit)
private val FAILED = Outcome.Failure(StackError.StorageFailed)

/** Android lost the master key, so only the user can start again without the encrypted data. */
@RunWith(RobolectricTestRunner::class)
class LostKeyTest {
    @get:Rule
    internal val phone = SealedFilesRule()
    private val keys get() = File(phone.root, "keys")
    private val isMissing get() = phone.openKey.missing.value

    @Before
    fun saveAndRestart() {
        runTest {
            phone.save("secret")
            phone.restart()
        }
    }

    private suspend fun replace() = KeySetStorageKey(phone.openKey, phone.logger, phone.disk).replaceMissing()

    private suspend fun isSaved(name: String): Boolean =
        try {
            phone.save("next", name)
            true
        } catch (_: IOException) {
            false
        }

    private fun assertUnreadable() {
        assertThrows(IOException::class.java) { runTest { phone.load() } }
    }

    @Test
    fun `only the answer that there is no key counts as a lost key`() =
        runTest {
            phone.masterKey.lose()
            assertUnreadable()
            assertTrue(isMissing)

            val faults =
                listOf(ProviderException("busy"), UnrecoverableKeyException("busy"), InvalidKeyException("no"))
            faults.forEach { fault ->
                phone.masterKey.fault = fault
                assertUnreadable()
                assertEquals("$fault", false, isMissing)
            }
        }

    @Test
    fun `a new key gives empty files that work in this process and in the next one`() =
        runTest {
            phone.save("two", name = "other")
            phone.restart()
            phone.masterKey.lose()
            assertUnreadable()

            assertEquals(DONE, replace())

            assertEquals(false to "empty", isMissing to phone.load())
            phone.save("next")
            assertEquals("next", phone.load())
            phone.restart()
            assertEquals(listOf("next", "empty"), listOf(phone.load(), phone.load("other")))
        }

    /** The Keystore can be ready again while the question to the user is open. */
    @Test
    fun `a key that is back stays, and so does the content`() =
        runTest {
            phone.masterKey.isHidden = true
            assertUnreadable()
            assertTrue(isMissing)
            phone.masterKey.isHidden = false

            assertEquals(DONE, replace())

            assertEquals(false to "secret", isMissing to phone.load())
            assertEquals("a loaded key stays too", DONE, replace())
            phone.restart()
            assertEquals("secret", phone.load())
        }

    @Test
    fun `a keystore that does not answer makes no new key`() =
        runTest {
            phone.masterKey.isHidden = true
            assertUnreadable()
            phone.masterKey.fault = ProviderException("busy")

            assertEquals(FAILED, replace())

            phone.masterKey.fault = null
            phone.masterKey.isHidden = false
            assertEquals("secret", phone.load())
        }

    /** The user agreed already, so the next attempt needs no question. */
    @Test
    fun `the process can end between the new master key and the new key set`() =
        runTest {
            phone.masterKey.lose()
            assertUnreadable()
            phone.masterKey.create()
            phone.restart()

            assertEquals("empty", phone.load())
            phone.save("next")
            phone.restart()
            assertEquals("next", phone.load())
        }

    @Test
    fun `a key set that cannot be written is made at the next access`() =
        runTest {
            phone.masterKey.lose()
            assertUnreadable()
            val blocker = File(phone.root, "keys.new").apply { File(this, "full").mkdirs() }

            assertEquals(FAILED, replace())
            blocker.deleteRecursively()

            assertEquals("empty", phone.load())
            phone.save("next")
            phone.restart()
            assertEquals("next", phone.load())
            assertTrue(keys.exists())
        }

    /** Another store reads while the user confirms. Both must get the same key set. */
    @Test
    fun `an access during the change gets the new key`() =
        runTest {
            phone.masterKey.lose()
            assertUnreadable()
            val start = CompletableDeferred<Unit>()
            val readers =
                List(4) { index ->
                    async(phone.disk) {
                        start.await()
                        isSaved("file$index")
                    }
                }

            start.complete(Unit)
            assertEquals(DONE, replace())
            val saved = readers.map { it.await() }
            phone.restart()

            val expected = saved.map { if (it) "next" else "empty" }
            assertEquals(expected, saved.indices.map { phone.load("file$it") })
        }
}
