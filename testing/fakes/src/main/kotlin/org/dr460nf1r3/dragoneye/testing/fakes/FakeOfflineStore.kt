package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.MutableStateFlow
import org.dr460nf1r3.dragoneye.core.kept.OfflineStore
import org.dr460nf1r3.dragoneye.core.kept.ProfileOffline
import org.dr460nf1r3.dragoneye.core.model.Outcome

class FakeOfflineStore :
    FakeProfileStates<ProfileOffline>(ProfileOffline()),
    OfflineStore {
    override val enabled = MutableStateFlow(true)

    override suspend fun setEnabled(value: Boolean): Outcome<Unit> = error.orElse { enabled.value = value }
}
