package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotStore
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardSnapshot
import org.dr460nf1r3.dragoneye.core.dashboard.model.SnapshotSummary
import org.dr460nf1r3.dragoneye.core.model.ProfileId

class FakeSnapshotStore : SnapshotStore {
    private val snapshots = mutableMapOf<Pair<ProfileId, String>, DashboardSnapshot>()

    override suspend fun list(profile: ProfileId): List<SnapshotSummary> =
        snapshots.filterKeys { (owner, _) -> owner == profile }.map { (key, snapshot) ->
            SnapshotSummary(
                uid = key.second,
                title = snapshot.resolved.dashboard.title,
                takenAt = snapshot.takenAt,
            )
        }

    override suspend fun read(
        profile: ProfileId,
        uid: String,
    ): DashboardSnapshot? = snapshots[profile to uid]

    override suspend fun write(
        profile: ProfileId,
        snapshot: DashboardSnapshot,
    ) {
        snapshots[profile to snapshot.resolved.dashboard.uid] = snapshot
    }

    override suspend fun delete(
        profile: ProfileId,
        uid: String,
    ) {
        snapshots -= profile to uid
    }

    override suspend fun deleteAll(profile: ProfileId) {
        snapshots.keys.removeAll { (owner, _) -> owner == profile }
    }
}
