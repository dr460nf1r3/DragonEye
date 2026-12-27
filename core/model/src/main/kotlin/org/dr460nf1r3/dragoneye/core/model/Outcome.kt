package org.dr460nf1r3.dragoneye.core.model

/** The result of a call across a module border. Such a call does not throw. */
public sealed interface Outcome<out T> {
    public data class Success<T>(
        val value: T,
    ) : Outcome<T>

    public data class Failure(
        val error: StackError,
    ) : Outcome<Nothing>
}

/** Continues with the value of a success. A failure stays as it is. */
public inline fun <T, R> Outcome<T>.then(next: (T) -> Outcome<R>): Outcome<R> =
    when (this) {
        is Outcome.Success -> next(value)
        is Outcome.Failure -> this
    }
