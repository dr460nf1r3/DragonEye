package org.dr460nf1r3.dragoneye.core.device.sealed

import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.core.dashboard.ChoiceStore
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.contract.ChoiceStoreContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

private val FAILED = Outcome.Failure(StackError.StorageFailed)

@RunWith(RobolectricTestRunner::class)
class EncryptedChoiceStoreTest : ChoiceStoreContract() {
    @get:Rule
    internal val phone = SealedFilesRule()
    private var user: String? = "dragon"
    private val owners =
        object : ProfileOwners {
            override fun owner(profile: Profile) = flowOf(user)
        }
    private val choices get() = EncryptedChoiceStore(phone.storage(), phone.logger, owners)
    override val store: ChoiceStore get() = choices

    /** The provider can end a session without a sign-out, and the next user can be another one. */
    @Test
    fun `gives a choice only to the user who made it`() =
        runTest {
            store.write(home, "node", choosing("a"))

            user = null
            store.write(home, "disk", choosing("b"))
            assertNull(store.read(home, "node"))
            user = "dragon"
            assertEquals(listOf(choosing("a"), null), listOf("node", "disk").map { store.read(home, it) })

            user = "editor"
            assertNull(store.read(home, "node"))
            store.write(home, "disk", choosing("c"))
            user = "dragon"
            assertEquals(listOf(null, null), listOf("node", "disk").map { store.read(home, it) })
        }

    /** A value can be the name of a customer or of a host. */
    @Test
    fun `keeps the choice after a restart and shows it in no file`() =
        runTest {
            store.write(home, "node", choosing("secret-host"))
            phone.restart()

            assertEquals(choosing("secret-host"), store.read(home, "node"))
            assertEquals(emptyList<String>(), phone.content().filter { "secret-host" in it || "node" in it })
        }

    /** The end of a login also deletes the choices, and a full disk must not stop it. */
    @Test
    fun `a full disk stops no change and the log has no value`() =
        runTest {
            store.write(home, "node", choosing("secret-host"))
            val changes =
                listOf(
                    suspend { store.write(home, "node", choosing("other-host")) },
                    suspend { store.delete(home, "node") },
                    suspend { assertEquals(FAILED, choices.forget(home.id, ProfileEnd.SIGNED_OUT)) },
                )

            changes.forEach { change ->
                File(phone.root, "sealed/choices.tmp").mkdir()
                change()
            }

            assertEquals(choosing("secret-host"), store.read(home, "node"))
            assertEquals(changes.size, phone.logger.lines.size)
            assertNoHostInLog()
        }

    @Test
    fun `the log has no value of a choice that another version of the app wrote`() =
        runTest {
            val file = phone.storage().open("choices", JsonDataSerializer(JsonElement.serializer(), JsonNull))
            listOf(
                """{"profiles": {"home": {"node": {"values": {"job": "secret-host"}}}}}""",
                """{"profiles": {"home": {"node": "secret-host"}}}""",
                """["secret-host"]""",
            ).forEach { text ->
                file.updateData { Json.parseToJsonElement(text) }

                assertNull(text, store.read(home, "node"))
            }
            assertEquals(3, phone.logger.lines.size)
            assertNoHostInLog()
        }

    @Test
    fun `a damaged file has no choice`() =
        runTest {
            store.write(home, "node", choosing("a"))
            phone.restart()
            File(phone.root, "sealed/choices").writeText("damaged")

            assertNull(store.read(home, "node"))
            assertTrue(phone.logger.lines.isNotEmpty())
        }

    private fun assertNoHostInLog() = assertEquals(emptyList<String>(), phone.logger.lines.filter { "host" in it })
}
