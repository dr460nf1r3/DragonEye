package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.MutableStateFlow
import org.dr460nf1r3.dragoneye.core.auth.StorageKey
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError

/** The key is there until the test takes it away. */
class FakeStorageKey(
    /** Runs after the new key is there, for example to make the logins readable again. */
    private val onReplace: () -> Unit = {},
) : StorageKey {
    override val missing = MutableStateFlow(false)

    /** The Keystore cannot make a key while it is not null. */
    var error: StackError? = null

    override suspend fun replaceMissing(): Outcome<Unit> =
        error.orElse {
            missing.value = false
            onReplace()
        }
}
