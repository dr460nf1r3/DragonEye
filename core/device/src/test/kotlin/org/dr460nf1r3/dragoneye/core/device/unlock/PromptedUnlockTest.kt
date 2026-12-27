package org.dr460nf1r3.dragoneye.core.device.unlock

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PromptedUnlockTest {
    private val unlock = PromptedUnlock()
    private var prompts = 0

    @Test
    fun `refuses a request without a prompt on the screen`() =
        runTest {
            assertEquals(UnlockResult.NoPrompt, unlock.request())

            unlock.attach { prompts++ }
            unlock.detach()
            assertEquals(UnlockResult.NoPrompt, unlock.request())
            assertEquals(0, prompts)
        }

    @Test
    fun `gives the answer of the prompt`() =
        runTest {
            unlock.attach { prompts++ }
            val answers =
                listOf(UnlockResult.Unlocked, UnlockResult.Dismissed, UnlockResult.Failed("Too many attempts"))
            answers.forEach { answer ->
                val request = async { unlock.request() }
                runCurrent()
                assertFalse("$answer", request.isCompleted)

                unlock.answer(answer)
                assertEquals(answer, request.await())
            }
            assertEquals(3, prompts)
        }

    @Test
    fun `an answer that nobody waits for unlocks no later request`() =
        runTest {
            unlock.attach { prompts++ }
            unlock.answer(UnlockResult.Unlocked)

            val request = async { unlock.request() }
            runCurrent()
            assertFalse(request.isCompleted)
            request.cancel()
        }

    @Test
    fun `a screen that goes away refuses the open request`() =
        runTest {
            unlock.attach { prompts++ }
            val request = async { unlock.request() }
            runCurrent()

            unlock.detach()

            assertEquals(UnlockResult.Dismissed, request.await())
        }

    @Test
    fun `a second request waits for the first one`() =
        runTest {
            unlock.attach { prompts++ }
            val requests = List(2) { async { unlock.request() } }
            runCurrent()
            assertEquals(1, prompts)

            unlock.answer(UnlockResult.Unlocked)
            runCurrent()
            assertEquals(listOf(true, false), requests.map { it.isCompleted })
            unlock.answer(UnlockResult.Dismissed)
            assertEquals(UnlockResult.Dismissed, requests[1].await())
        }
}
