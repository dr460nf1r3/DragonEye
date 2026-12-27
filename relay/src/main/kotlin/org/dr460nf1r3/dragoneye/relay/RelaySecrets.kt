package org.dr460nf1r3.dragoneye.relay

/** Alertmanager has the [webhook] secret, and the app has the [access] token. */
data class RelaySecrets(
    val webhook: SharedSecret,
    val access: SharedSecret,
) {
    init {
        require(!webhook.isSameAs(access)) { "The secret of the webhook and the access token must be different" }
    }

    companion object {
        fun read(settings: RelaySettings): RelaySecrets =
            RelaySecrets(
                webhook = SharedSecret.read(settings.webhookSecretFile),
                access = SharedSecret.read(settings.accessTokenFile),
            )
    }
}
