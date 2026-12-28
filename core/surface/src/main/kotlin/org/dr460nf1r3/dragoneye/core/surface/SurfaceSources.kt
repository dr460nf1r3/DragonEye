package org.dr460nf1r3.dragoneye.core.surface

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileLogins
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import javax.inject.Inject

/** The files that decide what a surface shows. */
public class SurfaceSources
    @Inject
    constructor(
        internal val store: SurfaceStore,
        internal val profiles: ProfileStore,
        internal val lock: AppLockSettings,
        internal val logins: ProfileLogins,
    ) {
        internal suspend fun state(): SurfaceState = store.state.first()

        /** False if the [profile] was deleted or has another Grafana now. */
        internal suspend fun isCurrent(profile: Profile): Boolean =
            profiles.profiles.first().any { it.id == profile.id && it.grafanaUrl == profile.grafanaUrl }

        internal suspend fun active(): Profile? = profiles.active.first()
    }
