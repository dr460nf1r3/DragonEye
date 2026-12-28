package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import org.dr460nf1r3.dragoneye.core.kept.ProfileOffline
import org.dr460nf1r3.dragoneye.core.kept.RefreshRun
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ownerOf
import java.time.Instant

internal class OfflineProfileDataTest : SettingsProfileDataTest() {
    override val data by lazy {
        FileOfflineStore(
            file = files.offline(),
            owners = digests,
            profiles = profiles,
            pending = flowOf(emptySet()),
            logger = logger,
        )
    }

    // The run began with this owner.
    private var ownerAtStart: String? = null

    override suspend fun write(profile: Profile) {
        val owner = ownerAtStart ?: digests.ownerOf(profile).also { ownerAtStart = it }
        val run = RefreshRun(Instant.EPOCH, RefreshRun.End.COMPLETE, dashboards = 3)
        data.note(profile, checkNotNull(owner)) { it.copy(hasStars = true, lastRun = run) }
    }

    override suspend fun hasData(profile: Profile): Boolean = data.state(profile.id).first() != ProfileOffline()
}
