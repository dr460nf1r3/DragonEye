package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.model.EndedLogins
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.PendingEnd
import org.dr460nf1r3.dragoneye.core.model.PendingEnds
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId

private const val CONTENT = "ends of the profiles"

/**
 * The file has only the IDs of the profiles and the kinds of the ends. After the first change, the memory counts and
 * not the file, because without free storage the file stays as it was.
 */
internal class FilePendingEnds(
    private val file: DataStore<StoredPendingEnds>,
    private val logger: Logger,
) : PendingEnds,
    EndedLogins {
    private val turn = Mutex()
    private val changed = MutableStateFlow<StoredPendingEnds?>(null)
    private val current = combine(file.data, changed) { saved, now -> now ?: saved }

    override val ends: Flow<Set<PendingEnd>> = current.map { it.ends }.distinctUntilChanged()
    override val profiles: Flow<Set<ProfileId>> = current.map { it.logins }.distinctUntilChanged()
    override val signedOut: Flow<Set<ProfileId>> = current.map { it.signedOut }.distinctUntilChanged()

    override suspend fun add(end: PendingEnd) {
        val signedOut = setOf(end.profile).filter { end.end == ProfileEnd.SIGNED_OUT }
        change { stored ->
            stored.copy(
                ends = stored.ends + end,
                logins = stored.logins + listOfNotNull(end.endedLogin()),
                signedOut = stored.signedOut + signedOut,
            )
        }
    }

    override suspend fun remove(end: PendingEnd) {
        change { it.copy(ends = it.ends - end) }
    }

    override suspend fun onDeleted(profiles: Set<ProfileId>) {
        change { it.copy(logins = it.logins - profiles, signedOut = it.signedOut - profiles) }
    }

    private suspend fun change(edit: (StoredPendingEnds) -> StoredPendingEnds) {
        turn.withLock {
            val next = edit(current.first())
            changed.value = next
            file.save(logger, CONTENT) { next }
        }
    }
}

internal fun PendingEnd.endedLogin(): ProfileId? =
    when (end) {
        ProfileEnd.DELETED, ProfileEnd.SIGNED_OUT -> profile
        ProfileEnd.SESSION_ENDED, ProfileEnd.MOVED -> null
    }

/** True if data that the same user could read again has to go too. */
internal fun Set<PendingEnd>.hideAll(profile: ProfileId): Boolean =
    any { it.profile == profile && it.end != ProfileEnd.SESSION_ENDED }

/** True for data that goes at each end. */
internal fun Set<PendingEnd>.hasEndOf(profile: ProfileId): Boolean = any { it.profile == profile }

internal fun Set<PendingEnd>.endsOf(profile: ProfileId): List<ProfileEnd> =
    filter { it.profile == profile }.map { it.end }
