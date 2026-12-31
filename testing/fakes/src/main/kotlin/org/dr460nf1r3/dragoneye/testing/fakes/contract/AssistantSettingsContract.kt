package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test

abstract class AssistantSettingsContract : StorageContract() {
    protected abstract val store: AssistantSettings

    /** The profiles that the [store] knows. */
    protected val profiles = FakeProfileStore(SAMPLE_PROFILE, SAMPLE_PROFILE.copy(id = WORK))

    @Test
    fun `a new store has no connection, and the assistant is off`() =
        runTest {
            assertEquals(emptyList<ModelConnection>(), store.connections.first())
            assertEquals(AssistantChoice(), store.choice(HOME).first())
        }

    @Test
    fun `a changed connection keeps its place and the profiles that use it`() =
        runTest {
            store.save(FIRST)
            store.save(SECOND)
            store.update(HOME) { it.copy(connection = FIRST.id) }

            assertEquals(SAVED, store.save(FIRST.copy(model = "large")))

            assertEquals(listOf(FIRST.copy(model = "large"), SECOND), store.connections.first())
            assertEquals(AssistantChoice(FIRST.id), store.choice(HOME).first())
        }

    @Test
    fun `a deleted connection turns the assistant off only for the profiles that use it`() =
        runTest {
            store.save(FIRST)
            store.save(SECOND)
            store.update(HOME) { AssistantChoice(FIRST.id, Access.SUGGEST_CHANGES, prompt = PROMPT) }
            store.update(WORK) { it.copy(connection = SECOND.id) }

            assertEquals(SAVED, store.delete(FIRST.id))

            assertEquals(listOf(SECOND), store.connections.first())
            val left = AssistantChoice(connection = null, Access.SUGGEST_CHANGES, prompt = PROMPT)
            assertEquals(left, store.choice(HOME).first())
            assertEquals(AssistantChoice(SECOND.id), store.choice(WORK).first())
        }

    /** The settings can delete a connection while the sheet of a profile is open. */
    @Test
    fun `a choice of a connection that is gone leaves the assistant off, also when the connection comes back`() =
        runTest {
            store.save(FIRST)
            store.update(HOME) { it.copy(connection = FIRST.id) }
            store.delete(FIRST.id)

            store.update(WORK) { it.copy(connection = FIRST.id) }
            assertEquals(null, store.choice(WORK).first().connection)

            store.save(FIRST)
            assertEquals(null, store.choice(HOME).first().connection)
        }

    @Test
    fun `two changes at the same time are both kept`() =
        runTest {
            store.save(FIRST)
            listOf<(AssistantChoice) -> AssistantChoice>(
                { it.copy(connection = FIRST.id) },
                { it.copy(areChatsKept = false) },
                { it.copy(prompt = PROMPT) },
            ).map { change -> launch { store.update(HOME, change) } }.forEach { it.join() }

            val expected = AssistantChoice(FIRST.id, prompt = PROMPT, areChatsKept = false)
            assertEquals(expected, store.choice(HOME).first())
        }

    @Test
    fun `a write that fails is an answer and changes nothing`() =
        runTest {
            store.save(FIRST)
            store.update(HOME) { it.copy(connection = FIRST.id) }
            setFull(true)

            val answers = listOf(store.save(SECOND), store.delete(FIRST.id), store.update(HOME) { AssistantChoice() })
            assertEquals(List(3) { FAILED }, answers)
            assertEquals(listOf(FIRST), store.connections.first())
            assertEquals(AssistantChoice(FIRST.id), store.choice(HOME).first())

            setFull(false)
            assertEquals(SAVED, store.save(SECOND))
            assertEquals(listOf(FIRST, SECOND), store.connections.first())
        }

    @Test
    fun `a choice for a deleted profile is refused and leaves nothing`() =
        runTest {
            profiles.delete(HOME)

            assertEquals(FAILED, store.update(HOME) { it.copy(areChatsKept = false) })
            assertEquals(AssistantChoice(), store.choice(HOME).first())
        }

    protected companion object {
        val HOME: ProfileId = SAMPLE_PROFILE.id
        val WORK: ProfileId = ProfileId("work")
        val FIRST: ModelConnection =
            ModelConnection(
                id = ConnectionId("first"),
                format = ApiFormat.ANTHROPIC,
                address = "https://models.example.org",
                model = "small",
            )
        val SECOND: ModelConnection = FIRST.copy(id = ConnectionId("second"), format = ApiFormat.OPENAI_CHAT)
        private const val PROMPT = "Be short."
        private val SAVED = Outcome.Success(Unit)
    }
}
