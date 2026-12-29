package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.AccountSource
import org.dr460nf1r3.dragoneye.core.dashboard.model.Account
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import javax.inject.Inject

/** Asks Grafana, because a login with a service token has neither a name nor an e-mail address in the app. */
public class GrafanaAccountSource
    @Inject
    constructor(
        private val http: AuthenticatedHttp,
        private val parserThreads: ParserThreads,
    ) : AccountSource {
        override suspend fun account(profile: Profile): Outcome<Account> =
            coroutineScope {
                val user = async { read<User>(profile, "/api/user") }
                val organization = async { read<Organization>(profile, "/api/org") }
                val settings = async { http.frontendSettings(profile, parserThreads) }
                user.await().then { person ->
                    organization.await().then { group ->
                        settings.await().then { Outcome.Success(accountOf(person, group, it.namespace)) }
                    }
                }
            }

        private fun accountOf(
            user: User,
            organization: Organization,
            namespace: String?,
        ) = Account(
            userId = user.id.toString(),
            login = user.login,
            email = user.email,
            organizationId = organization.id.toString(),
            organization = organization.name,
            namespace = namespace,
        )

        private suspend inline fun <reified T> read(
            profile: Profile,
            path: String,
        ): Outcome<T> =
            http.read(profile, ApiRequest(Method.GET, path)).then { text ->
                parserThreads.parse { decode<T>(text, subject = path) }
            }

        @Serializable
        private data class User(
            val id: Long = 0,
            val login: String = "",
            val email: String = "",
        )

        @Serializable
        private data class Organization(
            val id: Long = 0,
            val name: String = "",
        )
    }
