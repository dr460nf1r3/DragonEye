package org.dr460nf1r3.dragoneye.wear.app

import org.dr460nf1r3.dragoneye.core.wear.PhoneAnswer

internal sealed interface Question {
    data object Open : Question

    data object Asked : Question

    data class Answered(
        val answer: PhoneAnswer,
    ) : Question
}
