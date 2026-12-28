package org.dr460nf1r3.dragoneye.relay

/**
 * Alertmanager has the [webhook] secret. The [access] token is the one of the user `shared`, and it is null if each
 * user has an own token.
 */
data class RelaySecrets(
    val webhook: SharedSecret,
    val access: SharedSecret?,
) {
    /** The devices of a user who cannot use the relay any more get no message. */
    val logins: Set<RelayUser.Login>
        get() = RelayUser.Login.entries.toSet() - setOfNotNull(RelayUser.Login.SHARED.takeIf { access == null })

    init {
        require(access == null || !webhook.isSameAs(access)) {
            "The secret of the webhook and the access token must be different"
        }
    }

    companion object {
        fun read(settings: RelaySettings): RelaySecrets =
            RelaySecrets(
                webhook = SharedSecret.read(settings.webhookSecretFile),
                access = settings.accessTokenFile?.let(SharedSecret::read),
            )
    }
}
