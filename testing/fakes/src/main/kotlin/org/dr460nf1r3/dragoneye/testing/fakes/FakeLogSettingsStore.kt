package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.core.logs.LogSettingsStore
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError

class FakeLogSettingsStore : LogSettingsStore {
    /** Each change fails with this error while it is not null. */
    var error: StackError? = null
    override val settings = MutableStateFlow(LogSettings())

    override suspend fun update(change: (LogSettings) -> LogSettings): Outcome<Unit> =
        error.orElse { settings.update(change) }
}
