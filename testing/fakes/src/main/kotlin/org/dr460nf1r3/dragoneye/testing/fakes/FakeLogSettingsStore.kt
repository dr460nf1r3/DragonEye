package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.MutableStateFlow
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.core.logs.LogSettingsStore
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError

class FakeLogSettingsStore : LogSettingsStore {
    /** Each change fails with this error while it is not null. */
    var error: StackError? = null
    override val settings = MutableStateFlow(LogSettings())

    override suspend fun save(settings: LogSettings): Outcome<Unit> = error.orElse { this.settings.value = settings }
}
