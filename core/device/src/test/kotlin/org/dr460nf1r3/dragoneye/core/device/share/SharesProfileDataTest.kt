package org.dr460nf1r3.dragoneye.core.device.share

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.SharedFile
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.contract.ProfileDataContract
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import java.time.Clock

internal class SharesProfileDataTest : ProfileDataContract() {
    @get:Rule
    internal val phone = TemporaryFolder()

    override val data by lazy {
        CachedShares(
            place = CachedShares.Place(phone.root.resolve("shared")) { it.path },
            owners = owners,
            clock = Clock.systemUTC(),
            logger = FakeLogger(),
            scope = CoroutineScope(Job()),
        )
    }

    override suspend fun write(profile: Profile) {
        data.save(profile, SharedFile("Panel.csv") { it.write(1) })
    }

    // The next owner has the same folder, so each file in it is one too many.
    override suspend fun hasData(profile: Profile): Boolean = phone.root.walk().any { it.isFile }
}
