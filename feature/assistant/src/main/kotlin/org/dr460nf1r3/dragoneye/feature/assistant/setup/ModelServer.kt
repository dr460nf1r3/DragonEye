package org.dr460nf1r3.dragoneye.feature.assistant.setup

import org.dr460nf1r3.dragoneye.core.assistant.connection.ModelConnection
import org.dr460nf1r3.dragoneye.core.assistant.model.ConnectionCheck
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelClient
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelFailure
import org.dr460nf1r3.dragoneye.core.assistant.model.ModelList
import org.dr460nf1r3.dragoneye.core.auth.LocalNetworkAccess
import org.dr460nf1r3.dragoneye.core.model.HttpsServer
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.feature.assistant.failure.without
import javax.inject.Inject

/** The server of the form. Each page has its own one, because the page asks only once for the local network. */
internal class ModelServer
    @Inject
    constructor(
        private val client: ModelClient,
        private val localNetwork: LocalNetworkAccess,
    ) {
        private val asked = mutableSetOf<String>()

        /** The host that Android blocks, or null if the page already asked for it. A VPN can also reach it. */
        suspend fun newBlockedHost(connection: ModelConnection): String? =
            connection.host()?.takeIf { it !in asked && localNetwork.isBlocked(it) }?.also { asked += it }

        suspend fun check(connection: ModelConnection): ServerCheck =
            when (val check = client.check(connection)) {
                is ConnectionCheck.Works -> {
                    ServerCheck.Works(check.connection)
                }

                is ConnectionCheck.Failed -> {
                    ServerCheck.Failed(
                        if (check.failure == ModelFailure.Unreachable && isBlocked(connection)) {
                            ConnectFailure.OfPhone(StackError.LocalNetworkBlocked)
                        } else {
                            ConnectFailure.OfServer(check.failure.without(connection.key))
                        },
                    )
                }
            }

        suspend fun models(connection: ModelConnection): ModelList =
            when (val list = client.models(connection)) {
                is ModelList.Known -> list
                is ModelList.Failed -> ModelList.Failed(list.failure.without(connection.key))
            }

        private suspend fun isBlocked(connection: ModelConnection): Boolean =
            connection.host()?.let { localNetwork.isBlocked(it) } == true
    }

internal fun ModelConnection.host(): String? = HttpsServer.parse(address)?.host
