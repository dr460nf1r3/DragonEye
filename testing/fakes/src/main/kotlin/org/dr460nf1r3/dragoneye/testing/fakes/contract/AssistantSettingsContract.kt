package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.assistant.connection.Access
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiFormat
import org.dr460nf1r3.dragoneye.core.assistant.connection.ApiKey
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantSettings
import org.dr460nf1r3.dragoneye.core.assistant.connection.ConnectionId
import org.dr460nf1r3.dragoneye.core.assistant.connection.InvestigationChoice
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
    protected val profiles =
        FakeProfileStore(SAMPLE_PROFILE, SAMPLE_PROFILE.copy(id = WORK), SAMPLE_PROFILE.copy(id = LAB))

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

            assertEquals(SAVED, store.save(LARGER))

            assertEquals(listOf(LARGER, SECOND), store.connections.first())
            assertEquals(AssistantChoice(FIRST.id), store.choice(HOME).first())
        }

    @Test
    fun `another server turns the assistant off for each profile whose user did not agree to it`() =
        runTest {
            listOf("https://other.example.org", "https://models.example.org:8443").forEach { address ->
                store.save(FIRST)
                store.save(SECOND)
                store.update(HOME) { it.copy(connection = FIRST.id) }
                store.update(WORK) { AssistantChoice(FIRST.id, prompt = PROMPT) }
                store.update(WORK) { it.copy(access = Access.SUGGEST_CHANGES) }
                store.update(LAB) { it.copy(connection = SECOND.id) }
                val moved = FIRST.copy(address = address)

                assertEquals(SAVED, store.save(moved, agreedBy = HOME))

                assertEquals(listOf(moved, SECOND), store.connections.first())
                val left = AssistantChoice(connection = null, Access.SUGGEST_CHANGES, prompt = PROMPT)
                val choices = listOf(HOME, WORK, LAB).map { store.choice(it).first() }
                assertEquals(address, listOf(AssistantChoice(FIRST.id), left, AssistantChoice(SECOND.id)), choices)

                store.save(FIRST)
                assertEquals(null, store.choice(HOME).first().connection)
            }
        }

    @Test
    fun `another model, key, format or path of the same server keeps the assistant on`() =
        runTest {
            store.save(FIRST)
            store.update(HOME) { it.copy(connection = FIRST.id) }

            listOf(
                LARGER,
                FIRST.copy(key = ApiKey("example")),
                FIRST.copy(format = ApiFormat.OPENAI_CHAT),
                FIRST.copy(address = "https://MODELS.example.org:443/gateway"),
            ).forEach { changed ->
                store.save(changed)
                assertEquals("$changed", AssistantChoice(FIRST.id), store.choice(HOME).first())
            }
        }

    @Test
    fun `a deleted connection turns the assistant off only for the profiles that use it`() =
        runTest {
            store.save(FIRST)
            store.save(SECOND)
            store.update(HOME) { AssistantChoice(FIRST.id, prompt = PROMPT) }
            store.update(HOME) { it.copy(access = Access.SUGGEST_CHANGES) }
            store.update(WORK) { it.copy(connection = SECOND.id) }

            assertEquals(SAVED, store.delete(FIRST.id))

            assertEquals(listOf(SECOND), store.connections.first())
            val left = AssistantChoice(connection = null, Access.SUGGEST_CHANGES, prompt = PROMPT)
            assertEquals(left, store.choice(HOME).first())
            assertEquals(AssistantChoice(SECOND.id), store.choice(WORK).first())
        }

    /** The user agreed to free queries and to investigations for one model, and not for each later one. */
    @Test
    fun `another connection sets the access back and stops investigations, also if the caller asks for more`() =
        runTest {
            store.save(FIRST)
            store.save(SECOND)
            store.update(HOME) { it.copy(connection = FIRST.id) }
            store.update(HOME) { it.copy(access = Access.FREE_QUERIES) }
            store.update(HOME) { it.copy(prompt = PROMPT, investigation = INVESTIGATION) }
            val first =
                AssistantChoice(
                    connection = FIRST.id,
                    access = Access.FREE_QUERIES,
                    prompt = PROMPT,
                    investigation = INVESTIGATION,
                )
            assertEquals(first, store.choice(HOME).first())

            store.update(HOME) {
                it.copy(connection = SECOND.id, access = Access.FREE_QUERIES, investigation = INVESTIGATION)
            }
            val second =
                AssistantChoice(
                    connection = SECOND.id,
                    access = Access.READ_ONLY,
                    prompt = PROMPT,
                    investigation = NO_INVESTIGATION,
                )
            assertEquals(second, store.choice(HOME).first())

            store.update(HOME) { it.copy(access = Access.FREE_QUERIES) }
            store.update(HOME) { it.copy(connection = null) }
            store.update(HOME) { it.copy(connection = SECOND.id) }
            assertEquals(Access.READ_ONLY, store.choice(HOME).first().access)
        }

    /** The user agreed to the new server, and not to free queries from it or to investigations with it. */
    @Test
    fun `another server sets the access back and stops investigations for the profiles that agree now and later`() =
        runTest {
            store.save(FIRST)
            listOf(HOME, WORK).forEach { profile ->
                store.update(profile) { it.copy(connection = FIRST.id) }
                store.update(profile) { it.copy(access = Access.FREE_QUERIES, investigation = INVESTIGATION) }
            }
            store.save(LARGER, agreedBy = HOME)
            val kept = AssistantChoice(FIRST.id, Access.FREE_QUERIES, investigation = INVESTIGATION)
            assertEquals(kept, store.choice(HOME).first())

            store.save(LARGER.copy(address = "https://other.example.org"), agreedBy = HOME)
            store.update(WORK) { it.copy(connection = FIRST.id) }

            val left = AssistantChoice(FIRST.id, Access.READ_ONLY, investigation = NO_INVESTIGATION)
            assertEquals(left, store.choice(HOME).first())
            assertEquals(left, store.choice(WORK).first())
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
        private val LAB = ProfileId("lab")
        val FIRST: ModelConnection =
            ModelConnection(
                id = ConnectionId("first"),
                format = ApiFormat.ANTHROPIC,
                address = "https://models.example.org",
                model = "small",
            )
        val SECOND: ModelConnection = FIRST.copy(id = ConnectionId("second"), format = ApiFormat.OPENAI_CHAT)
        private val LARGER = FIRST.copy(model = "large")
        private val INVESTIGATION =
            InvestigationChoice(isOn = true, from = AlertSeverity.CRITICAL, mostInOneHour = 3)
        private val NO_INVESTIGATION = INVESTIGATION.copy(isOn = false)
        private const val PROMPT = "Be short."
        private val SAVED = Outcome.Success(Unit)
    }
}
