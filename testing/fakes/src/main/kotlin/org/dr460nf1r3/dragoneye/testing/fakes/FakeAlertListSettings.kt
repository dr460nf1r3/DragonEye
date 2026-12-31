package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.MutableStateFlow
import org.dr460nf1r3.dragoneye.core.model.AlertListSettings
import org.dr460nf1r3.dragoneye.core.model.Outcome

class FakeAlertListSettings(
    hasAll: Boolean = false,
) : AlertListSettings {
    override val hasAllProfiles = MutableStateFlow(hasAll)

    override suspend fun setAllProfiles(hasAll: Boolean): Outcome<Unit> {
        hasAllProfiles.value = hasAll
        return Outcome.Success(Unit)
    }
}
