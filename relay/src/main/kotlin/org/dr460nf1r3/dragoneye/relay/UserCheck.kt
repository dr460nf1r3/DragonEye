package org.dr460nf1r3.dragoneye.relay

import org.dr460nf1r3.dragoneye.core.model.Logger

/** Writes to the log which users get no alerts because of the configuration. A user has only its ID there. */
internal suspend fun checkUsers(
    users: UserStore,
    scopes: UserScopes,
    logins: Set<RelayUser.Login>,
    logger: Logger,
) {
    users.all().forEach { (user, devices) ->
        if (!scopes.hasAll(user.limits.groups)) {
            logger.warn("The user ${user.id} has a group that DRAGONEYE_RELAY_GROUPS_FILE does not have")
        }
        if (user.login !in logins && devices > 0) {
            logger.warn("$devices devices of the shared token get no messages, because the relay has no access token")
        }
    }
}
