package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.wear.Debts
import org.dr460nf1r3.dragoneye.core.wear.WatchDebts

class FakeWatchDebts :
    FakeFile(),
    WatchDebts {
    private var content = Debts()

    override suspend fun read(): Debts {
        open()
        return content
    }

    override suspend fun update(change: (Debts) -> Debts) {
        open()
        content = change(content)
    }
}
