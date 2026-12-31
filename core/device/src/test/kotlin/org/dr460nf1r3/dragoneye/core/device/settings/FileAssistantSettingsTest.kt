package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiKey
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.device.sealed.SealedFilesRule
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.PendingEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.contract.AssistantSettingsContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.security.ProviderException

private const val KEY = "model-secret" // trufflehog:ignore
private const val PROMPT = "Answer as a dragon."

@RunWith(RobolectricTestRunner::class)
class FileAssistantSettingsTest : AssistantSettingsContract() {
    @get:Rule
    internal val phone = SealedFilesRule()
    private val pending = MutableStateFlow(emptySet<PendingEnd>())
    private lateinit var file: FileAssistantSettings
    override val store: AssistantSettings get() = file
    private val chosen =
        AssistantChoice(
            connection = FIRST.id,
            access = Access.SUGGEST_CHANGES,
            prompt = PROMPT,
            areChatsKept = false,
        )

    @Before
    fun openStore() {
        file =
            FileAssistantSettings(
                storage = phone.storage(),
                profiles = profiles,
                pending = pending,
                logger = phone.logger,
            )
    }

    // Another connection sets the access back, so it comes after the connection.
    private suspend fun AssistantSettings.choose(profile: ProfileId) {
        update(profile) { it.copy(connection = chosen.connection) }
        update(profile) { chosen }
    }

    private suspend fun restart() {
        phone.restart()
        openStore()
    }

    /** The directory has the same effect as a full disk. */
    override fun setFull(isFull: Boolean) {
        val blocked = File(phone.root, "sealed/assistant.tmp")
        assertTrue(if (isFull) File(blocked, "content").mkdirs() else blocked.deleteRecursively())
    }

    @Test
    fun `keeps all values after a restart, and no file or log has a readable one`() =
        runTest {
            val connection = FIRST.copy(key = ApiKey(KEY), areUserCertificatesTrusted = true)
            store.save(connection)
            store.choose(HOME)
            restart()

            assertEquals(listOf(connection), store.connections.first())
            assertEquals(chosen, store.choice(HOME).first())
            val readable = listOf(KEY, PROMPT, FIRST.address)
            val written = phone.content() + phone.logger.lines
            assertEquals(emptyList<String>(), readable.filter { text -> written.any { text in it } })
        }

    @Test
    fun `the end of a session changes nothing, and another stack turns the assistant off`() =
        runTest {
            store.save(FIRST)
            store.choose(WORK)
            val left =
                ProfileEnd.entries.associateWith { end ->
                    store.choose(HOME)
                    assertEquals(Outcome.Success(Unit), file.forget(HOME, end))
                    store.choice(HOME).first()
                }

            val expected =
                mapOf(
                    ProfileEnd.SIGNED_OUT to chosen,
                    ProfileEnd.SESSION_ENDED to chosen,
                    ProfileEnd.MOVED to chosen.copy(connection = null),
                    ProfileEnd.DELETED to AssistantChoice(),
                )
            assertEquals(expected, left)
            assertEquals(chosen, store.choice(WORK).first())
            assertEquals(listOf(FIRST), store.connections.first())
        }

    /** The first question to the new stack could otherwise come before the end is written. */
    @Test
    fun `an end that is still pending counts already`() =
        runTest {
            store.save(FIRST)
            store.choose(HOME)
            val seen =
                ProfileEnd.entries.associateWith { end ->
                    pending.value = setOf(PendingEnd(HOME, end))
                    store.choice(HOME).first() to file.savedChoice(HOME)
                }

            val moved = chosen.copy(connection = null)
            val expected =
                mapOf(
                    ProfileEnd.SIGNED_OUT to (chosen to Outcome.Success(chosen)),
                    ProfileEnd.SESSION_ENDED to (chosen to Outcome.Success(chosen)),
                    ProfileEnd.MOVED to (moved to Outcome.Success(moved)),
                    ProfileEnd.DELETED to (AssistantChoice() to Outcome.Success(null)),
                )
            assertEquals(expected, seen)
        }

    @Test
    fun `a screen gets the connections as soon as the phone can read them`() =
        runTest {
            store.save(FIRST)
            restart()
            phone.masterKey.fault = ProviderException("busy")

            val seen =
                store.connections
                    .onEach { phone.masterKey.fault = null }
                    .take(2)
                    .toList()

            assertEquals(listOf(emptyList<ModelConnection>(), listOf(FIRST)), seen)
        }
}
