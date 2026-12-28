package org.dr460nf1r3.dragoneye.core.device.settings

import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.PendingEnd
import org.dr460nf1r3.dragoneye.core.model.PendingEnds
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId

private const val CONTENT = "ends of the profiles"

/** The file has only the IDs of the profiles and the kinds of the ends. */
internal class FilePendingEnds(
    private val file: DataStore<StoredPendingEnds>,
    private val logger: Logger,
) : PendingEnds {
    private val unsaved = MutableStateFlow(emptySet<PendingEnd>())

    override val ends: Flow<Set<PendingEnd>> =
        combine(file.data, unsaved) { saved, more -> saved.ends + more }.distinctUntilChanged()

    override suspend fun add(end: PendingEnd) {
        val saved = file.save(logger, CONTENT) { StoredPendingEnds(it.ends + end) }
        if (saved is Outcome.Failure) unsaved.update { it + end }
    }

    override suspend fun remove(end: PendingEnd) {
        val saved = file.save(logger, CONTENT) { StoredPendingEnds(it.ends - end) }
        if (saved is Outcome.Success) unsaved.update { it - end }
    }
}

/** True if data that the same user could read again has to go too. */
internal fun Set<PendingEnd>.hideAll(profile: ProfileId): Boolean =
    any { it.profile == profile && it.end != ProfileEnd.SESSION_ENDED }

internal fun Set<PendingEnd>.endsOf(profile: ProfileId): List<ProfileEnd> =
    filter { it.profile == profile }.map { it.end }
