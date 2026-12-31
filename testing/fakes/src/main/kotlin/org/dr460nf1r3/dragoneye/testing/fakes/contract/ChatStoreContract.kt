package org.dr460nf1r3.dragoneye.testing.fakes.contract

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.assistant.AssistantLimits
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatId
import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatStore
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.sampleChat
import org.junit.Assert.assertEquals
import org.junit.Test

/** What each [ChatStore] does. A subclass runs these tests on its store, so a fake cannot differ from the files. */
abstract class ChatStoreContract {
    protected val home = ProfileId("home")
    protected val work = ProfileId("work")
    protected abstract val store: ChatStore

    protected abstract fun repairWrites()

    /** The next write fails. */
    protected abstract fun breakWrites()

    @Test
    fun `gives back the whole chat, only for its profile`() =
        runTest {
            assertEquals(emptyList<Any>(), store.chats(home).first())

            store.save(sampleChat("a", home))
            store.save(sampleChat("b", work))

            assertEquals(listOf(sampleChat("a", home)), store.chats(home).first())
            assertEquals(listOf(sampleChat("b", work)), store.chats(work).first())
        }

    @Test
    fun `a chat that is saved again replaces the earlier one and is the first`() =
        runTest {
            store.save(sampleChat("a", home))
            store.save(sampleChat("b", home))
            val longer = sampleChat("a", home).copy(title = "Longer")

            store.save(longer)

            assertEquals(listOf(longer, sampleChat("b", home)), store.chats(home).first())
        }

    @Test
    fun `the chat that nobody saved for the longest time makes room`() =
        runTest {
            store.save(sampleChat("other", work))
            repeat(AssistantLimits.KEPT_CHATS) { store.save(sampleChat("$it", home)) }
            store.save(sampleChat("0", home))

            store.save(sampleChat("new", home))

            assertEquals(listOf("new", "0") + (AssistantLimits.KEPT_CHATS - 1 downTo 2).map { "$it" }, ids(home))
            assertEquals(listOf("other"), ids(work))
        }

    @Test
    fun `deletes one chat or all chats of a profile`() =
        runTest {
            listOf("a", "b").forEach { store.save(sampleChat(it, home)) }
            store.save(sampleChat("c", work))

            store.delete(home, ChatId("a"))
            assertEquals(Outcome.Success(Unit), store.delete(home, ChatId("unknown")))
            assertEquals(listOf("b"), ids(home))

            store.deleteAll(home)
            assertEquals(emptyList<String>(), ids(home))
            assertEquals(listOf("c"), ids(work))
        }

    @Test
    fun `two chats at the same time are both kept`() =
        runTest {
            listOf("a", "b").map { launch { store.save(sampleChat(it, home)) } }.joinAll()

            assertEquals(setOf("a", "b"), ids(home).toSet())
        }

    @Test
    fun `a write that fails is an answer, and the next one works`() =
        runTest {
            store.save(sampleChat("a", home))
            breakWrites()
            assertEquals(Outcome.Failure(StackError.StorageFailed), store.save(sampleChat("b", home)))
            assertEquals(listOf("a"), ids(home))

            repairWrites()
            assertEquals(Outcome.Success(Unit), store.save(sampleChat("b", home)))
            assertEquals(listOf("b", "a"), ids(home))
        }

    private suspend fun ids(profile: ProfileId): List<String> = store.chats(profile).first().map { it.id.value }
}
