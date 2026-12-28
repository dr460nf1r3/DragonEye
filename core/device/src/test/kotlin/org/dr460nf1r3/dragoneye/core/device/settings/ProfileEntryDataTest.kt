package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd

/** The entry has no value of a server, so it stays until the user deletes the profile. */
internal class ProfileEntryDataTest : SettingsProfileDataTest(setOf(ProfileEnd.DELETED)) {
    override val data by lazy { FileProfileStore(files.profiles(), logger) }
    private var isAdded = false

    // Only a change of an open form can come after the deletion.
    override suspend fun write(profile: Profile) {
        if (isAdded) data.update(profile.id) { profile } else data.save(profile)
        isAdded = true
    }

    override suspend fun hasData(profile: Profile): Boolean = data.profiles.first().any { it.id == profile.id }
}
