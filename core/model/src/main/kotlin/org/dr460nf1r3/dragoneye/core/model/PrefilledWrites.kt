package org.dr460nf1r3.dragoneye.core.model

/** The write of a form that can have the values of another place, which can send the same change too. */
public interface PrefilledWrites {
    /**
     * Runs the [write] to its end, also if the caller ends before. For one [origin] only one write runs, here or at the
     * place that opened the form. The other one fails with [StackError.AlreadyRequested] and sends nothing. Without an
     * [origin] it only runs the [write].
     *
     * [isSaved] is false for an answer that changed nothing, for example a question to the user.
     */
    public suspend fun <T> write(
        origin: FormOrigin?,
        isSaved: (T) -> Boolean = { true },
        write: suspend () -> Outcome<T>,
    ): Outcome<T>
}
