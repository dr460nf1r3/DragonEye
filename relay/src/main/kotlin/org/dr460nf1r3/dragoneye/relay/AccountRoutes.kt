package org.dr460nf1r3.dragoneye.relay

import io.ktor.http.ContentType
import io.ktor.server.application.Application
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.RelayAccount
import org.dr460nf1r3.dragoneye.core.health.RelayStatus

/** Tells a user about the own account and about the relay. No answer has anything about another user. */
internal class AccountRoutes(
    private val devices: DeviceStore,
    private val login: UserLogin,
    private val scopes: UserScopes,
    private val status: suspend () -> RelayStatus,
) {
    fun install(application: Application) {
        application.routing {
            get(RelayAccount.PATH) {
                login.userOrRefuse(call)?.let { user ->
                    call.respondText(Json.encodeToString(accountOf(user)), ContentType.Application.Json)
                }
            }
            get(RelayStatus.PATH) {
                login.userOrRefuse(call)?.let { user ->
                    val answer = status().copy(devices = devices.countOf(user))
                    call.respondText(Json.encodeToString(answer), ContentType.Application.Json)
                }
            }
        }
    }

    private suspend fun accountOf(user: RelayUser) =
        RelayAccount(
            name = user.name,
            devices = devices.countOf(user),
            maxDevices = devices.limits.limitOf(user),
            scope = scopes.scopeOf(user),
            isShared = user.login == RelayUser.Login.SHARED,
        )
}
