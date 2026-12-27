package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.model.ProfileId

public interface SnapshotStore {
    /** Null when there is no snapshot, or when the app cannot read it. */
    public suspend fun read(
        profile: ProfileId,
        uid: String,
    ): DashboardSnapshot?

    public suspend fun write(
        profile: ProfileId,
        snapshot: DashboardSnapshot,
    )

    public suspend fun deleteAll(profile: ProfileId)
}
