package org.dr460nf1r3.dragoneye.testing.fakes.contract

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError

/** What the fake and the file of a setting must have in common. */
abstract class StorageContract {
    /** Makes each write fail, or work again, as a full disk does. */
    protected abstract fun setFull(isFull: Boolean)

    internal companion object {
        val FAILED = Outcome.Failure(StackError.StorageFailed)
    }
}
