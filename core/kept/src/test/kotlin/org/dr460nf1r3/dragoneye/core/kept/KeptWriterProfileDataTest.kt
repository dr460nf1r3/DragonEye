package org.dr460nf1r3.dragoneye.core.kept

import kotlinx.coroutines.test.TestScope
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ownerOf
import org.dr460nf1r3.dragoneye.testing.fakes.FakeKeptStore
import org.dr460nf1r3.dragoneye.testing.fakes.contract.KEPT_TEXT
import org.dr460nf1r3.dragoneye.testing.fakes.contract.ProfileDataContract
import org.dr460nf1r3.dragoneye.testing.fakes.contract.keptText

/** No time passes for the writer, so the answer waits in it until the next owner is there. */
class KeptWriterProfileDataTest : ProfileDataContract() {
    private val store = FakeKeptStore(owners::ownerOf)
    override val data = KeptWriter(store, TestScope())

    override suspend fun write(profile: Profile) {
        data.save(profile, keptText("answer"))
    }

    override suspend fun hasData(profile: Profile): Boolean {
        data.flush()
        return store.read(profile, KEPT_TEXT, "a") != null
    }
}
