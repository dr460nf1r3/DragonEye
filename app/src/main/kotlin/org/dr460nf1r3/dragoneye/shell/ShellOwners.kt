package org.dr460nf1r3.dragoneye.shell

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.owner.ScreenOwner
import org.dr460nf1r3.dragoneye.core.auth.owner.allOwned
import org.dr460nf1r3.dragoneye.core.auth.owner.owned
import org.dr460nf1r3.dragoneye.core.model.AlertListSettings
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.model.togetherIn
import javax.inject.Inject

/** Who can see the screens. */
class ShellOwners
    @Inject
    constructor(
        profiles: ProfileStore,
        sessions: Sessions,
        alertList: AlertListSettings,
    ) {
        /** The owner of the active profile. */
        val active: Flow<ScreenOwner> = profiles.owned(sessions).map { it.owner }

        val all: Flow<AllOwners> =
            combine(profiles.allOwned(sessions), alertList.togetherIn(profiles.profiles)) { all, together ->
                AllOwners(all.map { it.owner }, isShared = together != null)
            }
    }
