package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.FormOrigin
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.PrefilledWrites
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.finishWrite

/** Runs each write, and remembers how the ones with an origin ended, also after the end of the form. */
class FakePrefilledWrites : PrefilledWrites {
    /** True if the place that opened the form sent the change before. */
    var isSentBefore = false
    val ends = mutableListOf<End>()

    override suspend fun <V> write(
        origin: FormOrigin?,
        isSaved: (V) -> Boolean,
        write: suspend () -> Outcome<V>,
    ): Outcome<V> =
        when {
            origin == null -> {
                write()
            }

            isSentBefore -> {
                Outcome.Failure(StackError.AlreadyRequested)
            }

            else -> {
                finishWrite {
                    write().also { outcome ->
                        ends +=
                            End(
                                origin = origin,
                                isSaved = outcome is Outcome.Success && isSaved(outcome.value),
                                error = (outcome as? Outcome.Failure)?.error,
                            )
                    }
                }
            }
        }

    data class End(
        val origin: FormOrigin,
        val isSaved: Boolean = false,
        val error: StackError? = null,
    )
}
