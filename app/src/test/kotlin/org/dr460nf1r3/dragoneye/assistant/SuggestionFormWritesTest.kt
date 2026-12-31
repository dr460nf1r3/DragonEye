package org.dr460nf1r3.dragoneye.assistant

import androidx.navigation3.runtime.NavKey
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.engine.ChatServices
import org.dr460nf1r3.dragoneye.core.assistant.engine.OpenChats
import org.dr460nf1r3.dragoneye.core.assistant.engine.SuggestionWrites
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestedAction
import org.dr460nf1r3.dragoneye.core.assistant.suggest.Suggestion
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionId
import org.dr460nf1r3.dragoneye.core.assistant.suggest.SuggestionStatus
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.feature.assistant.chat.SuggestionForm
import org.dr460nf1r3.dragoneye.feature.query.navigation.ConsoleKey
import org.dr460nf1r3.dragoneye.navigation.BackStackNavigator
import org.dr460nf1r3.dragoneye.testing.fakes.FakeAssistantSettings
import org.dr460nf1r3.dragoneye.testing.fakes.FakeChatStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeModelClient
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.own
import org.dr460nf1r3.dragoneye.testing.fakes.sampleChat
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

private val QUERY =
    SuggestedAction.SaveQuery(
        QueryLog.Saved(name = "Down", expression = "up == 0", mode = ConsoleQuery.Mode.TABLE),
    )
private val SAVED = Outcome.Success(Unit)

class SuggestionFormWritesTest {
    private val chats = FakeChatStore()

    @Test
    fun `the write of an opened form changes its suggestion`() =
        runTest {
            val chat = sampleChat(id = "a/b")
            val suggestion = Suggestion(id = SuggestionId(12), action = QUERY, checkedAt = Instant.EPOCH)
            chats.save(chat.copy(turns = chat.turns.map { it.copy(suggestions = listOf(suggestion)) }))
            val backStack = mutableListOf<NavKey>()
            BackStackNavigator(backStack).openForm(SuggestionForm(ChatId("a/b"), SuggestionId(12)), QUERY)
            val origin = (backStack.single() as ConsoleKey).prefill?.origin
            var atRequest: SuggestionStatus? = null

            val outcome =
                writes().write(origin) {
                    atRequest = status()
                    SAVED
                }

            assertEquals(SAVED, outcome)
            assertEquals(SuggestionStatus.Running to SuggestionStatus.Changed, atRequest to status())
        }

    @Test
    fun `a form that the user opened only writes`() =
        runTest {
            assertEquals(SAVED, writes().write(origin = null) { SAVED })
        }

    private fun TestScope.writes(): SuggestionFormWrites {
        val services =
            ChatServices(
                own = FakeProfileStore(SAMPLE_PROFILE).own(),
                models = FakeModelClient(),
                settings = FakeAssistantSettings(),
                chats = chats,
                open = OpenChats(),
            )
        return SuggestionFormWrites(SuggestionWrites(services, backgroundScope))
    }

    private suspend fun status(): SuggestionStatus =
        chats
            .chats(SAMPLE_PROFILE.id)
            .first()
            .single()
            .turns
            .single()
            .suggestions
            .single()
            .status
}
