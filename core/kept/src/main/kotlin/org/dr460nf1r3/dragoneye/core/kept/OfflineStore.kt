package org.dr460nf1r3.dragoneye.core.kept

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileStates

/** What the user decided about the data for offline use. */
public interface OfflineStore : ProfileStates<ProfileOffline> {
    /** True if the phone keeps the last answers of the servers. */
    public val enabled: Flow<Boolean>

    public suspend fun setEnabled(value: Boolean): Outcome<Unit>
}
