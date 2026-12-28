package org.dr460nf1r3.dragoneye.feature.settings.form

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.auth.LocalNetworkAccess
import org.dr460nf1r3.dragoneye.core.model.AppLockSettings
import org.dr460nf1r3.dragoneye.core.model.DeviceUnlock
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.UnlockResult
import javax.inject.Inject

/** What the app finds out before it stores a profile. */
class SaveChecks
    @Inject
    constructor(
        private val localNetwork: LocalNetworkAccess,
        private val appLock: AppLockSettings,
        private val unlock: DeviceUnlock,
    ) {
        /** The user already decided about the hosts of the [earlier] profile, so only a new one counts. */
        suspend fun blockedHost(
            profile: Profile,
            earlier: Profile?,
        ): String? = (profile.hosts() - earlier?.hosts().orEmpty()).firstOrNull { localNetwork.isBlocked(it) }

        /**
         * The app lock protects the confirmation of a large silence. A higher limit removes confirmations, so it needs
         * the same unlock.
         */
        suspend fun permitsLimit(
            profile: Profile,
            earlier: Profile?,
        ): Boolean {
            val isHigher =
                earlier != null && profile.silenceRules.confirmationLimit > earlier.silenceRules.confirmationLimit
            return !isHigher || !appLock.enabled.first() || unlock.request() == UnlockResult.Unlocked
        }
    }
