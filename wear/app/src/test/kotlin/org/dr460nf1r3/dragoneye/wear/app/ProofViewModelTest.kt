package org.dr460nf1r3.dragoneye.wear.app

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.wear.PhoneAnswer
import org.dr460nf1r3.dragoneye.core.wear.SyncProof
import org.dr460nf1r3.dragoneye.testing.fakes.FakePhoneLink
import org.dr460nf1r3.dragoneye.testing.fakes.MainDispatcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.Instant

class ProofViewModelTest {
    @get:Rule
    val main = MainDispatcher()

    private val phone = FakePhoneLink()
    private val viewModel = ProofViewModel(phone)
    private val proof = SyncProof(count = 1, Instant.parse("2026-12-27T12:30:05Z"))

    @Test
    fun `shows the data item of the phone without a question`() =
        runTest {
            phone.proof.value = proof

            assertEquals(ProofState(item = proof), viewModel.state.first { it.item != null })
        }

    @Test
    fun `asks one time and shows the answer`() =
        runTest {
            viewModel.ask()
            viewModel.ask()
            assertEquals(Question.Asked, viewModel.state.first { it.question != Question.Open }.question)

            phone.answer.complete(PhoneAnswer.Written(proof))

            val question = viewModel.state.first { it.question is Question.Answered }.question
            assertEquals(Question.Answered(PhoneAnswer.Written(proof)), question)
            assertEquals(1, phone.requests)
        }
}
