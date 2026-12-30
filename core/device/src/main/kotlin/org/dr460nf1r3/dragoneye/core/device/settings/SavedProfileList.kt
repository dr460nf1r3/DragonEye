package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.combine
import org.dr460nf1r3.dragoneye.core.backup.ProfileList
import org.dr460nf1r3.dragoneye.core.backup.ProfileListStore
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/**
 * Reads the [shown] profiles, so a profile whose deletion is pending is in no backup. It writes the [saved] ones,
 * because a restore ends the old profiles itself, after the new ones are there.
 */
internal class SavedProfileList(
    private val shown: ProfileStore,
    private val saved: FileProfileStore,
    private val logger: Logger,
) : ProfileListStore {
    override suspend fun read(): Outcome<ProfileList> =
        combine(shown.profiles, shown.active) { all, active -> ProfileList(all, active?.id) }.read(logger, "profiles")

    override suspend fun replace(
        next: ProfileList,
        restore: String,
    ): Outcome<Unit> = saved.replaceAll(next.profiles, next.active, restore)

    override suspend fun lastRestore(): Outcome<String?> = saved.lastRestore()
}
