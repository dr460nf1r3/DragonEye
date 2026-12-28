package org.dr460nf1r3.dragoneye.core.transform

/** Why a step cannot change its frames, in words that the user reads next to the name of the step. */
internal class TransformationProblem(
    message: String,
) : Exception(message)
