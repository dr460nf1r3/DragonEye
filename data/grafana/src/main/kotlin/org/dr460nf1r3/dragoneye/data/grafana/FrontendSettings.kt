package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest
import org.dr460nf1r3.dragoneye.core.auth.ApiRequest.Method
import org.dr460nf1r3.dragoneye.core.auth.AuthenticatedHttp
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then

/** What the web interface of Grafana reads when it starts. Each user who is signed in can read it. */
@Serializable
internal data class FrontendSettings(
    /** The name of the organization in the newer API. */
    val namespace: String? = null,
    val datasources: Map<String, SourceEntry> = emptyMap(),
)

internal suspend fun AuthenticatedHttp.frontendSettings(profile: Profile): Outcome<FrontendSettings> =
    read(profile, ApiRequest(Method.GET, "/api/frontend/settings")).then { decode(it, subject = "The settings") }
