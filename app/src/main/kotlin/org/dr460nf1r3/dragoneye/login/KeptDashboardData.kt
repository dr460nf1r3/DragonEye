package org.dr460nf1r3.dragoneye.login

import org.dr460nf1r3.dragoneye.core.dashboard.ChoiceStore
import org.dr460nf1r3.dragoneye.core.dashboard.SnapshotStore
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import javax.inject.Inject

/** The files with the content of the dashboards. */
internal class KeptDashboardData
    @Inject
    constructor(
        private val snapshots: SnapshotStore,
        private val choices: ChoiceStore,
    ) {
        suspend fun forget(profile: ProfileId) {
            snapshots.deleteAll(profile)
            choices.deleteAll(profile)
        }
    }
