package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.wear.WatchDebts

class FakeWatchDebts :
    FakeFile(),
    WatchDebts {
    private var content = emptyMap<ProfileId, ReadProblem?>()

    override suspend fun read(): Map<ProfileId, ReadProblem?> {
        open()
        return content
    }

    override suspend fun update(change: (Map<ProfileId, ReadProblem?>) -> Map<ProfileId, ReadProblem?>) {
        open()
        content = change(content)
    }
}
