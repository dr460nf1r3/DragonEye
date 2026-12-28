package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.update.UpdateSettings
import org.dr460nf1r3.dragoneye.core.update.UpdateState

class FakeUpdateSettings(
    initial: UpdateState = UpdateState(),
) : UpdateSettings {
    /** Each change fails with this error while it is not null. */
    var error: StackError? = null
    override val state = MutableStateFlow(initial)

    override suspend fun update(change: (UpdateState) -> UpdateState): Outcome<Unit> =
        error.orElse { state.update(change) }
}
