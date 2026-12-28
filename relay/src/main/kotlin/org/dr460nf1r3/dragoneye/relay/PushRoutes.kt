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
import org.dr460nf1r3.dragoneye.core.alerts.MAX_MATCHERS
import org.dr460nf1r3.dragoneye.core.alerts.isPermitted
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistration
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushOffer
import org.dr460nf1r3.dragoneye.core.notify.PushWay
import java.time.Clock

/** The paths with which the app registers its devices. The [ways] are those for which the relay has a sender. */
internal class PushRoutes(
    private val devices: DeviceStore,
    private val offer: PushOffer,
    private val ways: Set<PushWay>,
    private val login: UserLogin,
    private val clock: Clock,
    private val logger: Logger,
) {
    fun install(application: Application) {
        application.routing {
            get(PushOffer.PATH) {
                if (login.userOrRefuse(call) != null) {
                    call.respondText(Json.encodeToString(offer), ContentType.Application.Json)
                }
            }
            put("${DeviceRegistration.PATH}/{id}") {
                withDevice(call) { user, device ->
                    readOrRefuse(call, DeviceRegistration.serializer())?.let {
                        register(call = call, user = user, device = device, registration = it)
                    }
                }
            }
            put("${DeviceId.PATH}/{id}") {
                withDevice(call) { user, device ->
                    val endpoint = readOrRefuse(call, PushEndpoint.serializer())
                    endpoint?.let {
                        register(call = call, user = user, device = device, registration = DeviceRegistration(it))
                    }
                }
            }
            delete("${DeviceId.PATH}/{id}") {
                withDevice(call) { user, device ->
                    devices.remove(user, device)
                    call.respond(HttpStatusCode.NoContent)
                }
            }
        }
    }

    private suspend fun withDevice(
        call: RoutingCall,
        answer: suspend (RelayUser, DeviceId) -> Unit,
    ) {
        login.userOrRefuse(call)?.let { user ->
            val device = DeviceId(call.pathParameters["id"].orEmpty())
            if (device.isValid) {
                answer(user, device)
            } else {
                fail(call, HttpStatusCode.BadRequest, "This is not the ID of a device")
            }
        }
    }

    private suspend fun register(
        call: RoutingCall,
        user: RelayUser,
        device: DeviceId,
        registration: DeviceRegistration,
    ) {
        val endpoint = registration.endpoint
        if (!endpoint.isValid || endpoint.way !in ways) {
            fail(call, HttpStatusCode.BadRequest, "The relay cannot send to this endpoint")
        } else if (!registration.matchers.isPermitted()) {
            fail(call, HttpStatusCode.BadRequest, "A matcher is not valid, or there are more than $MAX_MATCHERS")
        } else {
            answer(
                call,
                user,
                devices.save(user = user, id = device, registration = registration, now = clock.instant()),
            )
        }
    }

    private suspend fun answer(
        call: RoutingCall,
        user: RelayUser,
        result: SaveResult,
    ) {
        when (result) {
            SaveResult.SAVED -> {
                call.respond(HttpStatusCode.NoContent)
            }

            SaveResult.NO_USER -> {
                login.refuse(call)
            }

            SaveResult.FOREIGN -> {
                fail(call, HttpStatusCode.Conflict, "This device belongs to another user")
            }

            SaveResult.USER_IS_FULL -> {
                logger.warn("Refused a new device of the user ${user.id}, who has too many devices")
                fail(call, HttpStatusCode.Forbidden, "This user has too many devices")
            }

            SaveResult.RELAY_IS_FULL -> {
                logger.warn("Refused a new device, because the relay has DRAGONEYE_RELAY_MAX_DEVICES devices")
                fail(call, HttpStatusCode.Forbidden, "The relay has too many devices")
            }
        }
    }
}
