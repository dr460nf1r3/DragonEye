package org.dr460nf1r3.dragoneye.core.auth.oidc

import kotlinx.serialization.serializer
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import org.dr460nf1r3.dragoneye.core.auth.http.Transport
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import java.util.concurrent.ConcurrentHashMap

/** Finds the endpoints of an issuer. */
internal class OidcDiscovery(
    private val transport: Transport,
) {
    private val known = ConcurrentHashMap<String, ServerMetadata>()

    /** Asks the issuer each time, so a new login uses its current configuration. */
    suspend fun ask(
        profile: Profile,
        client: LoginMethod.Oidc,
    ): Outcome<ServerMetadata> {
        val address = "${client.issuerKey()}/.well-known/openid-configuration".toHttpUrlOrNull()
        return if (address == null) {
            Outcome.Failure(StackError.Malformed("The address of the issuer is not a URL"))
        } else {
            val request = Request.Builder().url(address).build()
            transport.read(profile, request, serializer<ServerMetadata>()).then { remember(client, it) }
        }
    }

    suspend fun endpoints(
        profile: Profile,
        client: LoginMethod.Oidc,
    ): Outcome<ServerMetadata> = known[client.issuerKey()]?.let { Outcome.Success(it) } ?: ask(profile, client)

    private fun remember(
        client: LoginMethod.Oidc,
        metadata: ServerMetadata,
    ): Outcome<ServerMetadata> =
        if (metadata.issuer.trimEnd('/') == client.issuerKey()) {
            known[client.issuerKey()] = metadata
            Outcome.Success(metadata)
        } else {
            Outcome.Failure(StackError.Malformed("The server has the issuer ${metadata.issuer}"))
        }

    private fun LoginMethod.Oidc.issuerKey(): String = issuer.trimEnd('/')
}
