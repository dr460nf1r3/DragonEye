package org.dr460nf1r3.dragoneye.relay

import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.RoutingCall
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.put
import io.ktor.server.routing.routing
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushOffer
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import java.time.Clock

/** The paths with which the app registers its devices. The [ways] are those for which the relay has a sender. */
class PushRoutes(
    private val devices: DeviceStore,
    private val offer: PushOffer,
    private val ways: Set<PushWay>,
    private val secrets: RelaySecrets,
    private val clock: Clock,
    private val logger: Logger,
) {
    fun install(application: Application) {
        application.routing {
            get(PushOffer.PATH) {
                if (hasAccess(call, secrets.access, logger)) {
                    call.respondText(Json.encodeToString(offer), ContentType.Application.Json)
                }
            }
            put("${DeviceId.PATH}/{id}") {
                if (hasAccess(call, secrets.access, logger)) deviceOrRefuse(call)?.let { register(call, it) }
            }
            delete("${DeviceId.PATH}/{id}") {
                if (hasAccess(call, secrets.access, logger)) deviceOrRefuse(call)?.let { remove(call, it) }
            }
        }
    }

    private suspend fun register(
        call: RoutingCall,
        device: DeviceId,
    ) {
        val endpoint = readOrRefuse(call, PushEndpoint.serializer())
        if (endpoint != null && (!endpoint.isValid || endpoint.way !in ways)) {
            fail(call, HttpStatusCode.BadRequest, "The relay cannot send to this endpoint")
        } else if (endpoint != null && devices.save(device, endpoint, clock.instant())) {
            call.respond(HttpStatusCode.NoContent)
        } else if (endpoint != null) {
            logger.warn("Refused a new device, because the relay has DRAGONEYE_RELAY_MAX_DEVICES devices")
            fail(call, HttpStatusCode.Forbidden, "The relay has too many devices")
        }
    }

    private suspend fun remove(
        call: RoutingCall,
        device: DeviceId,
    ) {
        devices.remove(device)
        call.respond(HttpStatusCode.NoContent)
    }

    private suspend fun deviceOrRefuse(call: RoutingCall): DeviceId? =
        DeviceId(call.pathParameters["id"].orEmpty()).takeIf(DeviceId::isValid)
            ?: null.also { fail(call, HttpStatusCode.BadRequest, "This is not the ID of a device") }
}
