package org.dr460nf1r3.dragoneye.core.device

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.auth.owner.GuardedProfile
import org.dr460nf1r3.dragoneye.core.auth.owner.GuardedProfiles
import org.dr460nf1r3.dragoneye.core.model.AlertListSettings
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.OwnProfiles
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/** Not in `core:auth`, because only an Android module can have the scope of a view model. */
@Module
@InstallIn(ViewModelComponent::class)
internal object OwnProfileModule {
    /** A view model and all its parts get the same one. */
    @Provides
    @ViewModelScoped
    fun ownProfile(
        profiles: ProfileStore,
        sessions: Sessions,
    ): OwnProfile = GuardedProfile(profiles = profiles, sessions = sessions, scope = CoroutineScope(SupervisorJob()))

    @Provides
    @ViewModelScoped
    fun ownProfiles(
        profiles: ProfileStore,
        sessions: Sessions,
        settings: AlertListSettings,
    ): OwnProfiles =
        GuardedProfiles(
            profiles = profiles,
            sessions = sessions,
            settings = settings,
            scope = CoroutineScope(SupervisorJob()),
        )
}
