package org.dr460nf1r3.dragoneye.data.relay

import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.RelayHttp
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistration
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistry
import org.dr460nf1r3.dragoneye.core.notify.PushOffer

/**
 * Uses the device API of the relay with the token of the profile. A relay from before its users does not know the
 * matchers of a device. It then only gets the endpoint, and the phone alone applies the matchers.
 */
public class RelayDeviceRegistry(
    private val http: RelayHttp,
) : DeviceRegistry {
    override suspend fun offer(profile: Profile): Outcome<PushOffer> =
        http.read(profile, PushOffer.PATH, PushOffer.serializer())

    override suspend fun register(
        profile: Profile,
        device: DeviceId,
        registration: DeviceRegistration,
    ): Outcome<Unit> {
        val answer =
            put(profile, path = "${DeviceRegistration.PATH}/${device.value}", body = Json.encodeToString(registration))
        return if (answer == Outcome.Failure(StackError.NotFound)) {
            put(profile, path = pathOf(device), body = Json.encodeToString(registration.endpoint))
        } else {
            answer
        }
    }

    private suspend fun put(
        profile: Profile,
        path: String,
        body: String,
    ): Outcome<Unit> =
        http
            .send(profile, ApiRequest(Method.PUT, path, body = RequestContent.Json(body)))
            .then(ApiResponse::check)

    override suspend fun remove(
        profile: Profile,
        device: DeviceId,
    ): Outcome<Unit> = http.send(profile, ApiRequest(Method.DELETE, pathOf(device))).then(ApiResponse::check)

    private fun pathOf(device: DeviceId) = "${DeviceId.PATH}/${device.value}"
}
