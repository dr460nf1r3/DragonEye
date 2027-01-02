package org.dr460nf1r3.dragoneye.core.assistant.investigation

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileOwners
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.notify.Investigation
import java.time.Instant

/**
 * The [started] profile of one investigation, which does not have to be the active one. It is null for good when the
 * profile has no login of the same [owner] any more, or when the work from [queuedAt] is not in the store any more,
 * because an end of the session deletes it.
 */
internal class InvestigatedProfile(
    started: Profile,
    owner: String,
    queuedAt: Instant,
    investigation: Flow<Investigation?>,
    profiles: ProfileStore,
    owners: ProfileOwners,
) : OwnProfile {
    override val profile: Flow<Profile?> =
        combine(profiles.profiles, owners.owner(started), investigation) { all, current, work ->
            all
                .find { it.id == started.id && it.grafanaUrl == started.grafanaUrl }
                ?.takeIf { current == owner && work?.queuedAt == queuedAt }
        }.distinctUntilChanged()
}
