package org.dr460nf1r3.dragoneye.core.dashboard

import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.SnapshotSummary
import org.dr460nf1r3.dragoneye.core.model.ProfileId

public interface SnapshotStore {
    /** The snapshots that the app can read, in no order. */
    public suspend fun list(profile: ProfileId): List<SnapshotSummary>

    /** Null when there is no snapshot, or when the app cannot read it. */
    public suspend fun read(
        profile: ProfileId,
        uid: String,
    ): DashboardSnapshot?

    public suspend fun write(
        profile: ProfileId,
        snapshot: DashboardSnapshot,
    )

    /** Does nothing when there is no snapshot. */
    public suspend fun delete(
        profile: ProfileId,
        uid: String,
    )

    public suspend fun deleteAll(profile: ProfileId)
}
