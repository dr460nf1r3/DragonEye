package org.dr460nf1r3.dragoneye.core.model

import kotlinx.coroutines.flow.Flow

/** One value of the type [T] for each profile. A profile that is deleted takes its value with it. */
public interface ProfileStates<T> {
    public fun state(profile: ProfileId): Flow<T>

    /** Two changes at the same time are both kept. The state stays as it is if the device cannot write it. */
    public suspend fun updateState(
        profile: ProfileId,
        change: (T) -> T,
    ): Outcome<Unit>
}
