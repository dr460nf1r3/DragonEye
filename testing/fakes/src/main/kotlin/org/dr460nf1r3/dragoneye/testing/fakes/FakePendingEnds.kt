package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.EndedLogins
import org.dr460nf1r3.dragoneye.core.model.PendingEnd
import org.dr460nf1r3.dragoneye.core.model.PendingEnds
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** The memory of one process. */
class FakePendingEnds :
    PendingEnds,
    EndedLogins {
    private val state = MutableStateFlow(emptySet<PendingEnd>())
    private val logins = MutableStateFlow(emptySet<ProfileId>())
    private val signOuts = MutableStateFlow(emptySet<ProfileId>())
    override val profiles: Flow<Set<ProfileId>> = logins
    override val signedOut: Flow<Set<ProfileId>> = signOuts
    override val ends: Flow<Set<PendingEnd>> = state

    override suspend fun add(end: PendingEnd) {
        state.update { it + end }
        if (end.end in setOf(ProfileEnd.DELETED, ProfileEnd.SIGNED_OUT)) logins.update { it + end.profile }
        if (end.end == ProfileEnd.SIGNED_OUT) signOuts.update { it + end.profile }
    }

    override suspend fun remove(end: PendingEnd) {
        state.update { it - end }
    }

    override suspend fun onDeleted(profiles: Set<ProfileId>) {
        logins.update { it - profiles }
        signOuts.update { it - profiles }
    }
}

/** Tells the [stores] at this moment, with its own record of what is pending. */
fun profileDataOf(
    pending: PendingEnds = FakePendingEnds(),
    stores: () -> Set<ProfileData>,
): AllProfileData = AllProfileData({ pending }, stores)
