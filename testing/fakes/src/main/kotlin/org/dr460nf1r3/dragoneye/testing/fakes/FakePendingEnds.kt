package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.PendingEnd
import org.dr460nf1r3.dragoneye.core.model.PendingEnds
import org.dr460nf1r3.dragoneye.core.model.ProfileData

/** The memory of one process. */
class FakePendingEnds : PendingEnds {
    private val state = MutableStateFlow(emptySet<PendingEnd>())
    override val ends: Flow<Set<PendingEnd>> = state

    override suspend fun add(end: PendingEnd) {
        state.update { it + end }
    }

    override suspend fun remove(end: PendingEnd) {
        state.update { it - end }
    }
}

/** Tells the [stores] at this moment, with its own record of what is pending. */
fun profileDataOf(
    pending: PendingEnds = FakePendingEnds(),
    stores: () -> Set<ProfileData>,
): AllProfileData = AllProfileData({ pending }, stores)
