package org.dr460nf1r3.dragoneye.data.relay

import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.ApiResponse
import org.dr460nf1r3.dragoneye.core.auth.RelayHttp
import org.dr460nf1r3.dragoneye.core.auth.RequestContent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.core.notify.DeviceId
import org.dr460nf1r3.dragoneye.core.notify.DeviceRegistry
import org.dr460nf1r3.dragoneye.core.notify.PushEndpoint
import org.dr460nf1r3.dragoneye.core.notify.PushOffer

/** Uses the device API of the relay with the token of the profile. */
public class RelayDeviceRegistry(
    private val http: RelayHttp,
) : DeviceRegistry {
    override suspend fun offer(profile: Profile): Outcome<PushOffer> =
        http.send(profile, ApiRequest(Method.GET, PushOffer.PATH)).then { it.read(PushOffer.serializer()) }

    override suspend fun register(
        profile: Profile,
        device: DeviceId,
        endpoint: PushEndpoint,
    ): Outcome<Unit> {
        val body = RequestContent.Json(Json.encodeToString(endpoint))
        return http.send(profile, ApiRequest(Method.PUT, pathOf(device), body = body)).then(ApiResponse::check)
    }

    override suspend fun remove(
        profile: Profile,
        device: DeviceId,
    ): Outcome<Unit> = http.send(profile, ApiRequest(Method.DELETE, pathOf(device))).then(ApiResponse::check)

    private fun pathOf(device: DeviceId) = "${DeviceId.PATH}/${device.value}"
}
