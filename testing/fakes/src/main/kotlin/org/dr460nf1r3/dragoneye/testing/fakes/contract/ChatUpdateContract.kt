package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.chat.Chat
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatStore
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.testing.fakes.sampleChat
import org.junit.Assert.assertEquals
import org.junit.Test

/** The part of the [ChatStoreContract] about [ChatStore.update]. */
abstract class ChatUpdateContract {
    protected val home = ProfileId("home")
    protected val work = ProfileId("work")
    protected abstract val store: ChatStore

    private val first = sampleChat("a", home)

    @Test
    fun `an update gives back the chat of before and makes it the first`() =
        runTest {
            listOf("a", "b").forEach { store.save(sampleChat(it, home)) }

            val before = store.update(home, ChatId("a")) { it.longer() }

            assertEquals(Outcome.Success(first), before)
            assertEquals(listOf(first.longer(), sampleChat("b", home)), store.chats(home).first())
        }

    @Test
    fun `an update without a difference keeps the order`() =
        runTest {
            listOf("a", "b").forEach { store.save(sampleChat(it, home)) }

            assertEquals(Outcome.Success(first), store.update(home, ChatId("a")) { it.copy() })

            assertEquals(listOf("b", "a"), ids(home))
        }

    @Test
    fun `an update does not bring a deleted chat back`() =
        runTest {
            listOf("a", "b").forEach { store.save(sampleChat(it, home)) }
            store.delete(home, ChatId("a"))

            assertEquals(Outcome.Success(null), store.update(home, ChatId("a")) { it.longer() })
            assertEquals(Outcome.Success(null), store.update(work, ChatId("b")) { it.longer() })

            assertEquals(listOf(sampleChat("b", home)), store.chats(home).first())
            assertEquals(emptyList<String>(), ids(work))
        }

    @Test
    fun `two updates at the same time are both kept`() =
        runTest {
            store.save(first.copy(title = ""))

            List(2) { launch { store.update(home, ChatId("a")) { it.copy(title = it.title + "+") } } }.joinAll()

            assertEquals(listOf("++"), store.chats(home).first().map { it.title })
        }

    protected suspend fun ids(profile: ProfileId): List<String> = store.chats(profile).first().map { it.id.value }

    private fun Chat.longer() = copy(title = "Longer")
}
