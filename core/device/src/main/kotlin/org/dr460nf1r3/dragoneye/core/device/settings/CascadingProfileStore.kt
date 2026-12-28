package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.then

internal typealias Deletion = suspend (ProfileId) -> Outcome<Unit>

/** For a store whose [delete] throws the error of the file. The [content] is for the log of the app. */
internal fun deletion(
    logger: Logger,
    content: String,
    delete: suspend (ProfileId) -> Unit,
): Deletion = { profile -> outcomeOf(logger, content) { delete(profile) } }

/**
 * A profile that is deleted takes its data with it. A profile that moves to another Grafana loses what [ofGrafana]
 * deletes, with each login method. The data goes first. If a part of it stays, the profile stays as it is, so the user
 * can repeat the change. The data goes again after the change, because until then an answer for the old profile is
 * valid and can be saved. A failure of this second time is only in the log, because the change itself is written.
 */
internal class CascadingProfileStore(
    private val store: ProfileStore,
    private val ofGrafana: List<Deletion>,
    private val ofProfile: List<Deletion> = emptyList(),
) : ProfileStore by store {
    override suspend fun save(profile: Profile): Outcome<Unit> =
        store.withoutOldData(profile.id, { profile }) { save(profile) }

    override suspend fun update(
        id: ProfileId,
        change: (Profile) -> Profile,
    ): Outcome<Profile?> = store.withoutOldData(id, change) { update(id, change) }

    override suspend fun delete(id: ProfileId): Outcome<Unit> =
        store.changeWithout(ofGrafana + ofProfile, id) { delete(id) }

    private suspend fun <T> ProfileStore.withoutOldData(
        id: ProfileId,
        change: (Profile) -> Profile,
        write: suspend ProfileStore.() -> Outcome<T>,
    ): Outcome<T> {
        val old = profiles.first().find { it.id == id }
        val isMoved = old != null && old.grafanaUrl != change(old).grafanaUrl
        return changeWithout(if (isMoved) ofGrafana else emptyList(), id, write)
    }

    private suspend fun <T> ProfileStore.changeWithout(
        data: List<Deletion>,
        id: ProfileId,
        write: suspend ProfileStore.() -> Outcome<T>,
    ): Outcome<T> =
        data
            .deleteFor(id)
            .then { write() }
            .also { if (it is Outcome.Success) data.deleteFor(id) }

    // Asks each store, also after a failure.
    private suspend fun List<Deletion>.deleteFor(id: ProfileId): Outcome<Unit> =
        map { delete -> delete(id) }.find { it is Outcome.Failure } ?: Outcome.Success(Unit)
}
